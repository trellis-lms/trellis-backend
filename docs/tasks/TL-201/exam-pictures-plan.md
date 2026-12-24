# TL-201: exam pictures stored on the server

Written 2026-12-24 from roadmap §4.1 (`docs/tasks/TL-207/backend-integration-roadmap.md`) and §3 of the
old exam-builder plan at `d07b2a8`. That plan was never merged, and some of its wording ("item set",
"question set") is outdated. The old plan's web steps (paste, IndexedDB draft, token, preview) are
already built in the mock. Only the server side and the switch-over are new.

## 1. Goal and "done when"

A teacher pastes or drops a picture into the exam text. On "Tiếp tục" it is uploaded and stored, and
the exam shows it on another device. Another teacher gets 404 for the picture and for the exam.

Not here:
- `.docx` import (roadmap §6, row 2);
- pictures for students. No student reads an exam until TL-189. This ticket records which field each
  picture sits in, so that TL-189/TL-190 can let students see prompt and choice pictures and keep
  explanation pictures hidden until release.

## 2. Decisions

| # | Decision | Why |
| --- | --- | --- |
| D1 | **Presigned upload** (owner, 2026-12-24). `POST /api/media/uploads {contentType, sizeBytes}` creates a PENDING row and returns `{id, uploadUrl, headers, expiresAt}`: a presigned PUT valid for 5 min, with the content type and length signed. The browser PUTs the bytes straight to storage. Then `POST /api/media/uploads/{id}/complete`: the server does a HEAD for the size and a ranged GET of the first bytes for the type (D3) and reads width and height; if it passes, the row becomes READY, else the object and row are deleted and the answer is 422. Only READY pictures can be referenced or read | The bytes never pass through the app. Local storage is MinIO, production is R2 (S3-compatible: endpoint `https://<account>.r2.cloudflarestorage.com`, region `auto`). The bucket stays private, and its CORS allows `PUT` and `GET` from the app origin only |
| D2 | A read goes through an **authorized endpoint** that returns a short-lived presigned GET URL (60 s): `GET /api/media/{id}/url` → `{url, expiresAt}` | Never a public link (roadmap). The browser loads the bytes from storage, not through the app |
| D3 | The type is checked from the **magic bytes**: PNG, JPEG, WebP or GIF. SVG and everything else get 422. The declared type and the file name are ignored | Roadmap §4.1 |
| D4 | Limits: 5 MB per picture, 50 pictures per exam (checked on content save), at most 20 uploads a minute per user (`@RateLimited`) | Old plan §3, step 5 |
| D5 | The picture rows live in `trellis-platform`, feature `media`, with a new storage port `ObjectStorage` there; the S3 adapter reuses `trellis.storage.s3.*` (`S3Properties`) | Lessons and notices will use pictures too (old plan D4). Any new key is classified in `SensitiveProperties` |
| D6 | An object key is `media/<ownerId>/<uuidv7>`, never the file name | No user text in keys |
| D7 | References are saved **per field** when exam content is saved: `media_ref(media_id, owner_module, owner_type, owner_id, field)`, with `field` one of `PROMPT`, `CHOICE`, `EXPLANATION`, `ANSWER`. They are replaced in the same transaction as the content | So access later can depend on the field. A picture in an explanation or answer must never reach a student before release |
| D8 | Who may read: the picture's owner. Anyone else gets 404, exactly as for an unknown id. Students follow in TL-189 through a `MediaAccessPolicy` port that modules implement | Roadmap §5: someone else's object is 404 |
| D9 | A content save that names a picture the teacher does not own, or one that does not exist, is refused with 422 `MEDIA_NOT_FOUND` naming the token, and nothing is saved | Saving never links another teacher's picture |
| D10 | Clean-up: a scheduled job deletes PENDING pictures older than 1 h, and the row and the object of READY pictures with no reference that are older than 24 h (use the scheduler and lock the codebase already uses). A picture that is still referenced is never deleted | Unsaved drafts do not leak storage |
| D11 | The token in the text stays `[img:<ref>]`. A saved picture's ref is an opaque public id (the id as a string, like other ids in the API); a local draft keeps `local-<id>` | The mock's format stays. Nothing on screen shows the ref |

## 3. Backend

- **Changeset** `trellis-app/.../schema/platform/<next>-media.sql`:
  - tables `media(id, owner_id, object_key, content_type, size_bytes, width, height, created_at)` and
    `media_ref` (D7, unique on `(media_id, owner_module, owner_type, owner_id, field)`);
  - sequences, no foreign keys, rollback;
  - `database.dbml` updated in the same commit;
  - permission rows `media:upload` and `media:read` granted to `instructor` (`media:read` also to
    `learner`, for TL-189).
- **Width and height** are read from the header bytes, for layout without a jump. If they cannot be
  read, store null.
- **Endpoints:**
  - `POST /api/media/uploads` → 201 `{id, uploadUrl, headers, expiresAt}`, with `@RateLimited`;
  - `POST /api/media/uploads/{id}/complete` → `{id, contentType, sizeBytes, width, height}`. It may
    only be called by the owner, and calling it again is harmless;
  - `GET /api/media/{id}/url` → `{url, expiresAt}`;
  - no delete endpoint, since clean-up handles it.
- **Assessment:** on exam content save, parse the `[img:…]` tokens per field, check them (D4, D9),
  and replace the refs through a platform API (`MediaReferences.replace(ownerType, ownerId, refsByField)`).
  Exam reads return the text unchanged; the web resolves URLs.
- **Errors** go in the module catalogues: `MEDIA_TOO_LARGE` 413, `MEDIA_TYPE_NOT_ALLOWED` 422,
  `MEDIA_NOT_FOUND` 404/422 (D9), `EXAM_TOO_MANY_PICTURES` 422.
- **ADR** `0021-media-storage.md`: the port, upload through the API, presigned reads, references per
  field, clean-up.
- **Local:** MinIO from `build-logic/docker/compose.yml`.
  - Presigned URLs must use an endpoint the browser can reach. If it differs from the internal one,
    add `trellis.storage.s3.public-endpoint`.
  - Set the bucket up the way `S3BucketCreator` already does: private, with CORS allowing `PUT` and
    `GET` from the app origin, and a lifecycle rule as a second safety net.
  - Production keys for R2 come from environment variables that the owner sets at deploy time
    (`TRELLIS_S3_*`). They never go in code, docs or chat.

## 4. Web

- Turn the picture button on for server-backed exams: `hasImages` in `ExamTextBuilder.tsx`, line 138.
- **On save:**
  1. Upload every `local-` picture: request an upload, `PUT` the blob to `uploadUrl` with the
     returned headers, then call `complete`.
  2. Rewrite each token to the returned ref.
  3. Call the content save.
  4. Show progress and a failure as a toast. A failed upload keeps the draft for a retry.
  5. Clear the uploaded blobs from IndexedDB after success.
- **Render:** a saved ref resolves its URL through `GET /api/media/{id}/url`. Cache it with TanStack
  Query for less than `expiresAt`, and refetch when an image fails to load.
- **Mock:** `MOCK_DOMAIN` handlers keep blobs in memory, so mock mode still works.
- Copy in vi/en/zh: natural Vietnamese using "bạn", no banned words. The limit text is shown before
  the upload.

## 5. Commits

**Backend:**
1. `feat(platform)`: the storage port, the S3 adapter, the media table, the upload and read
   endpoints, and clean-up, with this plan and ADR 0021.
2. `feat(assessment)`: picture refs per field on content save, plus the limits.

**Web:** one or two commits.

Each commit has at least 5 files, no ticket ids and no AI attribution.

## 6. Tests and QA

- **Backend:** behaviour tests through `@SecurityTestContext` (a MinIO Testcontainer, or the shared
  one if it exists):
  - a PNG renamed `.jpg` is stored as PNG;
  - an SVG, a text file with a `.png` name, and a 6 MB file are refused;
  - another teacher gets 404 for upload reads;
  - saving content with someone else's picture is refused and saves nothing;
  - the 51st picture is refused;
  - clean-up removes only unreferenced pictures older than 24 h, with a fake clock;
  - refs are replaced on re-save.
- **QA:**
  - cases from `qa-test-cases/data/03-questions-exams.json` that mention pictures;
  - new `QST-…` cases for: paste and save, then see it on a second browser profile; another teacher
    gets 404; SVG refused; a draft survives a reload; the limit message;
  - run in the built-in browser and record the SHAs.
