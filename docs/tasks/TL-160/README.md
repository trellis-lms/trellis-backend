# TL-160 — [VID-05] Complete authoritative video practice history

Jira: [TL-160](https://tama-nguyen.atlassian.net/browse/TL-160)

Observed 2026-12-16: implemented on a branch stacked on `feat/TL-159-video-library` (PR #22, not
merged), so merge TL-159 first. Not pushed. The web half lives in trellis-web on a branch stacked
on the TL-159 web branch.

| Document | Purpose and status | Affected areas | Relevant commits |
| --- | --- | --- | --- |
| This README (no separate plan: the design is the tables below) | Done. Idempotent practice answers, transcript/video check, the learner's practice history and latest-per-segment read, streak written with each answer | `trellis-learning-content` (feature `video`: `usecase/practicing`, `usecase/history`, `VideoPracticeController`, `VideoPracticeHistoryController`), table `video_learner` (streak columns now written), REST under `/api/video-practice` and `/api/video-study/me`, OpenAPI and the client packages | the commit `feat(video): add idempotent practice answers, practice history and streaks` (a SHA cannot cite itself) |

No schema change: `video_practice_answer` and `video_learner` already hold everything, and the two
existing indexes serve every read below (changeset 007 is TL-159's; `database.dbml` is unchanged).

## API

| Method and path | What |
| --- | --- |
| `POST /api/video-practice/answers` | Now takes an optional `Idempotency-Key` (scoped to the caller); a retry returns the first answer and stores one row. A `transcriptId` that is not a transcript of `videoId` is **400** with a `transcriptId` field error (`MISMATCH`) |
| `GET /api/video-study/me/practice?videoId&kind&first&after` | The caller's answers, newest first, keyset on `(answered_at, id)`, one statement per page; both filters optional |
| `GET /api/video-study/me/videos/{videoId}/practice/latest` | The newest answer of each `(exercise_kind, segment_start_ms)` of one video in one `DISTINCT ON` statement (at most 3000 items); a video never practised answers an empty list |

The learner is always the caller, so another learner's answers are simply absent from every result.

## Streak rule

Recording an answer also runs one guarded `UPDATE video_learner` in the same transaction, on the
answer's study date (the day in the learner's time zone):

- same day as `last_study_date` (or earlier, e.g. after a time-zone change): no row matches, nothing changes;
- the day after `last_study_date`: `current_streak + 1`;
- any later day, or no study yet: `current_streak = 1`;
- `longest_streak = GREATEST(longest_streak, current_streak)`; `last_study_date` is set to the study date.

An idempotent replay does not run the use case again, so it cannot advance the streak twice. The
learner view does not expose the streak yet: the learning hub (TL-182) reads it.

## Decisions

- The answer endpoint stays `POST` with 201; the replay of a key answers 201 with the stored first result, like notes.
- `answers` (the typed words) are returned by the history so the study page can show what the learner wrote.
- Not done here: the mistakes read model (TL-185) and the hub (TL-182).
