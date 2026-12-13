# 0010. Consolidate the Liquibase changelog into a baseline before first deployment

- Status: accepted; file locations amended by [0011](0011-central-liquibase-changelog.md)
- Date: 2026-12-13

## Context

By December 2026 the changelog had grown by patching: later changesets altered tables created by
earlier ones (`learning-content/008` dropped and re-added `video_practice_answer` columns,
`identity/006` altered `user_session`), one changeset was a data fix on an empty schema
(`identity/003` retiring duplicate action tokens), includes of different modules were interleaved in
`db.changelog-schema.yaml`, and ids, authors and file numbers disagreed (`identity-005` used twice,
`trellis:` and `tam.nguyenthanh:` authors, file `006` holding ids `007`/`008`).

The schema had never been deployed: only local development databases and Testcontainers had run it.
ADR 0004 already allowed editing original changesets under an owner-approved pre-production reset.
The owner decided (2026-12-13) to use that once more, for the whole changelog, rather than freeze
the patchwork as the history every future environment replays.

## Decision

The changelog is rewritten in place as one baseline per module, in dependency order (paths are relative to
`db/changelog/schema/` since [0011](0011-central-liquibase-changelog.md), which moved every file into `trellis-app`):

| Section | Files |
| --- | --- |
| platform | `platform/aop/001-audit-event`, `002-idempotency-record`; `platform/security/003-security-event`; `platform/events/001-outbox-event`, `002-processed-event` |
| identity | `identity/001-user`, `002-user-session`, `003-user-action-token`, `004-identity-mail-job`, `005-auth-method-setting`, `006-role`, `007-role-grant`, `008-platform-roles`, `009-identity-roles` (role, role_permission and role_grant moved here from platform on 2026-12-13, TL-11) |
| notification | `notification/001-notification`, `002-notification-stats`, `003-notification-roles` |
| learning-content | `learning-content/001-course`, `002-video-transcript`, `003-video-learner`, `004-video-practice-answer`, `005-learning-content-roles` |
| dev only (`db.changelog-dev.yaml`) | `data/dev/001-dev-users`, `data/dev/002-transcript-worker-user` |

Conventions, for the baseline and every later changeset:

- Each table is created once, in its final shape, in the file of the aggregate or capability that
  owns it. No data-fix `UPDATE`/`DELETE` in a baseline.
- One changeset per file; id `<module>-<NNN>-<name>` matching the file name (`platform-security-…`,
  `dev-001-…` for `data/dev`); author `tam.nguyenthanh`; a `--comment` that says why; a
  `--rollback` that works.
- Role and permission seeds stay data, one `NNN-<module>-roles.sql` per module, idempotent with
  `ON CONFLICT DO NOTHING`. Required singleton rows (the sign-in method setting) live with their table.
- Dev-only seed data lives under `data/dev/` and is included only by `db.changelog-dev.yaml`.
- Id sequences are `OWNED BY` their column, so dropping a table drops its sequence.

The resulting schema was checked against the previous changelog on PostgreSQL 17. The only
differences are naming and ownership: `identity_mail_job` constraints and indexes carry the full
table name, the outstanding-action index is `uq_user_action_token_outstanding`, the
`auth_method_setting` singleton check is named, sequences are owned, and `video_practice_answer` lists
`learner_id` and `study_date` with the other columns. Indexes were re-checked against the native queries; none was redundant, so none was added or dropped.

**From the first deployment on, the baseline is frozen.** An applied changeset is never edited,
renamed or moved; a change is a new numbered file in the owning module, included at the end of that
module's section. A second consolidation would need its own ADR and an environment with no data to keep.

## Consequences

- A fresh database replays one readable file per table; reviewers compare a table with its entity in
  one place.
- Every database created before this change (local stacks, any long-lived test database) fails
  Liquibase validation and must be recreated; `docs/how/breaking-changes.md` says how. No deployed
  environment existed, so no data is lost outside developer machines.
- `ActionTokenMigrationTest`, which replayed the removed data-fix changeset, is gone; the invariant
  it still guarded (one outstanding action per user and type) is asserted against the baseline.
- `new-module.sh` generates a module's table and roles changesets in these conventions.
