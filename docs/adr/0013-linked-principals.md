# 0013. Link every principal to a users row

- Status: accepted 2026-12-15, amended 2026-12-15 (owner: no foreign key constraints); **implemented**
  (phases L2-L4 of [the plan](../tasks/TL-169/plan-linked-principals.md)): `users.type` `USER`/`SERVICE`,
  nullable `users.email`, `user_identity`, `ExternalPrincipalResolver` called after JWT validation,
  decimal ids in `Actor.id()`, and ids of `users` rows in grants, course owners, notification authors and
  the video learner
- Date: 2026-12-15
- Amends: [0003](0003-native-identity-and-oidc.md) (external principals get a row),
  [0006](0006-security-remediation.md) (encoded external ids, "no native row").
  [0004](0004-persistence-jpa.md) is **not** amended: the schema still has no foreign key constraints.

## Context

External principals (OIDC users and services) have no row, only a string such as `oidc-user:<64 hex>`
derived from issuer and subject. Every "who" column (`role_grant` subject, course owner, notification
author, learner subject) is therefore a `VARCHAR(200)`, and no id can name a person. With grants and
ownership now carrying the authorization model (ADR 0012), a wrong or dangling owner is a security defect,
not a cosmetic one. Nothing is deployed, so baseline changesets may still be edited (ADR 0010).

## Decision

1. **One `users` row per principal.** Every user or service that can own data or hold a grant has a
   `users` row. `users.type` is `USER` (a person) or `SERVICE` (an automated program), the same two values as
   `user_identity.kind`; `users.email` becomes nullable (still unique).
2. **`user_identity`** records how an external principal signs in: `(issuer, kind, external_id)` is unique,
   `user_id` is the id of the `users` row. An OIDC email lives on the identity only, so a matching email
   never collides with or links to a native account (ADR 0003 still forbids automatic linking). A claim
   longer than its column is rejected, never truncated.
3. **"Who" columns become a typed `BIGINT` id of a `users` row**: `role_grant.user_id` (replacing
   `subject_type`/`subject_id`), `course.owner_id`, `notification.author_id` and `published_by`,
   `video_learner.user_id`. **There are no foreign key constraints.** The id column is the link; the
   relations are listed in the plan's catalogue and declared in DBML only, to draw the diagram.
4. **Module boundary.** The id of a `users` row may be stored by another module; Java may not reach into
   identity: no import of identity entities or repositories, no JPA `@ManyToOne`, no joins to identity
   tables outside the published `GrantScopeSql`. `users.id` is a published key of the identity module.
5. **First sign-in.** After the JWT is validated as today, a platform SPI `ExternalPrincipalResolver`,
   implemented by identity, returns the user id of a known identity (rejecting `DISABLED`) or, for an unknown
   one, inserts `users` and `user_identity` in one short transaction and audits `identity.user-provisioned`.
   Concurrent first requests are settled by the unique key `uq_user_identity_external`; the loser's whole
   transaction rolls back, which also removes its `users` row (no orphan can remain, with or without
   foreign keys), and it re-reads afterwards. Resolution happens during authentication, before any preview
   lens. No cache: disabling applies to the next request.
6. **Actor ids.** `Actor.id()` is the decimal `users.id` for every user and service. Having a row
   never implies default roles: `learner` + `instructor` stay native-human defaults (ADR 0012). The internal
   key `X-User-Id` accepts the decimal id; an id with a `user_identity` row resolves as OIDC with no
   defaults. The encoded `oidc-user:` form and `OidcPrincipalIdEncoder` are removed.
7. **Locking.** `UserJpaRepository.lockById` stays `FOR UPDATE`.
8. **Decisions D1-D4** (owner-delegated, 2026-12-15): `SERVICE` accounts get no default roles; an external
   principal must sign in once before it can receive a grant; the legacy principal mapping scripts and
   their tests are removed; seven feature tests protect course ownership and identity linking; D6: the
   `users.type` value for a person is `USER`, matching `ActorType` and the API.

## Trade-off

The database does not stop an id that points at a missing row, so a bug or a hand-written statement can
store a dangling owner or grant subject. The application layer is the guard: a grant to a missing user is
rejected by the API, and accounts are disabled, never deleted. Relations are documented in DBML, not
enforced. Foreign keys would not change any read query; the owner chose the simpler schema. A foreign key
could be added later as an ordinary changeset if this decision is revisited.

## Consequences

- Local databases must be recreated after the baseline edits (changed Liquibase checksums).
- REST and event values for OIDC principals become decimal ids instead of `oidc-user:...`; this is a
  breaking change documented in `docs/how/breaking-changes.md`.
- The ADR 0006 rule that external ids "need no native row" and its encoded `oidc-user:` ids are superseded
  by this decision.
- Services own what they create: a course or notification created by a `SERVICE` user counts as owned by
  it, consistent with the `course-owner` grant it receives. Only the system and anonymous actors own nothing.
- After the first deployment this method (editing baselines) no longer applies; the change would need
  additive changesets and a reviewed data migration.
