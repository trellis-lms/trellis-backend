# Classes: plan

Jira: [TL-188](https://tama-nguyen.atlassian.net/browse/TL-188). Roadmap
(`docs/tasks/TL-207/backend-integration-roadmap.md`, order 2). Status: plan, 2026-12-23; re-checked the
same day against `main` (backend `fcbce90`, web `4e3af83`) and the mock. Next after TL-207.

## 1. Result

A teacher creates a class, shares single-use codes, sees the roster and removes students; a student
joins with a code and sees "Lớp của tôi". Everything runs on the real API in the web screens the mock
already has. Assigning exams and videos to a class, the per-student figures and the home pages are
later tickets; this one gives them the roster they read.

## 2. Where the sources disagree, and what this plan follows

| Topic | Jira TL-188 | Mock + roadmap + decisions | This plan |
| --- | --- | --- | --- |
| Code | One class code, rotatable, optionally expiring | Invites: 6-character single-use codes, 7 days, revocable | **Mock** (approved UI, QA CLS-023..040). Owner decided 2026-12-23 |
| Leaving | A learner may leave at any time | No leave action; the teacher removes | **Mock**; leave is owner question 2 |
| Close | "Close a class" | Archive, blocked by open work, restorable | **Mock and decision C01/C02** |
| Personal data | Untouched by join, leave, removal | Same | Kept: this module stores no personal learning data |

## 3. Module

New Gradle module `trellis-classroom` (owner decision on roadmap question 1), package
`io.trellis.classroom`, one feature `teachingclass`. ADR **0020** (0019 comes with TL-207) answers the
T26 questions: its own lifecycle (roster, invites, archive), a public `ClassRoster` api used by assessment
and learning-content later, and no cycle: classroom depends only on identity `api` (names) and
notification `api` (the inbox event payload).

Generate with `build-logic/scripts/dev/new-module.sh`, then replace the JDBC sample with JPA entities
as in `trellis-assessment`, and grant `instructor`/`learner` instead of only `platform-admin`.

## 4. Tables (`classroom/001-teaching-class.sql`)

Long keys from column-owned sequences, no foreign keys (ADR 0004), `TIMESTAMPTZ`.

| Table | Main columns and constraints |
| --- | --- |
| `teaching_class` | `owner_id`, `name` (1–120), `description` (≤1000), `archived_at`, `version`, `created_at`, `updated_at`. Index `(owner_id, archived_at, id)` for the keyset list |
| `teaching_class_member` | `class_id`, `student_id`, `joined_at`, `removed_at`, `joined_by_invite_id`. Partial unique `(class_id, student_id) WHERE removed_at IS NULL`; index `(student_id, removed_at)` for "my classes" |
| `teaching_class_invite` | `class_id`, `code` unique (normalized, 6 chars), `state` (`PENDING`, `ACCEPTED`, `REVOKED`; expiry is computed from `expires_at`), `expires_at`, `created_by`, `accepted_by`, `accepted_at`, `version` |

`classroom/002-classroom-permissions.sql`: `permission` rows and `role_permission` grants:
`class:read`, `class:manage` → `instructor`; `class:join` → `learner`. `database.dbml` in the same commit.

## 5. Rules

- **Owner only.** Every teacher read and command checks `owner_id`; anything else is 404
  (Q-01: 404 hides existence, as TL-27 does). Grant scope `class` is registered with a real lookup
  (`ClassGrantResourceLookup`, copy of `QuestionSetGrantResourceLookup`).
- **Revision.** Edit, archive and restore take `If-Match`. Joining and invites do **not** bump the
  class version, so a student joining never breaks a teacher's open edit (recommended in the research;
  the mock's bump is a preview shortcut).
- **Codes.** Alphabet `23456789ABCDEFGHJKMNPQRSTUVWXYZ`, 6 characters from `SecureRandom`, shown
  `K7Q-4MP`; input ignores case, spaces and dashes. Retry on a unique clash. 7 days; only `PENDING`
  can be revoked. Named constants for length, alphabet and lifetime.
- **Join** (`POST /api/class-invites/accept`), one transaction:
  1. lock the class and the invite row (lock order below);
  2. unknown code, archived class, or own class → 404 `CLASS_INVITE_NOT_FOUND`; used by someone
     else, expired or revoked → the **same** 404 (Jira AC: never reveal whether the class exists;
     the mock's 403 split is dropped). Owner question 3;
  3. already an active member → consume the code and return the class (idempotent, research doubt
     "second code"); re-sending your own accepted code → return the class;
  4. otherwise insert the member, mark the invite accepted, and append the inbox event (below).
  NFR-S02: 20 concurrent accepts of one code give exactly one member (row lock). Two **different** codes
  used at once by the same student lock different rows, so the insert is `ON CONFLICT DO NOTHING` on the
  partial unique index, and no row inserted is treated as case 3, not as a 500.
- **Lock order:** class row, then invite row. Creating a code and archiving both lock the class row, so
  a code created during an archive is either revoked by it or refused; otherwise it would come back to
  life on restore. Accept reads the invite's class id first, locks the class row `FOR SHARE`, then the
  invite, and checks both again after locking.
- **Rate limit.** `classroom-invite-accept: 10/PT1M,30/PT1H` and `classroom-write: 60/PT1M` (as
  `assessment-write`), per actor, in `config/rate-limit.yml`. A teacher creates one code per student, so
  a class of 40 needs 40 codes in a sitting: no hourly cap on creating codes.
- **Remove.** Sets `removed_at`; the student loses class paths, nothing else is deleted; rejoin needs a
  new code and creates a new member row.
- **Archive / restore.** Archive revokes pending codes. An archived class is read-only: no edit, code or
  removal until it is restored. Blockers come from an interface `ClassArchiveBlockers` in classroom
  `api/` that TL-189 and TL-197 implement; until then the list is empty. When it is not, archive answers
  409 with what blocks it. Restore leaves codes revoked.
- **Notification.** Accept appends `notification.inbox-delivery.requested` v1 to the outbox in the same
  transaction: kind `STUDENT_JOINED`, recipient the class owner, subject the student's name, context the
  class name, target `CLASS`, `dedupeKey` the invite id. The event, its consumer and the live bell are on
  `main` (TL-209), so this module adds **no** event schema and **no** consumer.
- **Public api** `ClassRoster`: active members of several classes, a student's active classes,
  member-since, owner and archived state of several classes. Every method takes a collection and runs one
  query, because the round, video and home reads ask for many classes at once. Archived classes are
  marked, not hidden: results stay readable after archiving.

## 6. API

| Method and path | Caller | Permission |
| --- | --- | --- |
| `GET /api/classes?archived&q&first&after` | teacher | `class:read` |
| `POST /api/classes` (`Idempotency-Key`) | teacher | `class:manage` |
| `GET /api/classes/{id}`, `PUT` with `If-Match` | teacher | read / manage |
| `POST /api/classes/{id}/archive`, `/restore` with `If-Match` | teacher | `class:manage` |
| `GET /api/classes/{id}/members?includeRemoved&first&after` | teacher | `class:read` |
| `DELETE /api/classes/{id}/members/{studentId}` | teacher | `class:manage` |
| `GET/POST /api/classes/{id}/invites` (`POST` with `Idempotency-Key`), `DELETE /api/classes/{id}/invites/{inviteId}` | teacher | read / manage |
| `POST /api/class-invites/accept` | student | `class:join` |
| `GET /api/me/classes`, `GET /api/me/classes/{id}` | student | `class:join`, active member only, else 404 |

Names come from `UserDisplayNames` (identity `api`, on `main` once TL-207 merges), one batched call per
page. The list's totals (students deduplicated, open invites) come from one aggregate query. Pending
papers, averages and next due are TL-190 and stay out of the responses.

## 7. Web

- `MOCK_DOMAIN.CLASSES = "classes"` in `src/mocks/domains.ts`, with an `isClassesMocked` like
  `isAssessmentMocked`: a mocked sign-in keeps classes mocked. Mocked: the preview store as today. Real:
  entity api, queries, mappers through the BFF, types from the generated OpenAPI.
- Screens: `/studio/cohorts`, `/studio/cohorts/[cohortId]`, `/learn/classes`, `/learn/classes/[classId]`.
  Columns and blocks owned by later tickets (figures, rounds, videos, to-do, averages) are hidden when
  real, not faked; the assign buttons stay on their current gate.
- Five states, vi/en/zh, keyboard, 375 px; 409/412 keeps the form; no raw ids (join codes are user
  data and may show).

## 8. Commits

Backend branch `feat/TL-188-classes`:

| # | Content | Done when |
| --- | --- | --- |
| 1 | Module, ADR 0020, tables, permissions, `class` scope, create/edit/list/detail/archive/restore; sign-up gives `learner` only | Another teacher gets 404; a stale edit is 412; archive revokes codes; a new account cannot create a class until an admin makes it a teacher |
| 2 | Invites, accept, remove, members list, rate limits, my classes | 20 parallel accepts of one code make one member; a wrong, used, expired or revoked code is the same 404; two codes used at once by one student make one member; a code cannot survive an archive |
| 3 | `STUDENT_JOINED` notice, `ClassRoster` api, `ClassArchiveBlockers` | Joining puts one notice in the teacher's inbox, even when the event is delivered twice; a blocker refuses the archive and leaves the codes alone |

Web branch `feat/TL-188-classes-web`, after the backend merges, re-pinned to it.

Tests (owner approved thorough testing): one per "Done when" above, plus a migration check.
Gate: `spotlessApply`, targeted tests, `./gradlew build`; web gate and budget check.

QA: `qa-test-cases/02-classes-members.xlsx` (CLS-001..068). In scope: 001–007, 009–013, 017–018,
021–040, 045–046. Out (later tickets): 008, 014–016, 019–020, 041–044, 047–068. Add cases for:
the same 404 for all bad codes, join not breaking a teacher's open edit, and roster paging.

## 9. Questions for the owner

Questions 2–5: **owner accepted the proposals on 2026-12-23.** Questions 6 and 7: **decided
2026-12-23** (roadmap §6, rows 8 and 1).

1. ~~Codes~~: **decided 2026-12-23: the mock's single-use invites.** Jira TL-188's "rotatable class code" is superseded.
2. May a student leave a class themself? Proposed: not in this ticket (the mock has no leave button).
3. One 404 for every bad code (proposed, Jira AC) instead of the mock's "đã dùng / hết hạn" messages?
4. May students see classmates' names on the class page? The mock shows them. Proposed: yes, names
   only.
5. Class size cap? Proposed: none now; 200 if a number is wanted.
6. ~~What happens to a running attempt when a student is removed (C35)?~~ Saves stop and the saved answers
   stay, ungraded; back before the deadline, the student continues. Built in TL-29, not here.
7. ~~Every new account gets `learner` and `instructor`, so a student who signs up lands on the teacher
   home.~~ Sign-up gives `learner` only and an admin grants `instructor`. Commit 1 changes the default of
   `trellis.identity.default-roles` (`config/identity.yml`, `IdentityProperties`) and adds an entry to
   `docs/how/breaking-changes.md`. Default roles are applied at sign-in and never stored (ADR 0012), so the
   switch takes teaching away from every existing account. The same commit therefore grants `instructor`
   first: a changeset for each account that owns a question bank or an exam, the dev seed for the sample
   teacher, and a note in ADR 0012.
