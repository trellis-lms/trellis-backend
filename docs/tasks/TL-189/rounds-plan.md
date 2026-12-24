# Assigning exams: plan

Jira: [TL-189](https://tama-nguyen.atlassian.net/browse/TL-189). Written 2026-12-24 against backend
`origin/main` `aec94444`, checked again against `b54b6063` the same day:
- `trellis-assessment`, `trellis-classroom` and `trellis-notification` are unchanged since then.
- `assessment/004` and `005` are still free.
- The next dev seed is `data/dev/009`.

In the code an assigned exam is a **round**; on screen it is "lần giao đề".

## 1. Result

A teacher assigns a saved exam to classes or chosen students, now or at a set time, and opens, closes,
cancels, archives or reminds. A student sees it in the to-do list with the right status and gets one
notice. Starting the exam is TL-29: until then the start button stays hidden on the real API, so this
ticket does not go live alone.

## 2. Where the sources disagree

| Topic | Jira or mock | Decided | This plan |
| --- | --- | --- | --- |
| Closing while people take it | Mock and RND-021 refuse | Decision 6: warn with the number, hand their papers in | **Decision 6.** RND-021 and the mock change; the hand-in itself comes with TL-29 |
| Opening early | Mock keeps the old opening time | Decision 7: opening time becomes now | **Decision 7**; answers RND-014 |
| Who is in a round | Mock copies the class on opening | Roadmap: read the roster | **Roster** (§5) |
| Classes per round | Mock has one | QA RND-009 uses two | **Several**, all of the same teacher |
| Settings with no effect | Mock marks them "not enforced yet" | Roadmap: not stored | **Hidden** on the real API |
| Flashcard sets as study material | Jira | Not in the mock | Out |

## 3. Module

Feature `round` inside `trellis-assessment`: a round pins an exam revision and TL-29's attempts pin the
round. New one-way dependencies on classroom `api` (`ClassRoster`, `ClassArchiveBlockers`) and notification
`api` (the inbox event); ADR 0015 says "only common and platform", so it gets an amendment in commit 1.
Classroom never depends on assessment, so there is no cycle.

## 4. Tables (`assessment/004-exam-round.sql`)

| Table | Main columns and constraints |
| --- | --- |
| `exam_round` | `owner_id`, `question_set_id`, `question_set_revision`, `name` (1–160), `mode` (`EXAM`, `PRACTICE`, `HOMEWORK`), `state`, `audience` (`CLASSES`, `STUDENTS`), `opens_at`, `closes_at`, `due_at`, `late_policy`, `duration_minutes` (1–480 or null), `max_attempts` (1–20 or null), `shuffle_questions`, `shuffle_options`, `require_full_screen`, `leave_limit` (1–10 or null), release rule per part, `threshold`, `hide_incorrect_answers`, `instructions` and `notice` (JSONB rich text), `paper_header`, `published_at`, `closed_at`, `version`. Checks: closing after opening; due after opening and not after closing |
| `exam_round_class` | unique `(round_id, class_id)`, index `(class_id, round_id)` |
| `exam_round_student` | unique `(round_id, student_id)`, index `(student_id, round_id)`; chosen students only |
| `exam_round_participant` | unique `(round_id, student_id)`, `alias` (≤40), `restricted_at`, `invalidated_at`, `started_at`; created on first start, restriction or alias |
| `exam_round_event` | who did what, when and why (open, close, cancel, archive, restrict, alias…) |
| `exam_round_reminder` | `text` (≤500), `sent_at`, recipient ids |

Partial index on `(opens_at)` for scheduled and `(closes_at)` for open rounds, for the job. `005` adds
`exam-round:read` and `exam-round:manage` for `instructor`, `assignment:read` for `learner`.
`database.dbml` changes in the same commits.

## 5. Rules

- **Pinned revision.** The round stores `(question_set_id, revision)`. Saving the exam again changes nothing
  in the round; a new round takes the newest revision (RND-017).
- **State by time.** A job every 30 seconds opens and closes due rounds with `FOR UPDATE SKIP LOCKED`. Every
  read and write also computes the state from the clock through one `RoundClock`, so a late job never
  lets anyone in early or late.
- **Commands** lock the round row and take `If-Match`.

| Command | Allowed from | Notes |
| --- | --- | --- |
| Assign | new | Opens now, or schedules when `opensAt` is ahead |
| Open | draft, scheduled | `opensAt` becomes now |
| Close | open | Answers with the number of people still taking it; needs `confirmRunning=true` when above 0 |
| Cancel | draft, scheduled, open | 409 while anyone is taking it |
| Archive | closed | 409 while papers wait for grading or release (enforced from TL-190) |

- **Reasons** are required for close, cancel, archive, restrict, restore, alias, and edits once someone has
  started; blank is 422. Assigning, opening and reminding need none.
- **Editing.** After opening, the audience is fixed. After the first start, mode, times, duration, attempts,
  late policy and leave rules are fixed too: 409 (RND-018–020). Name, instructions and the release rule stay
  editable.
- **Closing time.** `closesAt` is the plan; `closedAt` is when the round actually stopped taking work (an
  early close moves only the latter). The teacher's list and detail and the student's item carry both.
- **A round opened without times** may still be given `closesAt` by an edit. Its `opensAt` is then stored as
  `publishedAt`, so both ends exist and the window and due-date checks apply unchanged. The new closing time
  must be in the future; after the first start it is fixed like any other.
- **Alias.** A null or blank alias on `PUT …/alias` removes it; a reason is still required.
- **Presets** are filled in by the web and checked by the server: exam 30 minutes and 1 attempt, practice
  unlimited, homework no time limit and 1 attempt.
- **Who is in it.** Classes: active members now, plus anyone with a participant row, each once even when in
  two classes. Chosen students: the stored list, who must be active members of one of the teacher's classes
  when saved. Removed from every class of the round: no access, the row and results stay for the teacher.
- **Joining later:** a class round still open or scheduled appears; a round closed before `joinedAt` is not
  shown and not missed. No notice for the late joiner.
- **Not found over forbidden:** another teacher's round, or a student outside it, is 404. Drafts are 404 for
  students.
- **Notices** go to the outbox in the transaction that opens the round, so opening by hand and by the job
  cannot both send. The event holds at most 500 recipients; larger rounds are split, with the round id
  as `dedupeKey`. A reminder is allowed only while open, only to students who have not handed in.
- **Class archive.** `ClassArchiveBlockers` returns scheduled and open rounds as `EXAM_ROUND`. Assigning
  checks that the class is not archived in the same transaction. Commit 3 must prove the race between
  the two is closed, by adding a locking method to the classroom `api` if a plain read cannot.

## 6. The student's list

`GET /api/me/assignments` lives in `trellis-app`, because TL-197 adds videos: each module gives its items
through one interface and the app merges them by due date, else closing, else opening date.

Status equals the mock's `learnerRounds`: handed in → `HANDED_IN`; closed or past closing → `MISSED`; not open
yet → `UPCOMING`; running attempt → `IN_PROGRESS`; else `TO_DO`. Cancelled rounds are left out. Only
`UPCOMING`, `TO_DO` and `MISSED` can occur before TL-29.

## 7. API

| Method and path | Caller |
| --- | --- |
| `GET /api/exam-rounds?state&classId&questionSetId&q&first&after` | teacher |
| `POST /api/exam-rounds` (`Idempotency-Key`; `draft` or assign) | teacher |
| `GET`, `PUT /api/exam-rounds/{id}` (`If-Match`) | teacher |
| `POST /api/exam-rounds/{id}/open`, `/close`, `/cancel`, `/archive` (`If-Match`) | teacher |
| `GET /api/exam-rounds/{id}/participants` | teacher |
| `POST /api/exam-rounds/{id}/participants/restrict`, `/restore`; `PUT …/{studentId}/alias` | teacher |
| `POST /api/exam-rounds/{id}/reminders` (`Idempotency-Key`) | teacher |
| `GET /api/me/assignments`, `GET /api/me/assignments/{roundId}` | student; no questions or keys |

Rate limit `assessment-round-write` 60/min; reminders 10/min. Names come from `UserDisplayNames`, one call per
page. Invalidating a paper needs an attempt, so RND-031 moves to TL-190.

## 8. Web

- `MOCK_DOMAIN.ROUNDS` with `isRoundsMocked`; real rounds need real classes and exams, so any of those mocked
  keeps rounds mocked.
- Screens: assign, round page (overview and settings), rounds list, `learn/assignments` and its detail.
  Results, insights, public link and the unenforced settings are hidden when real.
- The mock changes with decisions 6 and 7: closing shows how many are still working.
- Dates show in the viewer's zone and are sent in UTC (RND-016). 409 and 412 keep the form.
- vi/en/zh, five states, keyboard, 375 px, no raw ids.

## 9. Commits and checks

| # | Content | Done when |
| --- | --- | --- |
| 1 | Tables, permissions, ADR amendment, create, edit, list, detail | Another teacher gets 404; limits 0/1/480/481 and 0/1/20/21 behave; saving the exam again leaves the round unchanged |
| 2 | State commands, job, `ROUND_OPENED` | Job and manual open at once give one opening and one notice each; a round past closing reads closed with the job stopped |
| 3 | Participants, reminders, class archive blocker | A student in two classes appears once; a class with a scheduled round cannot be archived; assign and archive at once never leave an open round in an archived class |
| 4 | `/api/me/assignments` | Statuses equal `learnerRounds` on the same data; a student who joined late sees open rounds and no missed ones |
| 5 | Web | Teacher assigns, student sees it and the notice, on the real stack in the browser |

QA (`04-rounds-attempts`): RND-001–017, 020, 022, 024 (class half), 025–028, 030, 032–034, 036, 102. With TL-29:
018, 019, 021, 023, 029, 035, 103–115. Later: 031 (TL-190), 116 (TL-30). RND-021 must be rewritten to decision 6.

## 10. Decided by the owner on 2026-12-24

1. One round may go to several classes of the same teacher.
2. Settings with no real effect (exam password, proctoring, student details and similar) are hidden on the
   real API until each is enforced.
3. No start button before TL-29: TL-189 and TL-29 go live together.
