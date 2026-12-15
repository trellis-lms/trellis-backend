# 0013. Link every principal to a users row, and use foreign keys

- Status: accepted 2026-12-15; implemented phase by phase (L1-L4 of
  [the plan](../tasks/TL-169/plan-linked-principals.md), one commit each). **In code so far: L1** (foreign
  keys inside each module, `FOR NO KEY UPDATE`, `ForeignKeyGuardrailTest`) and **L2** (`users.type`,
  nullable `users.email`, `user_identity`, `ExternalPrincipalResolver` called after JWT validation, a
  decimal id with an identity row rejected as `X-User-Id` and as a grant subject, `SERVICE` users without
  default roles). Still decided but not in code: "who" columns as keys, decimal principal ids in
  `Actor.id()` (L3)
- Date: 2026-12-15
- Amends: [0003](0003-native-identity-and-oidc.md) (external principals get a row),
  [0004](0004-persistence-jpa.md) (the schema carries foreign keys),
  [0006](0006-security-remediation.md) (encoded external ids, "no native row")

## Context

External principals (OIDC users and services) have no row, only a string such as `oidc-user:<64 hex>`
derived from issuer and subject. Every "who" column (`role_grant` subject, course owner, notification
author, learner subject) is therefore a `VARCHAR(200)`, and no constraint can point at a person. ADR 0004
chose a schema without foreign keys; with grants and ownership now carrying the authorization model
(ADR 0012), a wrong or dangling owner is a security defect, not a cosmetic one. Nothing is deployed, so
baseline changesets may still be edited (ADR 0010).

## Decision

1. **One `users` row per principal.** Every user or service that can own data or hold a grant has a
   `users` row. `users.type` is `HUMAN` or `SERVICE`; `users.email` becomes nullable (still unique).
2. **`user_identity`** records how an external principal signs in: `(issuer, kind, external_id)` is unique,
   `user_id` references `users`. An OIDC email lives on the identity only, so a matching email never
   collides with or links to a native account (ADR 0003 still forbids automatic linking). A claim longer
   than its column is rejected, never truncated.
3. **"Who" columns become `BIGINT` foreign keys to `users.id`**: `role_grant.user_id` (replacing
   `subject_type`/`subject_id`), `course.owner_id`, `notification.author_id` and `published_by`,
   `video_learner.user_id`. Relations that always point at one table also get a foreign key (credential,
   sessions, action tokens, role permissions, video transcript tables). Constraints are named
   `fk_<table>_<column>` and use the default `NO ACTION`.
4. **Deliberately without a foreign key**, each with a `--comment`: audit, security-event, outbox, inbox and
   idempotency records; `user_session_history.session_id` and `replaced_by_session_id`; `role_grant.scope_id`
   (any resource type); `granted_by`, `updated_by`, `changed_by` (may hold `system`); the rebuildable
   `notification_stats` projection. A guardrail test requires every `*_id` column to have a key or a
   named exception.
5. **Module boundary.** The database may reference `users.id` from another module; Java may not. No import
   of identity entities or repositories, no JPA `@ManyToOne`, no joins to identity tables outside the
   published `GrantScopeSql`. `users.id` is a published key of the identity module.
6. **First sign-in.** After the JWT is validated as today, a platform SPI `ExternalPrincipalResolver`,
   implemented by identity, returns the user id of a known identity (rejecting `DISABLED`) or, for an unknown
   one, inserts `users` and `user_identity` in one short transaction and audits `identity.user-provisioned`.
   Concurrent first requests are settled by the unique key; the loser rolls back and re-reads. Resolution
   happens during authentication, before any preview lens. No cache: disabling applies to the next request.
7. **Actor ids.** `Actor.id()` is the decimal `users.id` for every user and service. Having a row never
   implies default roles: `learner` + `instructor` stay native-human defaults (ADR 0012). The internal key
   `X-User-Id` accepts the decimal id; an id with a `user_identity` row resolves as OIDC with no defaults.
   The encoded `oidc-user:` form and `OidcPrincipalIdEncoder` are removed.
8. **Locking.** `UserJpaRepository`'s `FOR UPDATE` becomes `FOR NO KEY UPDATE`, so inserting a child row
   (`FOR KEY SHARE`) does not block on a sign-in or password reset.
9. **Decisions D1-D4** (owner-delegated, 2026-12-15): `SERVICE` accounts get no default roles; an external
   principal must sign in once before it can receive a grant; the legacy principal mapping scripts and
   their tests are removed; seven feature tests protect course ownership and identity linking.

## Consequences

- Local databases must be recreated after the baseline edits (changed Liquibase checksums).
- REST and event values for OIDC principals become decimal ids instead of `oidc-user:...`; this is a
  breaking change documented when L3 lands.
- The ADR 0004 sentence "the schema carries no foreign keys" and the ADR 0006 rule that external ids "need
  no native row" are superseded by this decision once L1-L3 are in place. Until then the code still behaves
  as those ADRs describe.
- After the first deployment this method (editing baselines) no longer applies; the change would need
  additive changesets and a reviewed data migration.
