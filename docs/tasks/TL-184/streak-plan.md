# Review today and the streak: plan

Covers TL-184 and TL-187. Written 2026-12-24 against the TL-50 branch (`feat/TL-50-review`), not `main`:
re-check names after it merges.

## 1. Result

The review home shows what the mock shows, from the server: streak, 30-day retention, minutes for today,
and the month calendar with its day panel. The end of a review session shows the streak.
A study day starts at 04:00 everywhere.

## 2. Where the sources disagree

| Topic | Jira | Mock + roadmap | This plan |
| --- | --- | --- | --- |
| Mistakes in the session | Mix recent exam mistakes in | Missed video sentences already become cards (TL-50); exam mistakes have their own notebook | **Mock.** No second session builder. Exam mistakes stay in TL-185 |
| Daily minutes goal | Learner sets a goal | No such setting or screen | **Mock**: left out (§8) |
| "Cards learned" | Cards with one good review | Card groups (new, learning, young, mature) | **Mock**; TL-50 already serves them |
| Scheduler | SM-2 | FSRS (ADR 0022) | FSRS |

## 3. The streak is read, not counted

TL-160 keeps `current_streak`, `longest_streak` and `last_study_date` on `video_learner`. A counter cannot
follow an undo: when the day's only answer is taken back, the day must stop counting (REV-059). No API
returns these columns, so:

- the streak is computed from the distinct study days of `review_log` (rows not undone) and
  `video_practice_answer`; TL-217 adds own-set runs to the same query;
- it counts back from today, or from yesterday while today has no answer yet; at most 400 days, as in
  the mock;
- `recordStudyDay`, `advanceStreak` and the three fields in the code go away; the columns stay for now (§4).

A resend changes nothing (one row per client id), two devices see one number, and deleting a card
keeps the day because the log stays.

## 4. Data (`learning-content/014-study-day-at-four.sql`)

1. Recompute `video_practice_answer.study_date` as
   `((answered_at AT TIME ZONE l.time_zone) - INTERVAL '4 hours')::date`, joined to `video_learner`. The zone
   at answer time was never stored, so the learner's current zone is used.
2. Index `video_practice_answer (learner_id, study_date)`. `review_log` already has its own.

The three streak columns stay in the table, unmapped and marked unused in a column comment: the owner asked
on 2026-12-24 that no local data is dropped. Dropping them is a later changeset, on the owner's word. Their
defaults keep inserts working.

Rollback drops the index; the recomputed dates are not turned back. `database.dbml` changes in the same
commit. `RecordPracticeAnswerUseCase` switches to `StudyDay.of` in that commit too, or old and new days mix.

Each row keeps the day it had when it was written, so changing the time zone later never moves past days
(REV-058).

## 5. API (`ReviewOverviewController`, permission as the forecast)

| Method and path | Returns |
| --- | --- |
| `GET /api/review/progress` | `streak`, `studiedToday`, `retention` (0–1 or null), `minutesToday` |
| `GET /api/review/days?month=YYYY-MM` | every day of the month: answers, count per rating, minutes; from today on also cards due |
| `GET /api/review/days/{date}/answers?first&after` | the answers of that day, newest first; `cardId` is null when the card was deleted |
| `GET /api/review/days/{date}/due?first&after` | the cards due that day; today includes overdue ones |

- **Retention:** answers on cards in state `REVIEW` over the last 30 study days, share rated good or easy;
  null without any. New and learning cards do not count (REV-038).
- **Minutes:** cards in today's queue × the learner's median answer time, rounded up, at least 1; 10 seconds
  per card before there is history. The median reads the newest 200 answers, so it stays one short index
  scan; the mock reads all of them and changes to match.
- **Calendar due counts** reuse the forecast query with a start and an end day. Past days have none.
- Undone answers are left out everywhere. Another learner's data is never reachable: the learner comes from
  the session, not from the request.
- A malformed month or date is 400 `VALIDATION_FAILED`, as `days` in the forecast.

## 6. Web

- `LiveReviewHome` stops passing `streak: 0`, `retention: null` and `showHistory={false}`. `ReviewCalendar`
  and `DayPanel` take data instead of the sample store, so the mock and the real page share one component.
- The calendar loads its month on demand and keeps the previous month visible meanwhile; the day panel loads
  when opened. Each has its own error with a retry: a failed calendar does not hide today's cards.
- `ReviewSummary` reads the streak once the batch is saved. Answering or undoing refreshes progress and the
  open month.
- The practice home's streak tile stays on the sample store until TL-217.
- vi/en/zh, keyboard (arrow keys already work in the grid), 375 px, no raw ids.

## 7. Commits and checks

| # | Content | Done when |
| --- | --- | --- |
| 1 | Backend: changeset 014, `StudyDay` in practice answers, streak query, `/progress` | 03:59 and 04:01 are two study days; undoing the day's only answer drops the day; a missed day gives 0, then 1; fill-in counts |
| 2 | Backend: `/days` and the two day lists, OpenAPI | An answer at 01:00 is on the previous day; the month equals the mock's on the same data |
| 3 | Web: home, calendar, day panel, session end | The figures match the API on the real stack, checked in the browser at 1440 and 375 px, light and dark |

Tests: one per "Done when", plus a migration check with rows before and after 04:00. Gates: backend
`spotlessApply`, targeted tests, `./gradlew build`; web gate, `contracts:check`, build.

QA (`qa-test-cases/data/07-review-streak.json`): REV-037, 038, 042 (calendar half), 051, 053–059. REV-052
passes for two of its three sources; the third is TL-217. REV-040 is the TL-50 empty state.

## 8. Decided by the owner on 2026-12-24

1. The daily minutes goal (Jira TL-187) is left out of Release 1; the mock has no screen for it.
2. Exam mistakes are not mixed into the daily session. They stay in the notebook (TL-185); missed video
   sentences already come back as cards.
3. When a learner changes time zone, past days keep the date they had; the streak can shift by at most the
   day of the change.
