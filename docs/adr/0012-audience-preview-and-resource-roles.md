# 0012. Audience preview and per-resource roles

- Status: accepted (implementation requested 2026-12-14; working tree awaiting owner review)
- Date: 2026-12-14
- Amends: [0002](0002-authorization-model.md)

## Context

One account must be able to teach a course while studying another. Global course management
cannot be the prerequisite for creating personal content. An instructor also needs to check
learner-facing content without adding a real enrolment or affecting learner results.

## Decision

Every active native account receives the configured baseline roles through
`trellis.identity.default-roles` (`learner,instructor` until 2026-12-23, `learner` since: see the note
below). Pending verification accounts remain unauthenticated. External
identity-provider roles keep their existing provenance and are not silently supplemented.

`instructor` supplies global `course:create`, never global management. Creation assigns the system
role `course-owner` (`course:read`, `course:manage`, `course:preview`) at `course:<id>` to the
creator. `ResourceGrantWriter` is an internal platform SPI implemented by identity, requiring an
existing transaction; course insertion, the grant and the existing course audit commit or roll
back together. Business modules do not import identity application or persistence code. Existing
owners receive the same grant through an idempotent migration. Global administrators retain
creation and preview permissions.

Capabilities are effective permissions at an explicit registered resource scope. Relationship is
separate: an active exact-scope owner grant yields `OWNER`; baseline and global roles do not.
Learning relationships will come from enrolment. Scope reads do not reveal whether a private
resource exists. Resource operations still enforce their own 404/403 boundary.

Preview will be a short-lived server-side session tied to the real user and login session.
It is a downscoping lens, never impersonation: each request rechecks the permission to preview
and intersects actual permissions with the selected audience at that resource. Learner preview
supports published content by default and an explicit draft version. Administrator instructor
preview is read-only. Sessions use a two-hour sliding TTL; ending/deleting a session removes its
sandbox. Attempts and progress use isolated persistence and the normal grader; no real enrolment,
grade, notification or outbox side effect may be produced. Teaching a course will preclude real
enrolment in that same course once enrolment exists.

Learning and Teaching remain navigation areas, not account modes or credentials. `/home` is the
post-login overview and signed-in logo destination. Organization tools appear only in an actual
organization context. New content remains private by default; class invitations and self-join
policy belong to later enrolment work.

## Consequences and implementation boundary

The configuration rename and changed creation permission are breaking changes documented in
[the operator notes](../how/breaking-changes.md). Revoking teaching for an individual account
requires a future restriction mechanism rather than removing a stored baseline grant.

P0/P1 and the mock W1/O1 are the current authorized work under TL-169. Preview sessions, lenses,
sandbox, enrolment and overview runtime remain later phases; this decision does not claim those
features are implemented. Existing authorized regression suites are maintained; new feature test
suites remain subject to T5. The owner requested no commits until review, overriding the plan's
per-phase commit gate. No Jira changes or ticket moves are part of this work.

## Persistence access patterns

| Operation | Predicate and cardinality | Consistency |
| --- | --- | --- |
| Create course and owner grant | One creator, one new course, one grant | Same transaction; failure rolls back all writes |
| Resolve scoped capabilities | One subject; global or exact scope; active grants only | Read-only transaction; existing subject-leading grant uniqueness index |
| Resolve relationship | One subject and exact resource; active system-role grants | No global or baseline role implies ownership |
| Upgrade existing owners | One course-owner grant per existing course | Migration transaction; unique conflict ignored; no applied changeset edited |

Expected request frequency is user-driven and unmeasured; no new index, cache or table is needed.

## Note, 2026-12-23: teaching is granted, not a default

With classes (ADR 0020) a student who signs up must not land on the teacher's tools, so the default
of `trellis.identity.default-roles` is `learner` only and an administrator grants `instructor` as a
stored global grant. Default roles are applied at sign-in and never stored, so the switch would take
teaching away from every existing account: changeset `classroom/003-existing-teachers.sql` first gives a
stored `instructor` grant to every owner of a question bank, an exam or a course, and the dev seed
`dev-003-dev-teacher` gives it to the sample teacher. A deployment that wants the old behaviour sets
`TRELLIS_IDENTITY_DEFAULT_ROLES=learner,instructor`.
