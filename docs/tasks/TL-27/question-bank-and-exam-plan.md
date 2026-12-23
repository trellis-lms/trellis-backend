# Question bank, exams and revisions (TL-27, TL-28, TL-212)

Jira: [TL-27](https://tama-nguyen.atlassian.net/browse/TL-27). Status: **approved by the owner on 2026-12-23**, with the four proposals of section 5.
Canonical rules: [ADR 0015](../../adr/0015-assessment-module.md), [ADR 0004](../../adr/0004-persistence-jpa.md),
[ADR 0017](../../adr/0017-rest-only.md). Sources: SRS v0.6 UC-015/016, web mock decisions of
2026-12-22, `qa-test-cases/03-questions-exams.xlsx` (QST ids below).

## 1. Model

Everything a round will ever read is an immutable row. Only the "heads" change.

| Table | Kind | Main columns |
| --- | --- | --- |
| `question_bank` | head | `owner_id`, `name`, `subject`, `is_default`, `archived_at`, `version` |
| `question` | head | `owner_id`, `bank_id`, `current_revision` |
| `question_revision` | immutable | `question_id`, `number`, `question_type`, `prompt`, `content` JSONB, `answer_key` BYTEA (AES-GCM, with `answer_key_id` and `answer_key_nonce`; [ADR 0018](../../adr/0018-encrypted-answer-keys.md)), `explanation`, `subject`, `topic`, `difficulty`, `language` |
| `question_set` | head | `owner_id`, `bank_id`, `latest_revision`, `title` (for the list) |
| `question_set_revision` | immutable | `question_set_id`, `number`, `title`, `description`, `subject`, `essay_rubric_label`, `section_titles` JSONB, `total_points NUMERIC(8,2)` |
| `question_set_revision_item` | immutable | `revision_id`, `section_position`, `position`, `question_revision_id`, `points NUMERIC(6,2)` |

- Long ids, no foreign keys. Unique: `(question_id, number)`, `(question_set_id, number)`,
  `(revision_id, section_position, position)`; one default bank per owner (partial unique index).
- **Saving an exam is a new revision** (REQ-016-03). There is no draft state and no publish step.
- Editing a question adds a question revision. Exams keep the revision they were saved with
  (REQ-015-02, AT-015-01), so an edit never changes another exam or a round.
- A round (TL-189) will pin `(questionSetId, number)`.
- **Cross-bank:** an exam is filed in one bank; its items may point at any of the owner's questions.
  They are referenced, never copied.
- **Default bank** "Câu hỏi của tôi": created with the first question or exam when no bank is given;
  the unique index makes two concurrent first saves share it.

This replaces the roadmap's "JSONB snapshot of the exam": same guarantee, but questions keep stable
ids across revisions (needed for the picker, copy, and later statistics), and keys are stored once.

## 2. Question types

| Type | Content (learner may see) | Key |
| --- | --- | --- |
| `SINGLE_CHOICE`, `MULTIPLE_CHOICE` | 2–6 options | one / one or more option ids |
| `TRUE_FALSE` | the statement | boolean |
| `TRUE_FALSE_GROUP` | 2–6 statements | one boolean each |
| `SHORT_ANSWER` | — | 1–10 accepted answers |
| `PAIR` | 2–6 left and right entries | the pairs |
| `ORDERING` | 2–6 items | the order |
| `ESSAY` | — | none; graded by hand (TL-190) |

`CLOZE` from the old branch is dropped (not in the SRS or the mock). Points 0.01–100 with at most two
decimals, rejected rather than rounded. Option texts are unique after trimming. An exam has a title,
at least one question, at most 500, each question once; an essay needs the rubric label. `total_points`
is the sum of the item points; splitting a bare total stays in the web. Answer keys and explanations
are returned only to the owner; no learner read exists in this change.

## 3. API (REST)

| Endpoint | Notes |
| --- | --- |
| `GET/POST /api/question-banks` | list own with question counts; create |
| `PUT /api/question-banks/{id}`, `POST …/{id}/archive` | `If-Match`; no delete |
| `GET /api/questions` | picker and bank page: all banks; `bankId`, `q` (case-insensitive), `type`, `difficulty`, `subject`, `topic`; keyset; says whether an exam uses it |
| `GET /api/questions/{id}`, `POST /api/questions`, `PUT …/{id}` | `PUT` needs `If-Match` = `current_revision`; may move the bank |
| `GET /api/question-sets`, `GET …/{id}` | list own; latest revision with sections, questions, keys |
| `POST /api/question-sets` | whole exam at once, revision 1 (`Idempotency-Key`) |
| `PUT /api/question-sets/{id}/content` | whole exam, `If-Match`, appends a revision |
| `GET …/{id}/revisions`, `GET …/{id}/revisions/{number}` | history; replaces the roadmap's `POST …/revisions` |
| `GET /api/questions/{id}/revisions` | a question's saved versions, newest first |
| `POST /api/question-sets/{id}/question-copies` | copy into `{id}` with `If-Match`: `sourceQuestionSetId`, `questionRevisionIds` |

A new exam from chosen questions is `POST /api/question-sets` with their revision ids, so it needs no
endpoint of its own.

**Exam items** in `POST`/`PUT`: `{questionRevisionId?, points, question?}` inside ordered sections.

- id only: keep that revision (picked from the bank, or unchanged);
- id and body: a new revision of that question if the body differs;
- body only: a new question in the exam's bank.

**Versioning:** the `ETag` is the revision number (banks: `version`). Stale `If-Match` is 412, a
concurrent writer 409. An item that edits a question from a revision that is no longer the latest is
412, so two tabs never overwrite each other. Copy skips questions the target already has and is 422
when nothing is left; the source is never written.

**Access:** `question-set:read` and `question-set:manage`, granted to `instructor` only, with their
`permission` rows in the same changeset. Another owner's id answers 404. Writes are rate limited and
audited. The `question-set` grant lookup gets a real existence check.

**Contracts:** `exportApiContracts`, `generate.sh`, npm build, committed with each endpoint change.

## 4. Changesets and commits

Changesets under `schema/assessment/`: `001-question-bank`, `002-question-permissions`,
`003-question-set`. `database.dbml` changes with them.

| Commit | Content | QA cases |
| --- | --- | --- |
| 1 `feat(assessment): add question banks and revisioned questions` | `001`, `002`, types and validation, bank and question API, contracts, tests, this plan | QST-001–006, 008, 013, 014, 039 (server limits), 049, 050, 052, 053, 058, 059 |
| 2 `feat(assessment): add exams saved as immutable revisions` | `003`, exam API, grant lookup, contracts, tests | QST-011/012/040 (kept content; rounds prove it later), 015, 016 and 031 (rejected, no revision), 036, 038, 041, 042, 046, 051, 057 |
| 3 `feat(assessment): copy questions between exams` | copy endpoint, contracts, tests | QST-054–056 |

Not covered here: the web-only cases (text parser and upload QST-017–035 and 043–045, 048, 061),
splitting a total (037), images (047, TL-201 phase 2), answer hiding during an attempt (007, TL-29),
passage groups (060, TL-189).

Tests (Testcontainers, `*Test`): owner isolation and permissions, validation per type, revisions stay
unchanged after edits, stale and concurrent writes, default-bank race, idempotent create, copy. Then
`spotlessApply`, targeted tests, `build`, in that order.

## 5. Open questions (proposal first)

1. **Revisions:** references to immutable question revisions, and every save is a new exam revision
   (no separate "New version" endpoint). Proposed: yes.
2. **`TRUE_FALSE_GROUP`** is an eighth type: the SRS lists seven and the mock saves statement sets as
   multiple choice, but it was agreed for the backend on 2026-12-17 (TL-201 D2). Proposed: keep it.
3. **Delete:** no deleting of exams or questions and no exam archive; the mock has none, and rounds
   will depend on them. Banks can only be archived. Proposed: yes.
4. **Search** ignores case but not accents ("thu" does not find "thủ"), as short answers do (Q-16).
   Proposed: yes.
