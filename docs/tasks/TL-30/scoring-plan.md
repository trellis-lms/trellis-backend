# Automatic scoring and practice release: plan

Jira: [TL-30](https://tama-nguyen.atlassian.net/browse/TL-30), [TL-179](https://tama-nguyen.atlassian.net/browse/TL-179).
Written 2026-12-24 against `feat/TL-29-attempts` `5a08b380`; the branch starts there because TL-29 was not merged yet,
and moves onto `main` once it is.

Sources: roadmap §4.6, §4.8 and §6 (decisions 10, 13), SRS v0.7 REQ-018-01 to 05, REQ-019-01, REQ-065-01,
REQ-067-01 to 03, the web mock (`assessmentHandIn.preview.ts`, `allowedDisclosures` and
`participantReleaseProjection` in `assessmentSession.selectors.ts`), `qa-test-cases/04` and `05`.

## 1. Result

Every paper handed in, whoever hands it in, gets one score for the questions a machine can mark, in the same
transaction. When the teacher chose results at once, a paper with nothing left to mark is released as it is
handed in and the student sees what the round allows, whatever the round's purpose. Otherwise it waits for the
teacher. A paper with an answered essay sends the teacher one
notice.

## 2. Where the sources disagree

| Topic | Source | This plan |
| --- | --- | --- |
| Hand-in once, receipt | Jira puts it in TL-30 | Done in TL-29; only scoring is added |
| Who gets results at once | SRS and mock: practice only | Owner, 2026-12-24: the teacher's setting, for every purpose (§4.3) |
| Practice | Jira: feedback after each answer, retry wrong items | Roadmap: the whole paper after hand-in; retry is TL-218 |
| Wrong answers to the mistakes data | Jira | After Release 1 (decision 17). Answers and grades keep all it needs |
| `NEVER` everywhere | Mock makes no release when no part is open now | A release is made when any part is not `NEVER`, so "after closing" opens by itself (roadmap §4.8) |
| Barred student | Mock makes no practice release | Release is made, but nothing opens while they are barred, so lifting the restriction needs no repair |
| Student result page | Jira: TL-31 | The read and the page come here, because practice needs them; TL-190 + TL-31 reuse them |

## 3. Tables (`assessment/008-exam-grade.sql`)

`exam_round` gains `statement_scoring` (`ALL_OR_NOTHING`, `PARTIAL`; existing rounds get `ALL_OR_NOTHING`): the
teacher's choice of how a true/false group is marked (§4.1). It is a round setting, not part of the exam, so
the same exam can be given both ways. Locked once someone has started, like the duration.

`exam_round` also gains `release_at_hand_in` BOOLEAN: existing `PRACTICE` rounds get true, the others false. Like the
other release rules it can be changed at any time, and applies to papers handed in after the change.

Append-only, no foreign keys (ADR 0004). `database.dbml` changes in the same commit.

- `exam_grade`: `id`, `attempt_id`, `number` (1..), `score` NUMERIC(8,2) (sum of the marked questions),
  `max_score` NUMERIC(8,2), `pending_count`, `graded_by` (null = automatic), `reason` (null here), `created_at`;
  unique `(attempt_id, number)`. The highest number is the current grade.
- `exam_grade_item`: `id`, `grade_id`, `question_revision_id`, `points` NUMERIC(6,2) (null = waits for the
  teacher), `max_points`; unique `(grade_id, question_revision_id)`.
- `exam_release`: `id`, `attempt_id`, `number`, `grade_id`, the four channel rules, `threshold`,
  `hide_incorrect_answers`, `released_by` (null = automatic), `created_at`; unique `(attempt_id, number)`.
  It copies the round's rules, so a later policy change stays hidden until the next release.

TL-190 adds rows to these tables, no new columns for the score.

## 4. Rules

### 4.1 Marking

`domain/grading/policy/ObjectiveMarking`, pure: `(QuestionBody, AnswerResponse or null, StatementScoring) -> share of the points from 0 to 1 | needs a person`.

| Type | Correct when |
| --- | --- |
| Single, multiple choice | The chosen ids are exactly the correct ids, in any order |
| True/false | `value` equals the key; not answered is wrong |
| True/false group | Every statement is answered and right; with `PARTIAL`, see below |
| Short answer | Equal to one accepted answer after normalizing |
| Matching | Every left entry has its right entry |
| Ordering | Same ids in the same order |
| Essay | Blank or only spaces: 0, needs nobody. Otherwise needs a person |

- All or nothing: full points of the item in the pinned exam revision, or 0. `BigDecimal` only.
- **Partial true/false group**, when the round says so: with 4 statements, 1, 2, 3 or 4 right give 10%, 25%, 50%
  or 100% (the national school-leaving exam's scale). With 2, 3, 5 or 6 statements, the share that is right. An unanswered
  statement is not right. Points are rounded half up to two decimals. No other type gives part of the points.
- **Normalizing** a short answer: NFC, trim, runs of white space to one space, lower case with `Locale.ROOT`.
  Accents and punctuation count (decision 10). White space means what the web's `\s` means, including the
  full-width space U+3000 and the no-break space, which Java's `strip` and `\s` miss.
  Shared vectors `contracts/testdata/short-answer.json`, pinned in Java and in the web's mock marking.
- Marking never throws for a stored question: the expiry job hands in 50 papers per transaction, and one
  that fails would hold back the other 49. Something unexpected counts as "needs a person" and is logged
  with ids only, never with the answer or the key.

### 4.2 When

`AttemptSettling.handIn` is the one way a paper is handed in, and it holds the row lock. It calls
`AttemptScoring.score(ctx, round, attempt)` after the state change: student, clock, leave limit, teacher
closing and the job are all covered, in the same transaction. The unique index backs up "one score".
Closing a round and the expiry job hand in many papers: read the pinned exam once per
`(question_set_id, revision)`, and answers in one query for the batch.

The request context has to reach `settle` and `handIn` for the outbox; the job already has one.

**Papers handed in before this change** have no grade, and the encrypted key rules out SQL. The round worker
scores them in batches of 50 (handed in, no grade yet), without notices. This keeps local data usable.

### 4.3 Results at once

After scoring: `release_at_hand_in`, `pending_count = 0` and at least one rule not `NEVER` → a release with
`released_by` null. The mode is not looked at; the web's defaults are on for practice, off for exams and homework.
In an exam the score opens at once, and §4.4 still keeps answers and explanations shut until the round closes.
A paper with an answered essay waits for the teacher (GRD-041). Blank essays do not hold it back (RND-164). No `RESULT_RELEASED` notice: the student is
looking at the page, or finds the result in their list.

### 4.4 What a student may read

`ReleasedPaper` decides from the latest release; used by every student read.

- Nothing when there is no release, the student is restricted or invalidated, or the round is cancelled.
- A channel is open when its rule is `FINAL`; `CLOSED` and the round is closed or archived; `THRESHOLD` and
  the released score is at or above the pinned threshold.
- In `EXAM` mode, answers and explanations stay shut until the round is closed or archived.
- `hide_incorrect_answers`: key and explanation only for questions with full points.
- Points per question show only where the key does, in every mode: the score channel and the answers channel are
  both open, and with `hide_incorrect_answers` the question has full points. So an exam still open shows the total
  by the score rule and no points per question.
- Shut parts are left out of the response, not sent empty with a flag. The pinned grade is shown, never the
  newest one.

### 4.5 Late

`late` = `handed_in_at > due_at`, computed when read. A paper handed in by the clock has its deadline as the
hand-in time, so it is never late by the grace alone. Shown to the student and in the teacher's list.

### 4.6 Notice to the teacher

`HAND_IN` when `pending_count > 0`: recipient the round's owner, subject the student's name (alias if set),
context the round's name (which is also the subject when the student has no name), target `EXAM_ATTEMPT`, dedupe key the attempt id, through the outbox in the same
transaction. The page to mark a paper comes with TL-190; until then the web sends this notice to the round's
page, where the paper shows as waiting.

## 5. API

| Method and path | What |
| --- | --- |
| `GET /api/me/attempts/{id}/result` | New. `assignment:read`. Hand-in facts, `late`, `status` (`WAITING`, `RELEASED`) and the open parts, questions in the order the student saw. 404 for anyone else |
| `GET /api/me/assignments`, `/{roundId}` | Adds `late` and `lastHandedInAttemptId` (the paper the web links to), and for that paper `resultStatus` (as on the result read), and `score`, `maxScore` when that channel is open. The detail also says `releaseAtHandIn`, true only when some part could open without the teacher |
| Teacher's participants of a round | Adds hand-in time, kind, `late`, and paper status (`TO_MARK`, `READY`, `RELEASED`); the score is the teacher's to see |

`GET /api/me/attempts/{id}` stays as it is: no key, no score.

## 6. Web

- `learn/results/[attemptId]` works on the real API with the mock's result design (`ResultDetail`,
  `ResultBreakdown`, `ResultChoices`): five states, "Chờ công bố kết quả" when waiting.
- The receipt links to it; when the paper was released at once, hand-in opens the result directly. The notice before
  starting says whether results come at once or later.
- "Nộp muộn", and the score when open, on the assignment list and page. Teacher's list: waiting, ready, released.
- Round settings get "Cách chấm câu đúng/sai nhiều mệnh đề": "Đúng hết mới có điểm" (default) or "Điểm từng phần",
  with the scale spelled out, shown only when the exam has such a question. The mock gets it first.
- Round settings get "Cho xem kết quả ngay khi nộp" beside the four release choices, with a note that essays wait for
  marking and that an exam's answers open only after it closes. The mock gets it first.
- Statements a) to f) typed as text are stored as multiple choice today, so the setting would not touch them. New
  ones are saved as a true/false group; questions already saved keep their type.
- Mistakes notes, review games and hints stay hidden on the real API (RND-154). Mock short-answer marking
  uses the shared vectors.
- vi/en/zh, 375 px. Opus builds the UI; screenshots go to the owner before merging.

## 7. Commits and checks

| # | Content | Done when |
| --- | --- | --- |
| 1 | Tables, marking, scoring on every hand-in, older papers, notice, `late` | 20 parallel hand-ins give one paper, one score, one notice; every hand-in kind scores |
| 2 | Results at once for every purpose, `ReleasedPaper`, result read, list and teacher fields | No unreleased score or key in any student response |
| 3 | Web (web repo) | Browser on a fresh stack |

Tests: a table of cases per question type, partial scoring for 2 to 6 statements; NFC, U+3000 and accents; decimals (1.75 of 1.75); a new exam
revision changes nothing; each hand-in kind; a failure while scoring leaves the paper running with no notice
(RND-116); every channel rule on both sides of closing and of the threshold; a response scan for keys.

QA cases: RND-116, 149 to 154, 164; GRD-024 to 034, 040 to 042.
The partial cases are new and need QA cases.
Gate: `./gradlew spotlessApply`, then `./gradlew build`; web gate as in its `AGENTS.md`.

## 8. Not here

Marking essays, regrades, releasing by hand, class statistics and CSV (TL-190 + TL-31); accepting one more
short answer after hand-in (a regrade, so TL-190); review games (TL-218); mistakes notebook (TL-185).

## 9. Decided by the owner

- 2026-12-24: when the teacher lets students see the score at once, they see it right after handing in, in exams and
  homework too.
- 2026-12-24: what a student sees after handing in follows the teacher's settings. How a true/false group is marked
  is the teacher's setting too (scale and default in §4.1 and §6 are this plan's proposal).
