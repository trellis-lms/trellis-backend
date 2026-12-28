# TL-185 — [R1] Mistakes notebook across all contexts with retry and jump to the video segment

Jira: TL-185. Observed 2026-12-27, in progress.

| Document | Purpose / status | Affected | Commits |
| --- | --- | --- | --- |
| This index | Current | tables `mistake_item`, `mistake_event`, `mistake_paper`; `/api/me/mistakes`; permission `mistake:use`; `assessment.api.MistakeLog`, `ClassRoster.placesOf`; `RoundScheduleWorker` | the branch commit |

## Decisions

- The assessment module owns the notebook. Video answers are written in the same transaction through
  `MistakeLog`; learning-content already depends on assessment.
- `ResultDisclosure.openingTimes` is the only statement of when an exam answer may be shown. Its
  answer is stored per paper and recomputed on release, round save (open, close, cancel, archive),
  round settings edit, restriction and invalidation. Reads compare with the clock.
- Essays, replay games, live challenge and flashcards are not in the notebook. Matching and ordering
  are counted only. Guests have no entries.
- Own sets and video answers are backfilled in SQL; released exam papers by the round worker, because
  answer keys are encrypted.
- A video mistake is grouped by video (`video:<id>`), wherever it was made, and named by the video's
  own title, never by a lesson's; empty while the video has no title yet.
