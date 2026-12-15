# TL-127 — User directory and session lifecycle (runtime)

Status: Planned 2026-12-15, Sprint 01. Backend implemented 2026-12-15 on `feat/TL-127-user-directory` (deviations in section 8); web (section 5) not started. Jira: TL-127.
Moved out:
- invite and provision → the new ADM-003b story (Sprint 02);
- user management from TL-112 decision 4 lands here.

Admin portal gating stays with TL-125. This ticket authorizes its own API with capability
permissions. The Jira acceptance criteria require regression tests, so tests are in scope.

## 1. What exists (survey 2026-12-15)

- `users` has `status` values `PENDING_VERIFICATION|ACTIVE|DISABLED`. `DISABLED` is never written today. Native login, refresh, bearer, OIDC and preview already reject non-`ACTIVE` users.
- `user_session` is live and purged. `user_session_history` is permanent (`client_ip`, `user_agent`, `end_reason`).
- `SessionEndReason` is `LOGOUT|REPLACED|PASSWORD_RESET|REPLAY|EXPIRED`; both tables have CHECK constraints on it.
- Existing ways to end sessions: `endSessionsForPasswordReset(userId)`, logout and replace. There is no admin revoke.
- Permissions: identity has only `settings:read|write`; the platform has `platform.*`.
- No user query port and no user-admin audit actions.
- Template to copy: `RoleGrantController`, plus the keyset store in `JpaAuditEventStore` (`FilteredSelect`, `KeysetQuery`, `CursorCodec`).
- Web: the UI exists only as a client-side mock in admin-preview (`features/admin/users/*`, `entities/identityAdmin/*`), with no MSW handlers, offset paging and different vocabulary. The real `/admin` area is gated by `notification:manage`.

## 2. Decisions

1. **Suspend means `DISABLED`.** No new status value.
   - Restore goes back to `ACTIVE` when `email_verified_at` is set, otherwise to `PENDING_VERIFICATION`.
   - Accounts are never deleted.
2. **Permissions** go in `IdentityPermissions` (`@PermissionCatalog`): `user:read` and `user:manage`. A seed changeset gives both to `platform-admin`. No role names appear in code.
3. **Reason and history.** `audit_event` has no payload column, so the required action reason goes into a new permanent table `user_admin_action`:
   - columns: `id`, `user_id`, `action`, `session_id` (nullable), `reason`, `actor_type`, `actor_id`, `occurred_at`;
   - its own sequence, no foreign keys (ADR 0004), an index on `(user_id, id)`.
   - Every action also writes the normal `@Audited` row.
4. **Session end reasons.** Add `ADMIN_REVOKED` and `ACCOUNT_DISABLED` to the enum and to both CHECK constraints, in a new changeset.
5. **Last-privileged protection.**
   - A suspend is refused (409 `LAST_ADMIN_ACCOUNT`) when the target is the last `ACTIVE` user holding a global grant that includes `user:manage`.
   - A suspend of oneself is also refused (409 `SELF_SUSPEND`).
   - Concurrent suspends are serialized by locking the role row(s) that carry `user:manage` (`SELECT ... FOR UPDATE`) inside the transaction, so two admins cannot disable each other at once. Transitions on one user also lock that user (`lockUserById`).
6. **Effects of suspend**, in the same transaction:
   - end every live session with `ACCOUNT_DISABLED`;
   - end the user's active previews;
   - record a security-activity row.
   OIDC callers are already rejected through `requireActive`.
7. **Error codes and messages** go in `IdentityErrorCode` and `IdentityMessages`. A missing user, or one the caller cannot see, answers 404.

## 3. API (identity `web/rest`, `/api/admin/users`)

| Method and path | Permission | Notes |
| --- | --- | --- |
| `GET /api/admin/users?q=&status=&type=&first=&after=` | `user:read` | Keyset by `id` DESC. `q` is a case-insensitive prefix on email or display name. |
| `GET /api/admin/users/{id}` | `user:read` | Detail plus security summary: status, verified, created, last sign-in (latest `user_session_history.created_at`), active session count, global role names. |
| `GET /api/admin/users/{id}/sessions?first=&after=` | `user:read` | From `user_session_history`, with `active` derived from `user_session`. Shows `user_agent` and `client_ip`, never token hashes. |
| `POST /api/admin/users/{id}/suspend` `{reason}` | `user:manage` | `Idempotency-Key`. Last-admin and self rules apply. |
| `POST /api/admin/users/{id}/restore` `{reason}` | `user:manage` | `Idempotency-Key`. |
| `POST /api/admin/users/{id}/sessions/{sessionId}/revoke` `{reason}` | `user:manage` | 404 if the session is not that user's. Idempotent when already ended. |
| `POST /api/admin/users/{id}/sessions/revoke` `{reason}` | `user:manage` | Ends all live sessions. |

- `reason` is required, at most 500 characters.
- The write endpoints carry `@RateLimited`, with a policy in `config/rate-limit.yml`.
- Audit actions are `identity.user.suspended`, `identity.user.restored`, `identity.session.revoked` and `identity.sessions.revoked`.
- Use cases follow the one-class-per-use-case rule, in `application/usecase/useradmin/`. Mappers go in `application/mapper/UserAdminMapper` and `web/rest/mapper/UserAdminResponseMapper`.

## 4. Schema (trellis-app changesets, ADR 0010/0011) and docs

- `identity/012-user-admin-action.sql` (table, sequence, index).
- `identity/013-session-end-reasons.sql` (CHECK constraints extended on both tables).
- `identity/014-user-admin-roles.sql` seeds `user:read` and `user:manage` to `platform-admin`.
- `identity/015-user-directory-indexes.sql` (deviation 1): prefix-search indexes on `users`.
- Update `docs/architecture/database.dbml` in the same commit (owner rule), and the relation catalogue row for `user_admin_action.user_id`.

## 5. Web (trellis-web, after TL-114 is merged)

- `entities/identityAdmin/` gets `identityAdmin.api.ts` and `identityAdmin.queries.ts` (a key factory) over the generated client, and types re-exported from the generated contracts. The vocabulary follows the backend (`DISABLED`, not "suspended", in code; the copy can still say "Suspended").
- Real routes `/admin/users` and `/admin/users/[userId]` reuse `AdminUsersPage` and `AdminUserDetailPage`, rewired to the queries, with cursor "load more", five screen states, reason dialogs and the last-admin and self errors mapped through `codeMessages`.
- Gating:
  - the pages use `RequirePermission` with `user:read`;
  - the actions use `user:manage`;
  - the `/admin` layout gate is widened to "any admin capability" (`notification:manage` or `user:read` or `platform.audit:read`), as a minimal step. Retiring `notification:manage` as the portal gate stays with TL-125.
- Remove the admin-preview users and user-detail routes, and their now-unused preview state. Keep what roles and grants still use.
- MSW handlers in a mock domain for these endpoints, following the mock-ui skill: real contract types, 404 for an unknown user, the last-admin error.
- i18n in vi, en and zh.

## 6. Tests (backend, `*Test` in trellis-app)

- List, search and keyset paging.
- Detail never contains token hashes.
- Sessions of another user's id gives 404.
- Suspend:
  - live sessions end;
  - the old bearer is rejected (401);
  - login is rejected;
  - an OIDC principal is rejected.
- Restore goes back to the right status.
- Last admin suspended gives 409.
- Two concurrent suspends of the last two admins: exactly one succeeds.
- Self-suspend gives 409.
- Revoke one session, and revoke all.
- A missing reason gives 400.
- Without `user:manage` the answer is 403; without `user:read` the list is 403.
- `user_admin_action` and audit rows are written.

## 7. Commits

1. `docs(tasks): plan TL-127 user directory`
2. `feat(identity): add the user administration schema and permissions`
3. `feat(identity): list and inspect users and their sessions`
4. `feat(identity): suspend, restore and revoke sessions as an administrator`
5. `build(contracts): export the user administration API`, then the SDK and web snapshot in their repos.
6. Web: `feat(admin): connect the user directory to the backend`.

## 8. Implementation notes and deviations (backend, 2026-12-15)

Deviations from sections 2 to 7, each with its reason.

1. **Extra changeset `identity/015-user-directory-indexes.sql`.** The search is a case-insensitive
   prefix on `lower(email)` or `lower(display_name)`; `uq_users_email` is case-sensitive and cannot
   serve it, so each expression got a `text_pattern_ops` index (database-design skill: indexes come
   from the access-pattern matrix). Numbers 012 to 015 follow the plan's "next free numbers".
2. **Two more 409 codes, `USER_ALREADY_DISABLED` and `USER_NOT_DISABLED`.** Suspending a suspended
   account, or restoring one that is not suspended, is refused instead of silently succeeding, so
   the history and audit rows only exist for real transitions and a stale screen is told so.
3. **Idempotency keys are scoped to the target.** `@Idempotent` scopes a key by operation only, so
   the key expression is `userId:key` (and `userId:sessionId:key` for one session); one key reused
   for another account is a new request.
4. **Who counts as a holder (section 2.5).** An active person (`users.type = USER`, status `ACTIVE`)
   with an unexpired global grant of a system role (`tenant_id IS NULL`) whose `role_permission`
   rows include `user:manage`: the same joins as `RolePermissionRepository.forSubject`. Not counted:
   machine accounts, suspended or pending accounts, expired grants, and roles that only travel in an
   identity-provider token or in `trellis.identity.default-roles`, because they are not stored and
   cannot be enumerated. A holder who is the target and the only one is refused; a target who is not
   a holder is never refused. The count reads stored data only, which makes the rule stricter than
   a token-aware one, never looser.
5. **The lock (section 2.5)** is `SELECT ... FROM role ... FOR UPDATE ORDER BY id` over the system
   roles that carry `user:manage` (`PermissionHolders.lockHolderChanges`), taken before the user
   row and before the sessions. The holders of a permission are the grants of those roles, so
   locking them is the lock on that set. It needs no invented key, ends with the transaction, shows
   in `pg_locks` next to the data, and nothing else writes those rows (no foreign key points at
   them), so the only contention is between suspends. The user is then locked with the new
   `findAndLockUserById`, which must be the first read of that user so a stale entity cannot hide a
   concurrent change.
6. **Write results.** Suspend and restore answer 200 with the fresh detail; revoking one session
   answers 204; revoking all answers 200 `{revokedCount}`. `user_admin_action` rows are written
   only when something changed (a session revoked a second time, or an account with no live
   session, writes none), while the `@Audited` row is written for every accepted request.
7. **Previews.** Suspend ends the account's previews (`endActiveForUser`). Ending one or all
   sessions does not: a preview is bound to its login session, which no longer authenticates.
8. **A sign-in racing a suspend** can still open a session just before the suspend commits. It
   authenticates nothing, because every native request re-checks the account status; the suspend
   ends all sessions it can see. Revoke-all takes the user row lock, as sign-in does.
9. **No `@SecurityAudited`.** The plan asks for the normal `@Audited` row only, so no new
   `SecurityAction` values were added.
10. **Regenerated Python contracts renamed three enum classes.** The generator numbers equal enum
    names across modules; the new user `status` enum took `Status`, so the existing ones became
    `Status2`, `Status4` and `Status6`. The trellis-ai SDK is regenerated with them.
11. **Rate limit.** `identity-user-admin: 30/PT1M` per actor in `config/rate-limit.yml`, on the four
    write endpoints.
12. **Tests** (`trellis-app/src/test/java/io/trellis/app/identity`): `UserDirectoryTest`,
    `UserLifecycleTest`, `LastAdminProtectionTest`. The last file includes a two-thread race with a
    start latch (five rounds) and a deterministic test that a second transaction waits on the
    holder lock; removing the lock call makes the race fail with two 200s.
13. **Revoking a role grant is protected too (review fix).** `RevokeRoleGrantUseCase` can also
    remove the last holder of `user:manage`. When the grant is a global grant of a role that
    carries it, the use case takes the same holder lock first and refuses with 409
    `LAST_ADMIN_ACCOUNT` if that grant is the only one making an active person a holder
    (`PermissionHolders.isHolderGrant` and `isOnlyHolderGrant`, counted per grant, so a user who
    keeps another holding grant is not blocked). `GrantRoleUseCase` needs nothing: it only adds
    holders. Tests: refused for the last administrator, allowed with two, and a five-round race of
    "suspend A" against "revoke B's grant"; without the lock call it ends with no administrator.
