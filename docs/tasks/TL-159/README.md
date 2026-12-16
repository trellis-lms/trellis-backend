# TL-159 — [VID-04] Persist personal video library and learning artifacts

Jira: [TL-159](https://tama-nguyen.atlassian.net/browse/TL-159)

Observed 2026-12-16: implemented on `feat/TL-159-video-library` (not pushed). The web half lives in
trellis-web on the branch of the same name. Practice history, saved sentences, the learning hub and
the mistakes notebook are separate tickets that build on these tables.

| Document | Purpose and status | Affected areas | Relevant commits |
| --- | --- | --- | --- |
| This README (no separate plan: the design is the table below) | Done. Server-side recent videos, resume position and notes per learner, plus a one-time import of the browser's recent list | `trellis-learning-content` (feature `video`: `application/video/usecase/library`, `usecase/noting`, `VideoLibraryController`), tables `video_library_entry` and `video_note` (changeset `learning-content-007-video-library`, `database.dbml`), REST under `/api/video-study/me`, rate-limit policies `video-library-*`, OpenAPI and the client packages | the commit `feat(video): persist the learner's video library, resume position and notes` (a SHA cannot cite itself) |

## API (all under `/api/video-study/me`, permission `video-study:use`, flag `videoTranscripts`)

| Method and path | What |
| --- | --- |
| `PUT videos/{videoId}` | Opened: adds or refreshes the entry and moves it to the front; naturally idempotent |
| `PUT videos/{videoId}/position` | Saves the resume position, one `UPDATE`, last write wins (no version); 404 when the video is not in the library |
| `GET videos?first&after` | Recent videos, keyset on `(last_opened_at, id)`, one query per page |
| `GET videos/{videoId}`, `DELETE videos/{videoId}` | One entry; remove from recent (notes stay) |
| `GET videos/{videoId}/notes?first&after`, `POST videos/{videoId}/notes` | Notes as a keyset page in timeline order `(at_ms, id)`, one query per page, no per-video cap; create takes `Idempotency-Key` |
| `PUT notes/{id}` (`If-Match`), `DELETE notes/{id}` | Edit with the note's ETag, delete |
| `POST import` | At most 50 videos and 500 notes; repeating or racing it changes nothing (`uq_video_note_import`, `ON CONFLICT DO NOTHING`), and a video is only moved forward in time |

Another learner's video or note answers 404 exactly like an unknown one.

## Decisions

- A stale `If-Match` on a note is **412** (`VIDEO_NOTE_VERSION_MISMATCH`), the repository-wide rule for
  `ETag`/`If-Match`; 409 is only a concurrent writer between read and write. The ticket text said 409.
- The position write does not upsert: a `video_library_entry` needs a title, so the player opens the
  video first and a position for a video that is not in the library is a 404.
- The position write clamps to the video length once `duration_seconds` is known, and bumps `version` on every save on purpose (readers can see the entry changed) although no write checks it.
- A note with the same video, point and text as one the learner already has cannot be stored twice (unique index used by the import).
- Notes are keyed by `(learner, video)` and not tied to a library entry, so removing a video keeps them.
- Not done here: the IndexedDB `savedSentences` store (TL-50) and the due-card count (TL-51).
