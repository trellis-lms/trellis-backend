#!/usr/bin/env python3
"""Load test of teacher-led live challenges (ADR 0023). Stdlib only, Python 3.9+.

Runs against a throwaway local stack: it adds sample accounts with SQL, acts for them with the
internal key, plays full games over real WebSockets, restarts the backend in the middle and reports
the targets of the design. It never removes anything.

    export TRELLIS_INTERNAL_KEY=...          # the value the stack was started with
    python3 build-logic/scripts/load/live_challenge.py \
        --base-url http://localhost:PORT --project trellis-qa-NAME
"""

from __future__ import annotations

import argparse
import asyncio
import base64
import concurrent.futures
import json
import os
import platform
import random
import re
import struct
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from datetime import datetime
from pathlib import Path

COMPOSE_FILE = Path(__file__).resolve().parents[2] / "docker" / "compose.yml"
LOCAL_HOSTS = ("localhost", "127.0.0.1")
ORIGIN = "http://localhost:3000"
SUBPROTOCOL = "trellis.live.v1"
ANSWER_SPREAD_SECONDS = 2.0


# ------------------------------------------------------------------ the stack
class Stack:
    def __init__(self, base_url: str, project: str, key: str):
        parts = urllib.parse.urlsplit(base_url)
        if parts.hostname not in LOCAL_HOSTS or not project.startswith("trellis-qa-"):
            sys.exit("only a local trellis-qa-* stack may be loaded")
        self.base_url = base_url.rstrip("/")
        self.host, self.port = parts.hostname, parts.port
        self.project = project
        self.key = key

    def compose(self, *args: str, stdin: str | None = None) -> str:
        command = ["docker", "compose", "-p", self.project, "-f", str(COMPOSE_FILE), *args]
        done = subprocess.run(command, input=stdin, capture_output=True, text=True, check=True)
        return done.stdout

    def sql(self, statement: str) -> list[list[str]]:
        out = self.compose(
            "exec", "-T", "postgres", "psql", "-U", "trellis", "-d", "trellis",
            "-At", "-F", "|", "-q", "-v", "ON_ERROR_STOP=1", stdin=statement)
        return [line.split("|") for line in out.splitlines() if line]

    def call(self, user: str, method: str, path: str, body=None):
        request = urllib.request.Request(
            self.base_url + path,
            method=method,
            data=None if body is None else json.dumps(body).encode(),
            headers={
                "X-Internal-Key": self.key,
                "X-User-Id": user,
                "Content-Type": "application/json",
            })
        with urllib.request.urlopen(request, timeout=30) as response:
            text = response.read()
            return json.loads(text) if text else None

    async def acall(self, user: str, method: str, path: str, body=None):
        return await asyncio.to_thread(self.call, user, method, path, body)

    def accounts(self, run: str, role: str, count: int) -> list[str]:
        rows = self.sql(f"""
            WITH created AS (
              INSERT INTO users (type, email, display_name, status, email_verified_at,
                                 created_at, updated_at)
              SELECT 'USER', '{role}-{run}-' || n || '@example.test', 'Load {role} ' || n,
                     'ACTIVE', now(), now(), now()
                FROM generate_series(1, {count}) n
              RETURNING id),
            granted AS (
              INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at,
                                      granted_by)
              SELECT c.id, r.id, '*', '*', now(), 'load-test'
                FROM created c JOIN role r ON r.tenant_id IS NULL AND r.name = '{role}'
              RETURNING user_id)
            SELECT user_id FROM granted ORDER BY user_id;""")
        return [row[0] for row in rows]


# ------------------------------------------------------------------ a WebSocket client
class Socket:
    def __init__(self, reader, writer):
        self.reader, self.writer = reader, writer
        self.close_code: int | None = None

    @classmethod
    async def open(cls, host: str, port: int, path: str, ticket: str) -> "Socket":
        reader, writer = await asyncio.open_connection(host, port)
        nonce = base64.b64encode(os.urandom(16)).decode()
        writer.write((
            f"GET {path} HTTP/1.1\r\nHost: {host}:{port}\r\nUpgrade: websocket\r\n"
            f"Connection: Upgrade\r\nSec-WebSocket-Version: 13\r\nSec-WebSocket-Key: {nonce}\r\n"
            f"Sec-WebSocket-Protocol: {SUBPROTOCOL}, {ticket}\r\nOrigin: {ORIGIN}\r\n\r\n"
        ).encode())
        head = await reader.readuntil(b"\r\n\r\n")
        if b" 101 " not in head.split(b"\r\n", 1)[0]:
            writer.close()
            raise ConnectionError(head.split(b"\r\n", 1)[0].decode())
        return cls(reader, writer)

    def frame(self, opcode: int, payload: bytes) -> None:
        length = len(payload)
        head = bytes([0x80 | opcode])
        if length < 126:
            head += bytes([0x80 | length])
        else:
            head += bytes([0x80 | 126]) + struct.pack("!H", length)
        mask = os.urandom(4)
        self.writer.write(head + mask + bytes(b ^ mask[i % 4] for i, b in enumerate(payload)))

    def send(self, kind: str, data: dict) -> None:
        self.frame(0x1, json.dumps({"type": kind, "data": data}).encode())

    async def receive(self) -> dict | None:
        """The next message, answering pings on the way; None once closed."""
        payload = b""
        try:
            while True:
                first, second = await self.reader.readexactly(2)
                length = second & 0x7F
                if length == 126:
                    length = struct.unpack("!H", await self.reader.readexactly(2))[0]
                elif length == 127:
                    length = struct.unpack("!Q", await self.reader.readexactly(8))[0]
                body = await self.reader.readexactly(length)
                opcode = first & 0x0F
                if opcode == 0x8:
                    self.close_code = struct.unpack("!H", body[:2])[0] if body else 1005
                    return None
                if opcode == 0x9:
                    self.frame(0xA, body)
                    continue
                if opcode == 0xA:
                    continue
                payload += body
                if first & 0x80:
                    return json.loads(payload)
        except (asyncio.IncompleteReadError, ConnectionError):
            self.close_code = self.close_code or 1006
            return None


# ------------------------------------------------------------------ people in a room
class Measures:
    def __init__(self):
        self.opening: list[float] = []
        self.confirmation: list[float] = []
        self.accepted: set[tuple[str, int, str]] = set()
        self.refused: list[str] = []
        self.unconfirmed = 0
        self.returns: list[float] = []
        self.return_retries = 0
        self.rejected_503 = 0
        self.back_at: float | None = None
        self.closes: dict[int, int] = {}


class Person:
    def __init__(self, stack: Stack, measures: Measures, user: str, room: str, host: bool):
        self.stack, self.measures, self.user, self.room, self.host = stack, measures, user, room, host
        self.socket: Socket | None = None
        self.offset = 0.0
        self.snapshot: dict | None = None
        self.seen: dict[str, asyncio.Queue] = {}
        self.sent_at: dict[int, float] = {}
        self.stopping = False
        self.task: asyncio.Task | None = None
        self.connected = asyncio.Event()

    def queue(self, kind: str) -> asyncio.Queue:
        return self.seen.setdefault(kind, asyncio.Queue())

    async def next(self, kind: str, position: int | None = None, patience: float = 60):
        while True:
            data = await asyncio.wait_for(self.queue(kind).get(), patience)
            if position is None or data.get("position") == position:
                return data

    async def start(self) -> None:
        await self.connect()
        self.task = asyncio.create_task(self.run())

    async def connect(self) -> None:
        ticket = await self.stack.acall(
            self.user, "POST", f"/api/live-challenges/{self.room}/tickets")
        self.socket = await Socket.open(
            self.stack.host, self.stack.port, f"/ws/live-challenges/{self.room}", ticket["ticket"])
        first = await asyncio.wait_for(self.socket.receive(), 30)
        if first is None or first["type"] != "room.snapshot":
            raise ConnectionError("no snapshot")
        self.snapshot = first["data"]
        self.connected.set()
        self.socket.send("ping", {"sentAt": int(time.time() * 1000)})

    async def run(self) -> None:
        while not self.stopping:
            message = await self.socket.receive()
            if message is None:
                self.connected.clear()
                code = self.socket.close_code
                self.measures.closes[code] = self.measures.closes.get(code, 0) + 1
                if code == 4004 or self.stopping:
                    return
                await self.come_back(code)
                continue
            self.take(message["type"], message["data"], time.time())

    async def come_back(self, code: int) -> None:
        # The design's client: spread the first try after a restart, then back off up to 5 s.
        await asyncio.sleep(random.uniform(0, 5 if code == 1012 else 1))
        delay = 0.5
        while True:
            try:
                await self.connect()
                break
            except urllib.error.HTTPError as refused:
                self.measures.rejected_503 += refused.code == 503
                delay = max(delay, float(refused.headers.get("Retry-After") or 0))
            except (OSError, ConnectionError, asyncio.TimeoutError, urllib.error.URLError,
                    asyncio.IncompleteReadError):
                pass
            self.measures.return_retries += 1
            await asyncio.sleep(random.uniform(delay / 2, delay))
            delay = min(5, delay * 2)
        if self.measures.back_at is not None:
            self.measures.returns.append(max(0.0, time.time() - self.measures.back_at))

    def take(self, kind: str, data: dict, at: float) -> None:
        if kind == "pong":
            sent = data["sentAt"] / 1000
            self.offset = data["serverTime"] / 1000 - (sent + at) / 2
            return
        if kind == "question.open" and not self.host:
            opened = iso(data["opensAt"])
            self.measures.opening.append(at + self.offset - opened)
        if kind == "answer.accepted":
            position = data["position"]
            if position in self.sent_at:
                self.measures.confirmation.append(at - self.sent_at.pop(position))
                self.measures.accepted.add((self.room, position, self.user))
        if kind == "answer.refused":
            self.sent_at.pop(data["position"], None)
            self.measures.refused.append(data["reason"])
        self.queue(kind).put_nowait(data)

    async def answer(self, position: int) -> None:
        await self.next("question.open", position)
        await asyncio.sleep(random.uniform(0, ANSWER_SPREAD_SECONDS))
        self.sent_at[position] = time.time()
        self.socket.send("answer", {"position": position, "choices": [random.choice("AB")]})

    async def stop(self) -> None:
        self.stopping = True
        if self.task:
            self.task.cancel()
        if self.socket:
            self.socket.writer.close()


def iso(text: str) -> float:
    # The server writes nanoseconds; Python before 3.11 reads exactly six digits.
    text = text.replace("Z", "+00:00")
    text = re.sub(r"\.(\d+)", lambda digits: "." + digits[1][:6].ljust(6, "0"), text)
    return datetime.fromisoformat(text).timestamp()


# ------------------------------------------------------------------ the game
async def set_up(stack: Stack, run: str, rooms: int, players: int, questions: int):
    teachers = stack.accounts(run, "instructor", rooms)
    students = stack.accounts(run, "learner", rooms * players)
    prepared = []
    for index, teacher in enumerate(teachers):
        mine = students[index * players:(index + 1) * players]
        class_id = stack.call(teacher, "POST", "/api/classes", {"name": f"Load {run} {index}"})["id"]
        for student in mine:
            code = stack.call(teacher, "POST", f"/api/classes/{class_id}/invites")["code"]
            stack.call(student, "POST", "/api/class-invites/accept", {"code": code})
        items = [{"points": 1, "question": {
            "type": "SINGLE_CHOICE", "prompt": f"Question {n}",
            "content": {"options": [{"id": "A", "text": "Yes"}, {"id": "B", "text": "No"}]},
            "answerKey": {"correctOptionIds": ["A"]}}} for n in range(1, questions + 1)]
        exam = stack.call(teacher, "POST", "/api/question-sets",
                          {"title": f"Load {run} {index}",
                           "sections": [{"title": "Part 1", "items": items}]})["id"]
        room = stack.call(teacher, "POST", "/api/live-challenges",
                          {"classId": class_id, "examId": exam})["id"]
        prepared.append((teacher, mine, room))
    return prepared


async def restart_backend(stack: Stack, measures: Measures, probe: tuple[str, str]) -> float:
    started = time.time()
    await asyncio.to_thread(stack.compose, "restart", "backend")
    teacher, room = probe
    while True:
        try:
            await stack.acall(teacher, "GET", f"/api/live-challenges/{room}")
            break
        except (OSError, urllib.error.URLError):
            await asyncio.sleep(0.25)
    measures.back_at = time.time()
    return measures.back_at - started


async def play(host: Person, students: list[Person], position: int, questions: int,
               restart: asyncio.Event | None, reached: asyncio.Queue) -> None:
    host.socket.send("host.start" if position == 1 else "host.next",
                     {"phase": "LOBBY" if position == 1 else "REVEAL", "position": position - 1})
    if restart is None:
        await asyncio.gather(*(student.answer(position) for student in students))
        await host.next("question.closed", position)
        await asyncio.gather(*(s.next("question.closed", position) for s in students))
        return
    # Half the class answers, then the backend goes away with the question open.
    await asyncio.gather(*(student.answer(position) for student in students[::2]))
    await asyncio.sleep(1)
    reached.put_nowait(position)
    await restart.wait()


async def game(stack: Stack, args) -> None:
    run = uuid.uuid4().hex[:8]
    print(f"setting up {args.rooms} rooms of {args.players} (run {run})", flush=True)
    prepared = await set_up(stack, run, args.rooms, args.players, args.questions)
    measures = Measures()
    rooms = [(Person(stack, measures, teacher, room, True),
              [Person(stack, measures, student, room, False) for student in mine])
             for teacher, mine, room in prepared]
    everyone = [person for host, students in rooms for person in [host, *students]]
    memory: list[float] = []
    done = asyncio.Event()

    async def watch_memory() -> None:
        container = stack.compose("ps", "-q", "backend").strip()
        while not done.is_set():
            out = await asyncio.to_thread(subprocess.run, [
                "docker", "stats", "--no-stream", "--format", "{{.MemUsage}}", container],
                capture_output=True, text=True)
            used = out.stdout.split("/")[0].strip()
            for unit, factor in (("GiB", 1024), ("MiB", 1)):
                if used.endswith(unit):
                    memory.append(float(used[:-3]) * factor)
            await asyncio.sleep(2)

    watcher = asyncio.create_task(watch_memory())
    joined = time.time()
    await asyncio.gather(*(person.start() for person in everyone))
    print(f"{len(everyone)} connected in {time.time() - joined:.1f} s", flush=True)

    restart_at = args.questions // 2 + 1
    restart_took = 0.0
    for position in range(1, args.questions + 1):
        if position != restart_at:
            await asyncio.gather(*(play(h, s, position, args.questions, None, None)
                                   for h, s in rooms))
            print(f"question {position} done", flush=True)
            continue
        release, reached = asyncio.Event(), asyncio.Queue()
        playing = [asyncio.create_task(play(h, s, position, args.questions, release, reached))
                   for h, s in rooms]
        for _ in rooms:
            await asyncio.wait_for(reached.get(), 60)
        for person in everyone:
            person.connected.clear()
        restart_took = await restart_backend(stack, measures, (rooms[0][0].user, rooms[0][0].room))
        await asyncio.wait_for(asyncio.gather(*(p.connected.wait() for p in everyone)), 120)
        release.set()
        await asyncio.gather(*playing)
        for person in everyone:
            person.seen.clear()
            person.sent_at.clear()
        print(f"question {position}: backend restarted, everyone back", flush=True)

    for host, _ in rooms:
        host.socket.send("host.finish", {"phase": "REVEAL", "position": args.questions})
    await asyncio.gather(*(person.next("room.finished") for person in everyone))
    done.set()
    await watcher
    report(stack, args, prepared, measures, memory, restart_at, restart_took)
    for person in everyone:
        await person.stop()


# ------------------------------------------------------------------ the report
def percentiles(values: list[float]) -> str:
    if not values:
        return "no samples"
    ordered = sorted(values)

    def at(share: float) -> float:
        return ordered[min(len(ordered) - 1, int(share * len(ordered)))] * 1000

    return f"p50 {at(0.50):.0f} ms, p95 {at(0.95):.0f} ms, p99 {at(0.99):.0f} ms (n={len(ordered)})"


def report(stack, args, prepared, measures, memory, restart_at, restart_took) -> None:
    ids = ",".join(room for _, _, room in prepared)
    stored = stack.sql(
        "SELECT challenge_id, position, student_id, count(*) FROM live_challenge_answer "
        f"WHERE challenge_id IN ({ids}) GROUP BY 1, 2, 3;")
    kept = {(room, int(position), student) for room, position, student, _ in stored}
    doubled = sum(int(count) > 1 for *_, count in stored)
    lost = len(measures.accepted - kept)
    wrong_totals = stack.sql(f"""
        SELECT count(*) FROM live_challenge_player p
         WHERE p.challenge_id IN ({ids}) AND p.points <> (
           SELECT COALESCE(SUM(a.points), 0) FROM live_challenge_answer a
             JOIN live_challenge_question q
               ON q.challenge_id = a.challenge_id AND q.position = a.position AND NOT q.voided
            WHERE a.challenge_id = p.challenge_id AND a.student_id = p.student_id);""")[0][0]
    voided = stack.sql(
        "SELECT position, count(*) FROM live_challenge_question "
        f"WHERE challenge_id IN ({ids}) AND voided GROUP BY 1;")
    finished = stack.sql(
        f"SELECT count(*) FROM live_challenge WHERE id IN ({ids}) AND phase = 'FINISHED';")[0][0]
    within = sum(value <= 10 for value in measures.returns)
    total = args.rooms * (args.players + 1)
    cpus = subprocess.run(
        ["docker", "info", "--format", "{{.NCPU}} CPUs, {{.MemTotal}} bytes, {{.ServerVersion}}"],
        capture_output=True, text=True).stdout.strip()

    print("\n=== report ===")
    print(f"machine: {platform.platform()}, {os.cpu_count()} cores; docker: {cpus}")
    print(f"rooms {args.rooms} x {args.players} players, {args.questions} questions")
    print(f"question opening (server open to client, clock offset by ping): "
          f"{percentiles(measures.opening)}; target p95 <= 300 ms")
    print(f"answer confirmation (send to accepted): {percentiles(measures.confirmation)}; "
          "target p95 <= 200 ms")
    print(f"confirmed answers {len(measures.accepted)}, stored rows {len(kept)}, "
          f"confirmed but not stored {lost}, stored twice {doubled}, wrong totals {wrong_totals}")
    print(f"refused: {len(measures.refused)} {sorted(set(measures.refused))}")
    print(f"restart during question {restart_at}: backend answering again after "
          f"{restart_took:.1f} s; voided (question, rooms): {voided}")
    print(f"return after restart, from backend answering: {percentiles(measures.returns)}; "
          f"{within}/{total} within 10 s ({100 * within / total:.1f}%, target 95%); "
          f"retries {measures.return_retries}, 503s {measures.rejected_503}")
    print(f"close codes seen: {measures.closes}")
    print(f"rooms finished: {finished}/{args.rooms}")
    if memory:
        print(f"backend container memory: max {max(memory):.0f} MiB, first {memory[0]:.0f} MiB")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--base-url", required=True)
    parser.add_argument("--project", required=True, help="compose project, trellis-qa-*")
    parser.add_argument("--rooms", type=int, default=5)
    parser.add_argument("--players", type=int, default=50)
    parser.add_argument("--questions", type=int, default=10)
    args = parser.parse_args()
    key = os.environ.get("TRELLIS_INTERNAL_KEY")
    if not key:
        sys.exit("TRELLIS_INTERNAL_KEY is not set")
    stack = Stack(args.base_url, args.project, key)

    async def run() -> None:
        asyncio.get_running_loop().set_default_executor(
            concurrent.futures.ThreadPoolExecutor(max_workers=64))
        await game(stack, args)

    asyncio.run(run())


if __name__ == "__main__":
    main()
