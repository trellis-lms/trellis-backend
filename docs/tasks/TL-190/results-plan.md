# Grading, release and the gradebook: plan

Jira: [TL-190](https://tama-nguyen.atlassian.net/browse/TL-190) and
[TL-31](https://tama-nguyen.atlassian.net/browse/TL-31). Written 2026-12-25 against `origin/main` `a4f61f4d`.

## 1. Result

A teacher opens a handed-in paper, scores the essays, changes a score with a reason, releases results to
chosen students, voids a paper, and sees every score of their classes in one searchable table that
downloads to Excel. A student sees the released score with the teacher's comments, and a changed score
only after it is released again.

## 2. Decisions

| Topic | This plan |
| --- | --- |
| Store | TL-30's append-only `exam_grade`, `exam_grade_item`, `exam_release`. A new score is a new grade number; a release pins a grade and copies the round's rules |
| What a teacher may score | Essays, and questions the automatic marking left to a person. Automatic points are not edited here |
| Rubric | None in the bank, so one score and one comment per question (the mock's criteria stay a mock) |
| Points | 0 to the question's maximum, at most two decimals; more is refused, never rounded |
| Reason | Required when a question that already had points gets others or its comment changes; not for a first score |
| Counted paper | Highest fully marked paper, the earlier one on a tie. The teacher's view counts every marked paper, the student's only released ones |
| Paper a row opens | The newest while it waits for marking, else the counted one |
| Released again | "Changed" shows when the current score differs from the released one. A changed comment alone waits for the next release without that label |
| Notice | `RESULT_RELEASED` on a paper's first release, and again only when the score differs from the last released one; dedupe key: attempt id and grade number |
| Batch release | Refused whole when a chosen student has no paper, one still waiting, or nothing the round's rules could open; the problem names the students' ids |
| Other attempts | Releasing a student also releases their earlier marked papers that never were |
| Voided paper | Row `exam_round_participant.invalidated_at` exists; the student is barred like a restricted one. Reason required, no undo |
| Excel | The browser writes the file from the rows; the server only gives and audits them. No Excel library here |
| Flashcard figures of a class | Last slice (§8), in learning-content |

## 3. Schema (`assessment/009-grade-feedback.sql`)

- `exam_grade_item.feedback VARCHAR(2000)`.
- Index on `exam_attempt (round_id, student_id)` only if the existing unique index does not serve §5.
- `docs/architecture/database.dbml` in the same commit.

## 4. API

Every route needs the round's owner; anything else is 404. Reads take `exam-round:read`, writes
`exam-round:manage`. Writes lock the attempt (round first, then attempts by id) and are rate limited.

| Route | Does |
| --- | --- |
| `GET /api/exam-attempts/{id}` | The paper as its student saw it: sections, answers, key, explanation, points, maximum, comment, whether a person marks it; the student's name and alias; times, hand-in kind, late; leaves; masked network address and device; current grade number; release state; the student's other papers with the counted one named; previous and next paper of the round |
| `GET /api/exam-attempts/{id}/grades` | History, newest first: when, who (null = automatic), score, reason |
| `POST /api/exam-attempts/{id}/grades` | `{gradeNumber, items: [{questionRevisionId, points, feedback}], reason}`. Unnamed questions keep their points. `gradeNumber` behind the current one is 409. Same content writes nothing. When nothing waits any more, the paper's `HAND_IN` notice becomes read, in the same transaction |
| `POST /api/exam-rounds/{id}/releases` | `{papers: [{studentId, attemptId, gradeNumber}]}`, at most 200. A paper that is not the student's newest, or a stale grade, is 409. Allowed in an open, closed or archived round |
| `POST /api/exam-rounds/{id}/participants/invalidate` | `{studentIds, reason}` |
| `GET /api/gradebook` | §5, a page |
| `GET /api/gradebook/figures` | Rows, handed in, waiting, average, highest, lowest of the same filters |
| `POST /api/gradebook/exports` | All rows of the filters (at most 5,000, else 422) with the teacher's name; one audit entry with filters and row count, no names or scores |

`GET /participants` gains `attemptId`, `gradeNumber`, `releasedAt`; `PaperStatus` gains `CHANGED`. Archiving a
round is 409 while a paper waits for marking or release (a paper whose rules can never open is not waiting).
A round with `releaseAtHandIn` releases a paper by itself when its last essay is scored.
`GET /api/me/attempts/{id}/result` gains `feedback` per question, open with the score. The student's list
shows the highest released paper.

## 5. Gradebook

One row per student and round: rounds of the caller that are open, closed or archived; students as the
round's roster defines them, without restricted or voided ones. A row carries ids, name, email, class,
round name, given, due, hand-in status, hand-in time, marking status, score, maximum, score out of 10
(two decimals, half up) and the paper to open. A waiting paper has no score, never 0.

- **Paged in SQL.** One statement: the caller's rounds, joined to their students, a lateral pick of the
  paper (§2) and its grade and release. Order: given date descending, round id, name, student id; keyset
  cursor over all four. No row is loaded to be thrown away.
- **Other modules' data** goes in as arrays (`unnest`): class memberships from `ClassRoster`, names and
  emails from identity `api` (`UserContacts`, new), for the caller's own students only.
- **Filters**, all combined: `q` (name or email; case and Vietnamese marks ignored, matched over those
  contacts before the statement), `classId`, `roundId`, `status` (`HANDED_IN` includes late, `LATE`,
  `NOT_HANDED_IN`, `TO_MARK`, `READY`, `RELEASED`, `CHANGED`), `minScore` and `maxScore` out of 10, inclusive
  (minimum above maximum is 400), `handedInFrom` inclusive and `handedInTo` exclusive as instants.
- A student in two classes of one round is one row; its class is the filtered one, else the first by name.

## 6. Tests

Policy tests for points, reason, counted paper, status and notice rule. Integration: another teacher and a
student get 404 on every route; two teachers' tabs saving at once give one 409; regrade stays hidden until
released again; a batch with one waiting paper changes nothing; no unreleased score, key or comment in any
student response; gradebook pages meet without gaps or repeats, each filter, a constant number of
statements for 1 and 100 rows; export count equals the figures' and is audited.

## 7. Commits

1. Score papers by hand (paper, history, grades, comment, notice read).
2. Release, regrade, void, archive rule, student's comments and counted paper.
3. Gradebook, figures, export.
4. Web, in trellis-web on the TL-190 branch.
5. Flashcard figures of a class, after TL-197.

## 8. Flashcard figures of a class

`GET /api/video-assignments/card-figures?classId=` (learning-content, `video-lesson:read`, class owner; anyone
else as for the class's assignment list; archived classes stay readable):
`{groupTooSmall, minimumStudents, students, cardsDue, activeStudents, retention}`.

| Topic | Decision |
| --- | --- |
| Cards | Lesson-deck cards of video lessons given to the class (opened), held by current members. Personal cards never enter |
| `students` | Members holding at least one such card |
| `cardsDue` | Due now; new, suspended and buried cards are not due |
| `activeStudents` | At least one answer, not undone, in the last 7 days |
| `retention` | The learner statistic (`GOOD`/`EASY` share of answers on review cards, 30 study days) averaged over students: `LOW` under 70%, `FAIR` under 85%, else `GOOD` |
| Minimum group | Under 3 students: no figure. `retention` also needs 3 students with such answers. Accepted limit (2026-12-28): two readings around a removal show that student's share ([TL-192](../TL-192/README.md)) |
| Store | Computed on read in one statement over the existing indexes; no table, no changeset. About 0.6 s warm for 50 students with 2,000 lesson cards each |

Accepted limits: `activeStudents` of 0 or of all students says of each whether they reviewed this week (no
rating or schedule; the ticket asks for the count). A teacher who changes the roster, or fills it with own
accounts, can subtract two readings and learn one student's due count; no threshold prevents that.
