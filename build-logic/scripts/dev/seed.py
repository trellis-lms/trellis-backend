"""`trellis-dev seed`: sample question banks, questions and exams, created through the public API.

SQL cannot insert them: answer keys are stored encrypted by the application (ADR 0018). Everything is
looked up by name, prompt or title first, so running it again creates nothing twice. It only
creates: nothing that exists is changed or removed.
"""

from __future__ import annotations

import json
import re
import struct
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import zlib

from seed_content import BANKS, EXAMS, PICTURE, QUESTIONS

# The committed local-only password of the sample teacher (data/dev/001-dev-users.sql).
TEACHER_EMAIL = "admin@example.test"
TEACHER_PASSWORD = "admin-dev"
LOCAL_HOSTS = ("localhost", "127.0.0.1")
MAX_RATE_LIMIT_WAITS = 5
PICTURE_TOKEN = re.compile(r"!\[[^\]\n]*]\(img:[A-Za-z0-9-]+\)")


class SeedError(Exception):
    pass


class PictureStorageUnavailable(Exception):
    pass


def require_local(url: str) -> str:
    parts = urllib.parse.urlsplit(url)
    if parts.scheme not in ("http", "https") or parts.hostname not in LOCAL_HOSTS or parts.username:
        raise SeedError(f"refusing {url!r}: seed only talks to http(s)://localhost or 127.0.0.1")
    return url.rstrip("/")


class _NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


# No proxy and no redirects: a request never leaves this machine.
_opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), _NoRedirect)


class Api:
    def __init__(self, base_url: str):
        self.base_url = require_local(base_url)
        self.token = ""

    def call(self, method: str, path: str, body=None):
        headers = {"Accept": "application/json"}
        data = None
        if body is not None:
            data = json.dumps(body).encode()
            headers["Content-Type"] = "application/json"
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        for _ in range(MAX_RATE_LIMIT_WAITS):
            request = urllib.request.Request(self.base_url + path, data=data, headers=headers, method=method)
            try:
                with _opener.open(request, timeout=60) as response:
                    text = response.read()
                    return json.loads(text) if text else None
            except urllib.error.HTTPError as e:
                if e.code != 429:
                    raise SeedError(f"{method} {path} -> {e.code}: {e.read().decode(errors='replace')}") from e
                wait = int(e.headers.get("Retry-After") or 60)
                print(f"seed: rate limited, waiting {wait}s")
                time.sleep(wait)
            except urllib.error.URLError as e:
                raise SeedError(f"{method} {self.base_url + path} failed: {e.reason}") from e
        raise SeedError(f"{method} {path}: still rate limited after {MAX_RATE_LIMIT_WAITS} waits")

    def login(self) -> None:
        tokens = self.call("POST", "/api/auth/login", {"email": TEACHER_EMAIL, "password": TEACHER_PASSWORD})
        self.token = tokens["accessToken"]

    def pages(self, path: str, **query):
        query["first"] = 100
        while True:
            page = self.call("GET", f"{path}?{urllib.parse.urlencode(query)}")
            yield from page["items"]
            if not page["hasNext"]:
                return
            query["after"] = page["nextCursor"]


def box_model_png() -> bytes:
    """A CSS box model: margin (orange), border (yellow), padding (green), content (blue)."""
    width, height = 480, 320
    boxes = [(0, (246, 178, 107)), (40, (255, 217, 102)), (60, (147, 196, 125)), (105, (111, 168, 220))]
    rows = bytearray()
    for y in range(height):
        rows.append(0)
        for x in range(width):
            edge = min(x, y, width - 1 - x, height - 1 - y)
            rows.extend([colour for inset, colour in boxes if edge >= inset][-1])

    def chunk(kind: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    header = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)
    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(bytes(rows), 9))
            + chunk(b"IEND", b""))


def upload_picture(api: Api) -> str:
    png = box_model_png()
    upload = api.call("POST", "/api/media/uploads", {"contentType": "image/png", "sizeBytes": len(png)})
    url = upload["uploadUrl"]
    require_local(url)
    headers = {name: value for name, value in upload["headers"].items() if name.lower() != "content-length"}
    try:
        with _opener.open(urllib.request.Request(url, data=png, headers=headers, method="PUT"), timeout=60):
            pass
    except urllib.error.HTTPError as e:
        raise SeedError(f"picture upload -> {e.code}: {e.read().decode(errors='replace')}") from e
    except urllib.error.URLError as e:
        raise PictureStorageUnavailable(str(e.reason)) from e
    api.call("POST", f"/api/media/uploads/{upload['id']}/complete")
    return upload["id"]


def plain(prompt: str) -> str:
    """A prompt without its picture, so a saved question matches the one in the content file."""
    return PICTURE_TOKEN.sub("", prompt).replace(PICTURE, "").strip()


def seed_banks(api: Api) -> tuple[dict, int]:
    # An archived bank takes no new questions, so it does not count; it stays as it is.
    existing = {bank["name"]: bank["id"] for bank in api.call("GET", "/api/question-banks") if not bank["archived"]}
    ids, created = {}, 0
    for key, (name, subject) in BANKS.items():
        if name not in existing:
            existing[name] = api.call("POST", "/api/question-banks", {"name": name, "subject": subject})["id"]
            created += 1
        ids[key] = existing[name]
    return ids, created


def seed_questions(api: Api, banks: dict) -> tuple[dict, int]:
    existing = {}
    for bank_id in banks.values():
        for item in api.pages("/api/questions", bankId=bank_id):
            question = item["question"]
            existing[(bank_id, plain(question["prompt"]))] = question["revisionId"]
    revisions, created = {}, 0
    for question in QUESTIONS:
        bank_id = banks[question["bank"]]
        body = dict(question["body"], bankId=bank_id)
        revision = existing.get((bank_id, plain(body["prompt"])))
        if revision is None:
            if PICTURE in body["prompt"]:
                try:
                    ref = upload_picture(api)
                except PictureStorageUnavailable as e:
                    print(f"seed: SKIPPED the picture question, object storage is not reachable ({e}). "
                          "Start MinIO (profile full) and run seed again.")
                    continue
                body["prompt"] = body["prompt"].replace(PICTURE, f"![Mô hình hộp CSS](img:{ref})")
            revision = api.call("POST", "/api/questions", body)["revisionId"]
            created += 1
        revisions[question["key"]] = revision
    return revisions, created


def seed_exams(api: Api, banks: dict, revisions: dict) -> tuple[int, int]:
    existing = {exam["title"] for exam in api.pages("/api/question-sets")}
    created = 0
    skipped = 0
    for exam in EXAMS:
        if exam["title"] in existing:
            continue
        missing = [key for section in exam["sections"] for key, _ in section["items"] if key not in revisions]
        if missing:
            print(f"seed: SKIPPED exam '{exam['title']}', it needs the picture question {missing}")
            skipped += 1
            continue
        body = {
            "title": exam["title"],
            "bankId": banks[exam["bank"]],
            "subject": BANKS[exam["bank"]][1],
            "description": exam["description"],
            "essayRubricLabel": exam.get("essayRubricLabel"),
            "sections": [
                {"title": section["title"],
                 "items": [{"points": points, "questionRevisionId": revisions[key]}
                           for key, points in section["items"]]}
                for section in exam["sections"]
            ],
        }
        api.call("POST", "/api/question-sets", body)
        created += 1
    return created, skipped


def run(base_url: str) -> None:
    try:
        api = Api(base_url)
        api.login()
        banks, new_banks = seed_banks(api)
        revisions, new_questions = seed_questions(api, banks)
        new_exams, skipped = seed_exams(api, banks, revisions)
    except SeedError as e:
        print(f"seed: {e}", file=sys.stderr)
        sys.exit(1)
    print(f"seed: created {new_banks} banks, {new_questions} questions, {new_exams} exams "
          f"({len(banks)} banks and {len(revisions)} questions in place, {skipped} exams skipped)")
