#!/usr/bin/env python3
"""Load scenarios of the production deployment. Stdlib only, Python 3.9+.

Runs against a throwaway rehearsal of build-logic/deploy, never against a server with real data: it
creates sample accounts with SQL, a class, a paper and a round, then plays one scenario.

Each virtual user names its own client address in X-Forwarded-For, as the web app does, so the
rehearsal must list this machine's address range in TRELLIS_WEB_PROXY_CIDRS.

    python3 build-logic/scripts/load/http_load.py \
        --base-url https://localhost:8443 --insecure --project trellis-rehearsal \
        --env-file /path/to/rehearsal.env --users 500 --scenario browse

Scenarios: browse (mixed reading), exam (start burst, autosave, hand-in), signin (burst),
streams (live inbox streams held open). Live challenges have their own script, live_challenge.py.
"""

from __future__ import annotations

import argparse
import asyncio
import datetime
import json
import os
import random
import ssl
import subprocess
import sys
import time
import urllib.parse
import uuid
from pathlib import Path

COMPOSE_FILE = Path(__file__).resolve().parents[2] / "deploy" / "compose.prod.yml"
PASSWORD = "load-test-password"


class Results:
    def __init__(self):
        self.times: dict[str, list[float]] = {}
        self.statuses: dict[str, dict[object, int]] = {}

    def add(self, name: str, status, seconds: float) -> None:
        self.times.setdefault(name, []).append(seconds)
        codes = self.statuses.setdefault(name, {})
        codes[status] = codes.get(status, 0) + 1

    def report(self, wall: float) -> None:
        total = sum(len(values) for values in self.times.values())
        print(f"\n{total} requests in {wall:.1f} s ({total / wall:.0f}/s)")
        print(f"{'step':<12}{'count':>8}{'p50 ms':>9}{'p95 ms':>9}{'p99 ms':>9}  statuses")
        for name, values in sorted(self.times.items()):
            values.sort()

            def at(q: float) -> float:
                return values[min(len(values) - 1, int(q * len(values)))] * 1000

            print(f"{name:<12}{len(values):>8}{at(0.5):>9.0f}{at(0.95):>9.0f}{at(0.99):>9.0f}  "
                  f"{self.statuses[name]}")


class User:
    """One keep-alive HTTPS connection with its own client address."""

    def __init__(self, target, context, results: Results, index: int):
        self.target, self.context, self.results = target, context, results
        self.address = f"198.18.{index // 250}.{index % 250 + 1}"
        self.reader = self.writer = None
        self.token = ""

    async def open(self):
        port = self.target.port or (443 if self.target.scheme == "https" else 80)
        self.reader, self.writer = await asyncio.open_connection(
            self.target.hostname, port, ssl=self.context)

    def close(self):
        if self.writer:
            self.writer.close()
        self.reader = self.writer = None

    async def send(self, method: str, path: str, body=None, headers=None):
        if self.writer is None:
            await self.open()
        data = b"" if body is None else json.dumps(body).encode()
        lines = [f"{method} {path} HTTP/1.1", f"Host: {self.target.netloc}",
                 f"X-Forwarded-For: {self.address}", f"Content-Length: {len(data)}"]
        if body is not None:
            lines.append("Content-Type: application/json")
        if self.token:
            lines.append(f"Authorization: Bearer {self.token}")
        lines += [f"{name}: {value}" for name, value in (headers or {}).items()]
        self.writer.write(("\r\n".join(lines) + "\r\n\r\n").encode() + data)
        await self.writer.drain()
        head = (await self.reader.readuntil(b"\r\n\r\n")).decode("latin-1").split("\r\n")
        status = int(head[0].split()[1])
        fields = dict(line.lower().split(": ", 1) for line in head[1:] if ": " in line)
        return status, fields

    async def body(self, status: int, fields: dict) -> bytes:
        if status in (204, 304):
            return b""
        if fields.get("transfer-encoding") == "chunked":
            parts = []
            while True:
                size = int((await self.reader.readline()).strip() or b"0", 16)
                parts.append(await self.reader.readexactly(size + 2))
                if size == 0:
                    return b"".join(part[:-2] for part in parts)
        return await self.reader.readexactly(int(fields.get("content-length", 0)))

    async def call(self, step: str, method: str, path: str, body=None, headers=None):
        started = time.monotonic()
        try:
            status, fields = await asyncio.wait_for(self.send(method, path, body, headers), 60)
            content = await asyncio.wait_for(self.body(status, fields), 60)
        except (OSError, asyncio.TimeoutError, asyncio.IncompleteReadError, ValueError) as error:
            self.close()
            self.results.add(step, type(error).__name__, time.monotonic() - started)
            return None
        self.results.add(step, status, time.monotonic() - started)
        if fields.get("connection") == "close":
            self.close()
        if status >= 300:
            return None
        return json.loads(content) if content else {}

    async def sign_in(self, email: str, step: str = "sign-in") -> bool:
        tokens = await self.call(step, "POST", "/api/auth/login",
                                 {"email": email, "password": PASSWORD})
        if tokens:
            self.token = tokens["accessToken"]
        return bool(tokens)


class Stack:
    def __init__(self, project: str, env_file: str):
        if not project.endswith(("-rehearsal", "-deploy-test")):
            sys.exit("the compose project must end in -rehearsal or -deploy-test")
        self.command = ["docker", "compose", "-p", project, "--env-file", env_file,
                        "-f", str(COMPOSE_FILE)]

    def sql(self, statement: str) -> str:
        done = subprocess.run(
            [*self.command, "exec", "-T", "postgres", "psql", "-U", "trellis", "-d", "trellis",
             "-At", "-q", "-v", "ON_ERROR_STOP=1"],
            input=statement, capture_output=True, text=True)
        if done.returncode:
            sys.exit(done.stderr)
        return done.stdout.strip()

    def accounts(self, run: str, count: int) -> tuple[str, list[str]]:
        """A teacher and students with one known password; hashes as the application writes them."""
        self.sql(f"""
            CREATE EXTENSION IF NOT EXISTS pgcrypto;
            WITH secret AS (SELECT crypt('{PASSWORD}', gen_salt('bf', 10)) AS hash),
            created AS (
              INSERT INTO users (type, email, display_name, status, email_verified_at,
                                 created_at, updated_at)
              SELECT 'USER', 'load-{run}-' || n || '@example.test', 'Load ' || n, 'ACTIVE',
                     now(), now(), now()
                FROM generate_series(0, {count}) n
              RETURNING id, email),
            credentials AS (
              INSERT INTO user_credential (user_id, password_hash, password_changed_at)
              SELECT c.id, s.hash, now() FROM created c CROSS JOIN secret s)
            INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by)
            SELECT c.id, r.id, '*', '*', now(), 'load-test'
              FROM created c JOIN role r ON r.tenant_id IS NULL AND r.name = 'instructor'
             WHERE c.email = 'load-{run}-0@example.test';""")
        return (f"load-{run}-0@example.test",
                [f"load-{run}-{n}@example.test" for n in range(1, count + 1)])

    def enroll(self, run: str, class_id: str) -> None:
        # One invite per student through the API would be slower than the scenario itself.
        self.sql(f"""
            INSERT INTO teaching_class_member (class_id, student_id, joined_at)
            SELECT {int(class_id)}, id, now() FROM users
             WHERE email LIKE 'load-{run}-%' AND email <> 'load-{run}-0@example.test';""")


async def prepare(args, stack: Stack, make_user, run: str):
    teacher_email, students = stack.accounts(run, args.users)
    teacher = make_user(0)
    if not await teacher.sign_in(teacher_email, "setup"):
        sys.exit("the sample teacher cannot sign in")
    room = await teacher.call("setup", "POST", "/api/classes", {"name": f"Load {run}"})
    stack.enroll(run, room["id"])
    items = [{"points": 1, "question": {
        "type": "SINGLE_CHOICE", "prompt": f"Question {n}",
        "content": {"options": [{"id": "A", "text": "Yes"}, {"id": "B", "text": "No"}]},
        "answerKey": {"correctOptionIds": ["A"]}}} for n in range(1, args.questions + 1)]
    paper = await teacher.call("setup", "POST", "/api/question-sets", {
        "title": f"Load {run}", "sections": [{"title": "Part 1", "items": items}]})
    now = datetime.datetime.now(datetime.timezone.utc)
    stamp = lambda moment: moment.isoformat().replace("+00:00", "Z")
    release = {name: "FINAL" for name in ("score", "responses", "answers", "explanations")}
    round_ = await teacher.call("setup", "POST", "/api/exam-rounds", {
        "questionSetId": paper["id"], "settings": {
            "name": f"Load {run}", "mode": "EXAM", "audience": "CLASSES", "classIds": [room["id"]],
            "latePolicy": "REJECT", "durationMinutes": 60, "maxAttempts": 1,
            "opensAt": stamp(now - datetime.timedelta(minutes=1)),
            "closesAt": stamp(now + datetime.timedelta(hours=3)), "release": release}})
    teacher.close()
    if not round_:
        sys.exit("the round could not be created")
    return students, round_["id"]


async def signed_in(args, make_user, students):
    """Signs everyone in ahead of a scenario that does not measure sign-in."""
    gate = asyncio.Semaphore(8)
    users = []

    async def one(index: int, email: str):
        user = make_user(index)
        async with gate:
            for _ in range(20):
                if await user.sign_in(email, "setup"):
                    users.append(user)
                    return
                await asyncio.sleep(1)

    await asyncio.gather(*(one(i + 1, email) for i, email in enumerate(students)))
    print(f"{len(users)} signed in", flush=True)
    return users


async def browse(args, user: User):
    paths = ["/api/home/learner", "/api/me/assignments", "/api/me/assignments/counts",
             "/api/notification-inbox/unread-count",
             "/api/notification-inbox/items", "/api/app-config", "/api/auth/me"]
    until = time.monotonic() + args.seconds
    while time.monotonic() < until:
        await asyncio.sleep(random.uniform(0, 2 * args.think))
        path = random.choice(paths)
        await user.call(path.rsplit("/", 1)[-1][:11], "GET", path)


async def exam(args, user: User, round_id: str):
    await asyncio.sleep(random.uniform(0, args.ramp))
    device = {"Trellis-Device": uuid.uuid4().hex + uuid.uuid4().hex}
    attempt = await user.call("start", "POST", f"/api/me/assignments/{round_id}/attempts",
                              headers={**device, "Idempotency-Key": str(uuid.uuid4())})
    if not attempt:
        return
    path = f"/api/me/attempts/{attempt['id']}"
    view = await user.call("paper", "GET", path, headers=device)
    questions = revisions(view)
    versions = dict.fromkeys(questions, 0)
    until = time.monotonic() + args.seconds
    while time.monotonic() < until and questions:
        await asyncio.sleep(random.uniform(0, 2 * args.think))
        question = random.choice(questions)
        saved = await user.call("autosave", "PUT", f"{path}/answers", [{
            "questionRevisionId": question, "baseVersion": versions[question],
            "response": {"optionIds": [random.choice("AB")]}}], device)
        if saved is not None:
            versions[question] += 1
    await user.call("hand-in", "POST", f"{path}/hand-in", [], device)


def revisions(node) -> list[str]:
    if isinstance(node, dict):
        if "questionRevisionId" in node and "type" in node:
            return [node["questionRevisionId"]]
        node = list(node.values())
    if isinstance(node, list):
        return [found for child in node for found in revisions(child)]
    return []


async def stream(args, user: User, held: list):
    started = time.monotonic()
    try:
        status, _ = await asyncio.wait_for(
            user.send("GET", "/api/notification-inbox/stream", headers={
                "Accept": "text/event-stream"}), 60)
        user.results.add("stream", status, time.monotonic() - started)
        if status != 200:
            return
        held.append(user)
        until = time.monotonic() + args.seconds
        while time.monotonic() < until:
            if not await asyncio.wait_for(user.reader.readline(), 40):
                user.results.add("stream-lost", "closed", time.monotonic() - started)
                return
    except (OSError, asyncio.TimeoutError, asyncio.IncompleteReadError) as error:
        user.results.add("stream-lost", type(error).__name__, time.monotonic() - started)
    finally:
        user.close()


async def main(args):
    target = urllib.parse.urlsplit(args.base_url)
    context = None
    if target.scheme == "https":
        context = ssl.create_default_context()
        if args.insecure:
            context.check_hostname, context.verify_mode = False, ssl.CERT_NONE
    results = Results()
    opened: list[User] = []

    def make_user(index: int) -> User:
        opened.append(User(target, context, results, index))
        return opened[-1]

    stack = Stack(args.project, os.path.abspath(args.env_file))
    students, round_id = await prepare(args, stack, make_user, uuid.uuid4().hex[:8])
    results.times.clear()
    results.statuses.clear()
    if args.scenario == "signin":
        async def one(index: int, email: str):
            await asyncio.sleep(random.uniform(0, args.ramp))
            await make_user(index).sign_in(email)

        started = time.monotonic()
        await asyncio.gather(*(one(i + 1, email) for i, email in enumerate(students)))
    else:
        users = await signed_in(args, make_user, students)
        results.times.clear()
        results.statuses.clear()
        started = time.monotonic()
        if args.scenario == "browse":
            await asyncio.gather(*(browse(args, user) for user in users))
        elif args.scenario == "exam":
            await asyncio.gather(*(exam(args, user, round_id) for user in users))
        else:
            held: list = []
            for user in users:
                user.close()
            await asyncio.gather(*(stream(args, user, held) for user in users))
            print(f"{len(held)} of {len(users)} streams opened")
    results.report(time.monotonic() - started)
    for user in opened:
        user.close()
    await asyncio.sleep(0.5)  # lets TLS connections shut down before the loop ends


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--base-url", required=True)
    parser.add_argument("--project", required=True, help="compose project of the rehearsal")
    parser.add_argument("--env-file", required=True)
    parser.add_argument("--scenario", choices=("browse", "exam", "signin", "streams"),
                        required=True)
    parser.add_argument("--users", type=int, default=500)
    parser.add_argument("--seconds", type=float, default=120)
    parser.add_argument("--think", type=float, default=5, help="mean pause between requests")
    parser.add_argument("--ramp", type=float, default=10, help="window of a burst")
    parser.add_argument("--questions", type=int, default=20)
    parser.add_argument("--insecure", action="store_true", help="accept a self-signed certificate")
    asyncio.run(main(parser.parse_args()))
