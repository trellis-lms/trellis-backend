# TL-224 — [AI] Readings for YouTube transcripts: Japanese furigana, Chinese pinyin and zhuyin

Jira: [TL-224](https://tama-nguyen.atlassian.net/browse/TL-224). Status: In Progress, step B (2026-12-24).
Repository: trellis-backend, branch `feat/TL-224-readings` on `origin/main` `60577d24`. Step B is
storage, API, event and contracts.

Purpose: a learner of a Japanese or Simplified Chinese video sees how each word is read. The backend
stores one set of readings per transcript, asks a worker for it once, and serves it to everyone.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| `readings-plan.md` (`docs/tasks/TL-224/` in trellis-ai) | Plan of all steps; sections 4.1, 4.3 and 7 are this repository's | `trellis-learning-content` feature `video`; table `video_transcript_reading` (`learning-content/015`), `database.dbml`; `POST`/`GET /api/video-transcripts/{id}/readings`, `PUT .../readings/result`; `GET /api/video-transcripts/{id}` also open to the worker; event `video.transcript.readings.requested` v1; setting `trellis.video.readings.engine-version`; rate limit `video-transcript-readings-request`; OpenAPI and client packages | PR: see the branch's pull request |
| This README | Sentence review cards copy the reading of their transcript line; `pronunciation` holds its pieces for a sentence card and the card response adds `sentence.readingPieces` | features `review` and `video`; `learning-content/016` (partial index), `017` (fills existing cards); OpenAPI and client packages | branch `fix/sentence-card-readings` |

Nothing here breaks an existing client.
