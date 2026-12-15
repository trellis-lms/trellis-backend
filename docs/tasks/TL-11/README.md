# TL-11 — [BE] Establish backend platform foundation

Jira: [TL-11](https://tama-nguyen.atlassian.net/browse/TL-11)
Observed 2026-11-28: Jira **Done**; repository work below includes later foundation refinements.
Hardening branch `fix/TL-11-architecture-migration-safety` merged with PR 5 (`3755dde`).

## Impact index

| Document | Purpose and status | Affected areas | Relevant commits |
| --- | --- | --- | --- |
| [Architecture and migration hardening](architecture-migration-hardening.md) | **Done.** Owner decisions implemented and verified; they supersede parts of the findings (operational profiles, startup guard, migration runner, module ports, changeset author). Remaining findings are not re-verified | module ports, profiles, setup job, Liquibase history, keyset lists, module generator, Qodana workflow | Baseline `8781af1`; `6388a29`, `a759846`, `4e9e8a8`, `4bb13c0`, `6961f19`, `e2d5915` |
| [GitHub build verification](github-ci-verification.md), [ADR](../../adr/0007-github-build-verification.md) and [setup](../../architecture/delivery.md) | **Done.** Build-only GitHub Actions across backend/web/AI; manual `run_tests` switch | workflows, Docker builds, contract drift, reports, registry publication deferred | Branch `ci/TL-11-github-actions` |
| [Long entity identifiers](plan-long-entity-identifiers.md) | **Done.** Implemented; generated Long IDs for domain-owned JPA rows | identity users/sessions/actions/mail, course, notification, grants, cursors, contracts, generator | `8bb66d1`, `3bd9122`, `cc2c8db` |
| [Platform row identifiers](plan-long-platform-row-identifiers.md) | **Historical.** Superseded 2026-12-13 by the no-UUID decision, implemented in the entity-per-table plan | platform security role/grant JDBC rows, security-event audit IDs, Liquibase | Plan recorded with the long-ID architecture work |
| [Entity per table and no UUIDs](plan-entity-per-table.md) | **Done.** Implemented; envelope event ids stay UUIDv7 by owner decision 2026-12-13 (dedupe key must not repeat after a reset; published in `contracts-v0.1.0-rc.1`); every table has an entity (one named exception, `notification_stats_counter`), no `JdbcClient`, roles moved to identity, Long identifiers for platform records | platform, platform (events package), identity (roles, grants, role-grant API, `GrantScopeSql`), notification, learning-content, ADR 0004, guardrail test, contracts (OpenAPI `eventId`) | `7e2e938`, `49ea315`, `165c895`, `24a3e70`, `1aa2980`, `741580d`, `d22dc24` |
| [JPA and query style](plan-query-style.md) | **Done.** Implemented foundation and query conventions | Spring Data JPA adapters, native SQL exceptions, persistence rules, module generator | `25ae77f`, `84038c2`, `4228866`; plan consolidated in `0ab180b` |

Read the matching row before inspecting source. Verify current code and contracts because Jira's
baseline task predates some of these refinements.

**2026-12-13 — changelog consolidated (ADR 0010):** changeset files named in these documents (`platform/security/001-access-grant.sql`, `002-platform-roles.sql`, `003-security-event.sql`, `platform/events/001-outbox-and-inbox.sql`, `identity/002-dev-users.sql`, `identity/004-identity-mail-job.sql`) were consolidated into one pre-deployment baseline per module; see `docs/adr/0010-pre-deployment-changelog-baseline.md` for the new file list. The "keep all existing changesets unchanged" decision of MIG-01 applies from the first deployment on.
