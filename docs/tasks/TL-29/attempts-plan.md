# Exam attempts: plan

Jira: [TL-29](https://tama-nguyen.atlassian.net/browse/TL-29), with [TL-178](https://tama-nguyen.atlassian.net/browse/TL-178)
(who may read a paper). Written 2026-12-24 on `main` `4be5699d`. Free numbers: changesets `assessment/006`,
`007`; dev seed `data/dev/009`.

Sources: roadmap §4.5, §4.6 and §6 (`docs/tasks/TL-207/backend-integration-roadmap.md`), SRS v0.7 UC-017,
UC-018, UC-068, the web mock (`entities/learning/assessment/assessmentRuntime.*`, `attemptOrder.*`,
`attemptIntegrity.selectors.ts`) and `qa-test-cases/04-rounds-attempts`.

## 1. Result

A student starts or resumes an attempt on an open round, answers with autosave, and hands in. The server
owns the deadline, the order of questions and options, the leave count and every automatic hand-in (clock,
leave limit, teacher closing). No response a student can get contains a key or an explanation. Scoring,
"late", the hand-in notice and practice release stay in TL-30 + TL-179: a paper handed in here waits
unscored.

## 2. Where the sources disagree

| Topic | Roadmap / mock | Decided | This plan |
| --- | --- | --- | --- |
| Who hands in | Roadmap puts hand-in (once, receipt) in TL-30 | The clock, the leave limit and the teacher's close must hand in here, so the hand-in itself is needed now | Hand-in (state change, kind, receipt) is in TL-29; TL-30 scores it on the same event |
| Deadline | Roadmap: min(start + duration, closing) | SRS REQ-017-01 also counts the due date when late work is refused | min(closing, start + duration, due date if `latePolicy = REJECT`) |
| Saving | Mock sends every answer with one attempt revision | Roadmap: one row per question, an older save never replaces a newer one | Per-answer `version`; a save carries the version it was based on (§5.3) |
| Restricted student at the deadline | §6 decision 8: nothing handed in | Decision of 2026-12-24 (SRS REQ-017-03): handed in with what was saved, like everyone | Handed in by the clock or the close; never refused by the job |
| Leave limit | Mock: the client hands in | REQ-068-02: the server ends it | The leave that reaches the limit hands in, in the same transaction |
| Question groups | Mock: `groupOrder` setting, passages | The backend has sections only, no group setting | Questions shuffle inside a section; sections keep their order |
| True/false group answer | Mock: selected ids = statements marked true | "False" and "not answered" must differ | `statementAnswers` `{statementId, value}` per statement |
| Pictures of a paper | Not mentioned | A picture opens to its owner only until a module's policy lets others in | A student opens the prompt and choice pictures of a paper they have an attempt on, never an explanation's or an answer's |
| TL-178 sharing screens | Jira: share dialog, "shared with me" | Roadmap: "shared" does not exist in the product | Only the paper read decision (§5.6) |

## 3. Module

`trellis-assessment`, new feature `attempt` (`domain/attempt`, `application/attempt/{usecase,support,port,view,mapper}`,
`infrastructure/persistence/attempt`, `web/rest`). It reads rounds through `application/round/support`
(`StudentRounds`, `RoundRoster`, `RoundClock`) and question revisions through the question support classes; no new
module dependency. The student endpoints are a `MyAttemptController` in this module's `web/rest`, so no
public `api` interface is needed for them.

## 4. Tables (changeset `assessment/006-exam-attempt.sql`)

No foreign keys (ADR 0004). `database.dbml` changes in the same commit.

- `exam_attempt`: `id`, `round_id`, `student_id`, `number` (1..), `state` (`RUNNING`, `HANDED_IN`),
  `question_set_revision` (pinned from the round), `started_at`, `deadline_at` (null = none), `handed_in_at`,
  `hand_in_kind` (`STUDENT`, `CLOCK`, `LEAVE_LIMIT`, `TEACHER_CLOSED`), `question_order` JSONB,
  `option_order` JSONB, `leave_count`, `version`, `created_at`, `updated_at`.
  - unique `(round_id, student_id, number)`;
  - partial unique `(round_id, student_id) WHERE state = 'RUNNING'` (one running attempt);
  - partial index `(deadline_at) WHERE state = 'RUNNING' AND deadline_at IS NOT NULL` for the expiry job.
- `exam_attempt_answer`: `id`, `attempt_id`, `question_revision_id`, `response` JSONB, `version`,
  `saved_at`; unique `(attempt_id, question_revision_id)`.
- `exam_attempt_event`: `id`, `attempt_id`, `kind` (`STARTED`, `RESUMED`, `LEFT`, `FULL_SCREEN_LEFT`,
  `HANDED_IN`), `client_event_id` (nullable), `left_at`, `returned_at`, `client_address` INET (nullable),
  `user_agent`, `created_at`; partial unique `(attempt_id, client_event_id) WHERE client_event_id IS NOT NULL`.

`assessment/007-exam-attempt-permissions.sql`: `attempt:take` for `learner` (start, save, leave, hand in).
Reads keep `assignment:read`.

## 5. Rules

### 5.1 Start or resume

`POST /api/me/assignments/{roundId}/attempts`, `Idempotency-Key` optional.

1. The round is held in share mode first, so a close or cancel cannot slip between the checks and the new
   paper; it must be seen by the student (else 404) and be `OPEN` at `now` (else `EXAM_ROUND_STATE`).
2. Lock the participant row (upsert it first: `INSERT ... ON CONFLICT DO NOTHING`, then `SELECT ... FOR UPDATE`).
3. A running attempt exists: settle it (§5.4). Restricted or invalidated participant →
   `ATTEMPT_NOT_ALLOWED` (409). Still running → return it (event `RESUMED`).
4. Attempts used ≥ `maxAttempts` →
   `ATTEMPT_LIMIT_REACHED` (409). Deadline already past → `ATTEMPT_WINDOW_OVER` (409).
5. Create attempt `number = used + 1`, pin the round's exam revision, compute `deadline_at` (§2), the order
   (§5.5), set `participant.started_at` on the first attempt (this makes `startedCount` and the edit locks of
   TL-189 real), write event `STARTED` with the request's `ClientAddress` and user agent.

20 parallel starts give one attempt: they wait for each other on the participant row, and the partial unique
index backs that up. A hand-in by the clock stays even when the request is then refused.

### 5.2 The paper a student gets

`AttemptView`: id, number, state, startedAt, deadlineAt, serverNow, leaveCount, leaveLimit, requireFullScreen,
sections in order with questions in the attempt's order: questionRevisionId, type, prompt, content (stored
content is already neutral, `QuestionBody.neutralized()`), points, options in the attempt's order; and the
saved answers with their versions. Never the key, never the explanation (§5.6). `GET /api/me/attempts/{id}`
returns it after settling.

### 5.3 Saving answers

`PUT /api/me/attempts/{id}/answers` with `[{questionRevisionId, response, baseVersion}]` (1..50 items).

- The attempt must be the caller's (else 404), running after settling, the participant not restricted or
  invalidated (`ATTEMPT_BLOCKED`, 409; answers kept), and `now ≤ deadline + 30 s` (`ATTEMPT_OVER`, 409).
- Each item: the question must be on the pinned paper (422 otherwise); the response must fit the type
  (single choice: one option id; multiple: ids; true/false: `value`; true/false group: `statementAnswers`;
  short answer and essay: `text` ≤ 20 000 code points; pair: `pairs`, partial allowed; ordering: `orderedIds`,
  all ids once).
- Stored only when `baseVersion` equals the row's version (0 for a new row); then `version + 1`. Otherwise
  the row is left alone and its current value comes back marked `stale`, so a second tab never erases a
  newer answer and a resent save is harmless.
- Answers that arrive in the grace window are kept; `saved_at` is capped at the deadline.
- A batch is checked whole before anything is written. An empty response (or an empty list) clears the answer.
  Matching and ordering ids are those of the paper: the stored content renumbers them.

### 5.4 Hand-in and settling

- `POST /api/me/attempts/{id}/hand-in` with optional last answers (same shape as §5.3, saved first). A
  handed-in attempt returns the same receipt (`handedInAt`, `kind`, `answeredCount`), whatever is sent again.
  Allowed until `deadline + 30 s`. Before the deadline the kind is `STUDENT`; at or after it the kind is `CLOCK` and
  `handed_in_at` = deadline, so a page that hands in when its countdown reaches 0 gets "by the clock".
- **Settling:** any read or write that meets a running attempt with `now > deadline + 30 s` hands it in first:
  kind `CLOCK`, `handed_in_at` = deadline, with what was saved.
- **Expiry job** `SettleDueAttemptsUseCase` (`@DistributedLock`, batches of 50, `FOR UPDATE SKIP LOCKED` on the
  partial index) every 30 s in the existing round worker, so an abandoned attempt is handed in without a read.
- **Teacher closes** (`CloseRoundUseCase`, after `confirmRunning`): every running attempt of the round is handed in
  in the same transaction, kind `TEACHER_CLOSED`, `handed_in_at` = the close time. A round closed by its
  closing time needs nothing: every deadline is at or before it.
- **Cancel** still refuses while someone is taking it (`EXAM_ROUND_IN_USE`, from real counts now). A barred
  student's running paper is handed in by the cancel (`TEACHER_CLOSED`): without a deadline nothing else would.
- A barred student's hand-in is refused like their saves (`ATTEMPT_BLOCKED`).
- A running attempt whose time has passed counts as handed in on the student's list and the teacher's
  counts, which read only; the job or the next access to the attempt stores it.
- Restricted or removed students: their running attempt is handed in by the clock or the close like everyone's.
  Back before the deadline, they continue the same attempt (§5.1 step 3 returns it once the restriction is lifted).

### 5.5 Order

Computed once at start and stored. Same algorithm as the web mock (`attemptOrder.selectors.ts`): FNV-1a of
the seed string into mulberry32, then Fisher-Yates. Seeds: `<attemptId>:questions:<sectionPosition>` when
`shuffleQuestions`, `<attemptId>:options:<questionRevisionId>` when `shuffleOptions`, options only for
single and multiple choice. Shared vectors `contracts/testdata/attempt-order.json` (seeds and expected
permutations) pinned by `SharedVectorsTest` and a web test.

### 5.6 Who may read a paper (TL-178)

One support class `PaperAccess` decides, used by every attempt read:

| Reader | Gets |
| --- | --- |
| Round owner | Everything (TL-190 builds the screens) |
| The attempt's student, running or handed in, before release | Questions and their own answers; no key, no explanation, no score |
| The attempt's student after release | What the release allows (TL-190) |
| Anyone else, another teacher included | 404 |

The student must still see the round: removed from every class of it, their attempt answers 404 like the
round itself, until they are back.

A test asserts that no student attempt response contains a key or explanation field.

### 5.7 Leaving the page

`POST /api/me/attempts/{id}/leaves` with `[{clientEventId, kind (LEFT | FULL_SCREEN_LEFT), leftAt, returnedAt}]`.

- Deduplicated by `(attempt, clientEventId)`; a resend counts once.
- `leftAt` and `returnedAt` are device times, kept between `started_at` and the moment received (REQ-068-04),
  so a leave sent late after a network loss still counts.
- `FULL_SCREEN_LEFT` counts only when the round requires full screen. Each counted leave adds 1 to
  `leave_count`; reaching `leaveLimit` hands in with kind `LEAVE_LIMIT` in the same transaction.
- A leave for a handed-in attempt is stored (for the teacher) but changes nothing. `returnedAt` may be left out.
  The answer is the attempt's `leaveCount`, `leaveLimit`, state and hand-in.
- The request's address and user agent are stored on the event; teachers will see the address masked (TL-190).
- **Address retention:** a daily job clears `client_address` and `user_agent` of events whose round closed (or
  was cancelled) more than 12 months ago (§6 decisions 9 and 16).

### 5.8 The student's list and the teacher's counts

- `StudentRounds.statusOf` gains `IN_PROGRESS` (a running attempt) and `HANDED_IN` (none running, at least one
  handed in, and no attempt left or the round closed). Same values as the mock's `learnerRounds`. A passed refusing due date counts as no attempt left.
- The assignment item and detail gain `attemptsUsed`, `runningAttemptId`, `canStart` (open, attempts left, not
  restricted).
- They also carry `lastHandedInAt` and `lastHandInKind`, of the latest handed-in attempt of the round (null when
  none; an overdue one counts as `CLOCK` at its deadline), read with the same batched query as `attemptsUsed`.
- A reminder is refused for a student who handed in and has nothing running.
- `RoundParticipantStatus` gains `HANDED_IN`; `ParticipantCounts` reads attempts (`taking` = running, not
  restricted).

## 6. API

| Method and path | Caller |
| --- | --- |
| `POST /api/me/assignments/{roundId}/attempts` | student, `attempt:take` |
| `GET /api/me/attempts/{attemptId}` | student, `assignment:read` |
| `PUT /api/me/attempts/{attemptId}/answers` | student, `attempt:take` |
| `POST /api/me/attempts/{attemptId}/leaves` | student, `attempt:take` |
| `POST /api/me/attempts/{attemptId}/hand-in` | student, `attempt:take` |

Writes are rate limited (`AssessmentRateLimitPolicies`, a new `ATTEMPT_WRITE` of 120 a minute per student:
autosave sends about one a second). New error codes in `AssessmentErrorCode`: `ATTEMPT_NOT_ALLOWED`, `ATTEMPT_LIMIT_REACHED`,
`ATTEMPT_WINDOW_OVER`, `ATTEMPT_BLOCKED`, `ATTEMPT_OVER`, `ATTEMPT_NOT_FOUND` (404), `ATTEMPT_INVALID` (422: an
answer or leave that does not fit). Contracts regenerated. The start answers 200 with the `AttemptView`.

## 7. Web (`trellis-web`)

- `LiveAssignmentDetail`: a start or resume button when `canStart` or `runningAttemptId`; before the first start, a
  notice of the rules (duration, attempts, full screen, leave limit, "results come later"). A handed-in round
  shows "Đã nộp" with the time and no score.
- The take route works on the real API: a live adapter for `ExamTakingPage` (`useAttemptWork`) over the new
  endpoints: autosave about 1 s after a change (text: after typing stops), per-answer `baseVersion`, a
  `stale` answer replaces the local one with a short note, `beforeunload` warning while unsaved, countdown from
  `deadlineAt` corrected by `serverNow`, hand-in at 0, leave events with a uuid `clientEventId` queued while
  offline, full screen requested on start. 5 questions a page, as today.
- After hand-in: a receipt page ("Bạn đã nộp bài", time, how it was handed in), no score.
- The mock (`MOCK_DOMAIN.ROUNDS`) stays as it is. Copy in vi/en/zh; five screen states; 375 px.

## 8. Commits and checks

| # | Content | Done when |
| --- | --- | --- |
| 1 | Tables, permission, start/resume, paper view, order, shared vectors, `PaperAccess` | 20 parallel starts give one attempt; no key in any student response; vectors pass in Java |
| 2 | Answers, hand-in, settling, expiry job, teacher close hands in, student status and counts | An abandoned attempt is handed in by the job; a stale save does not overwrite; close hands in running papers |
| 3 | Leaves, leave limit, address retention | A resent leave counts once; the limit hands in on the server |
| 4 | Web: start, live taking page, receipt (web repo) | Browser on a fresh stack: start, answer, reload and resume with the same deadline, two tabs, leave limit, close by the teacher |

QA cases: `04-rounds-attempts` RND-018, 019, 021, 023, 029, 035, 103-115, 142-148, 161-163, 166.
Gate: `./gradlew spotlessApply`, then `./gradlew build`; web gate as in its `AGENTS.md`.

## 9. Decided by the owner

- 2026-12-24: open questions settled "as is usual": closing by hand while people take the paper hands them in
  (kind `TEACHER_CLOSED`, an automatic hand-in, no "cần xem" flag for that reason alone); a student back after
  the deadline cannot continue; a left-open attempt is handed in at its deadline; leaves sent after a network
  loss count, capped at the time received; an attempt with a duration that runs out before the close is handed
  in at its own deadline.
