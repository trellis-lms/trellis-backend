# 0015. Add trellis-assessment as a separate business module

- Status: accepted
- Date: 2026-12-16

## Context

Trellis needs question sets (questions grouped for a quiz or exercise), their questions and versions,
learner attempts, and grading with answer keys. [Decision T26](../guide/new-module.md) makes "add a
feature to the existing module" the default and asks five questions before a new module is allowed.
This ADR answers them for `trellis-assessment`; story TL-27 (question sets) is the first to use it.

`trellis-learning-content` owns `course`, `lesson`, `authoring` and `publishing`: content that a
teacher writes and publishes. It also holds the video feature, including `video_practice_answer`
(learning-content migration `004`), an append-only record of answered video exercises.

## Decision

Create the business module `:trellis-assessment` (package `io.trellis.assessment`, no nested
package), depending on `:trellis-common` and `:trellis-platform` only. This story adds only the
skeleton: no table, endpoint, permission or use case.

### The five questions of T26

1. **What does it own that learning-content should not?** Question sets, questions, question-set versions,
   attempts, grading and answer keys. Their lifecycle (draft, publish a version, take, grade) does
   not depend on a course. The owners are teachers and students, and one question set is reused across
   courses, classes and self-study. Answer keys and attempt data are also more sensitive than
   course content: a learner must never read a key before grading, so the module needs its own
   authorization rules, retention and audit.
2. **Public `api/` and who uses it.** `api/` exposes the wire vocabulary, error codes, scope type
   (`question-set`) and, later, a published question-set version reference. Learning-content will use it
   to reference a question-set version by `(questionSetId, version)` only; the app assembles the rest.
3. **What goes wrong with a plain package in learning-content?** Course and question-set lifecycles
   would be coupled: a course release would version, test and deploy with grading rules, and
   `CourseGrantResourceLookup`-style authorization (grants scoped to a course) could not express
   "a teacher owns this question set but it is used in five courses". The module would also grow a
   second aggregate family (attempts and keys) with different invariants, which T26 says is the
   point at which a package stops being enough. Package-level separation is not enforced by
   ArchUnit; module separation is (only `api/` is reachable from another module).
4. **Cycle or cross-module use cases?** No cycle. The dependency direction is fixed:
   `trellis-learning-content` may depend on `trellis-assessment`'s `api/`; the reverse is never
   allowed. Assessment knows nothing about courses and lessons. A use case that needs both (a
   lesson that embeds a question set) calls assessment through its `api/` and stores a reference.
5. **Is the cost worth it?** Yes. The cost is one more `build.gradle.kts`, one auto-configuration
   and one changelog section, all of which exist once per module; the benefit is an enforced
   boundary for the largest new feature family on the roadmap, before its first class is written
   (moving a package into a module later means renaming packages and changeset paths, which
   Liquibase treats as new changesets, see the warning in the new-module guide).

### Decisions that follow

- **`video_practice_answer` stays in learning-content.** It is the append-only log of one feature
  (video exercises: fill-blank, dictation, shadowing), keyed by `learner_id` and the YouTube video,
  consumed by video progress and review scheduling. It has no question set, no key and no grading
  lifecycle. Moving it would only rename a table that already ships (its changeset path is
  immutable once deployed) and gain nothing. If video practice later becomes a question-set kind, it
  writes attempts through the assessment `api/` and the old table is kept as history.
- **A lesson references a question-set version without a cycle** by two plain values: the question-set id
  and a pinned version number. There is no foreign key (ADR 0004); learning-content validates the
  reference through the assessment `api/` when it is written and treats the pinned version as
  immutable. Assessment never reads a lesson.
- **The grant scope type `question-set` is registered now**, so later stories can grant roles on
  it. Registration is a `GrantResourceLookup` bean assembled in `trellis-app` (assessment does not
  depend on identity, as notification does not). No aggregate exists yet, so the lookup reports "not
  found" for every id and a grant is refused until the owning story replaces it with a real
  existence check. The grant contract says to register a lookup only for scopes in use; this is a
  deliberate, owner-requested exception that adds no access rule. A scope type nobody registered is
  still rejected as invalid.
- **No `class` scope here.** Classes belong to their own module (TL-188), which registers that scope
  with a lookup that can find a class.
- The module declares an empty `@PermissionCatalog` and message catalogue so the first use case
  only adds constants. A permission is added with the `permission` row and the role grant in one
  changeset. `learner` gets no question-set permission: authoring belongs to `instructor`, and a
  student's own practice sets get a separate, owner-scoped permission. No `ErrorCode` enum exists
  until there is a code to put in it.

## Consequences

- TL-27 and later question-set stories add features inside `trellis-assessment` (the multi-feature
  layout of T26 when a second feature arrives); they do not create further modules.
- Learning-content gains a one-way dependency on assessment `api/` only when the first lesson
  reference is written; nothing changes there now.
- The registered scope type is inert until question sets exist.
- Every migration for the module goes in `trellis-app` under `schema/assessment/` (ADR 0011),
  appended to the assessment section of the shared changelog.

## Vocabulary

A `Question` is a reusable unit of learner content with a separate answer key. A `QuestionSet`
groups questions into ordered sections.

## Amendment: exam rounds (2026-12-24)

A round is an exam given to classes or students. It lives in this module (feature `round`), because a
round pins an exam revision and attempts will pin the round. It needs three things from outside, so the
"common and platform only" rule of the decision now reads:

- `trellis-classroom`'s `api/`: `ClassRoster` to know who is in a round, and `ClassArchiveBlockers`,
  which assessment implements so a class with a scheduled or open round cannot be archived.
- `trellis-notification`'s `api/`: the inbox event, appended to the outbox when a round opens and when
  the teacher sends a reminder.
- `trellis-identity`'s `api/`: `UserDisplayNames`, so the teacher reads names instead of ids.

All are one-way: neither classroom, notification nor identity depends on assessment.
