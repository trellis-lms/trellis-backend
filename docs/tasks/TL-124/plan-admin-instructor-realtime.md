# Admin users, instructor grants and WebSocket notifications

Jira: [TL-124](https://tama-nguyen.atlassian.net/browse/TL-124)

Status: scope and implementation plan, 2026-11-28; application code is not implemented by this plan.
Owner direction: deliver the admin identity/access slice before course authoring. Support granting
instructor to an existing user and creating a user with an initial instructor role, plus personal
WebSocket notifications when access changes.

## Existing baseline

- Backend main `8781af1`, web main `9361ac9`, AI main `51cf947` contain the previously merged CI/
  authentication/Long-ID work. Planning branch: `docs/TL-124-admin-identity-plan`.
- `RoleGrantController` exposes list/grant/revoke at `/api/platform/role-grants`; application use cases
  already authorize, audit and validate targets. They do not currently append a role-change outbox
  event or implement all delegation/last-admin invariants required by the admin stories.
- Identity supports native registration, verification, login, refresh, recovery and logout.
  `GetCurrentUserUseCase` reads current global permissions from the database; `AuthenticatedUser`
  exposes id, email, displayName and permissions, but no role assignments.
- Web admin is a placeholder. The current BFF proxy drops HTTP Upgrade headers and is not a
  WebSocket gateway. There is no implemented private per-user WebSocket delivery in the inspected
  backend/web code. The sample notification module models audience-based announcements.
- Browser credentials currently use localStorage. Production BFF session policy is still open
  under TL-112; the new transport must fit the reviewed session policy.

## User journeys and ownership

| Journey | Expected behavior | Jira owner |
| --- | --- | --- |
| Ordinary login | One login entry point for learners, instructors and administrators; read current roles and permissions after authentication | TL-125 / TL-128 |
| Grant existing user | Authorized admin finds an account, grants instructor with explicit scope, and sees the committed result and audit | TL-128 |
| Create with role | Authorized admin creates/invites an account with initial instructor role; account completes approved activation/password setup before normal login | TL-127 / TL-128 |
| Access changes online | Only the affected authenticated user receives a personal WebSocket notification; the client refreshes authoritative session/capability data | TL-124 coordination / TL-128 |
| Access changes offline | The next login/reconnect reads current roles/permissions, independently of WebSocket delivery | TL-125 / TL-128 |
| Revoke instructor | UI drops instructor actions after reconciliation; server rejects subsequent unauthorized course actions even if the client misses the event | TL-128 |
| Instructor creates course | Creation is denied before grant, allowed after grant according to approved course policy, and denied after revocation | TL-16 / TL-70 / TL-71 / TL-72 |

## Delivery order

1. TL-125: controlled bootstrap of the first administrator, admin portal access and separate
   capability permissions for user management and grant management.
2. TL-127: real user directory/detail and account creation/invitation; add initial-role selection
   only for a caller authorized for both account creation and that grant.
3. TL-128: role/permission catalog as needed, grant/revoke UI, role-assignment projection for the
   current user, delegation checks and anti-escalation/last-admin rules.
4. Personal WebSocket access-change delivery and UI reconciliation, coordinated under TL-124.
5. The course-draft slice: define instructor creation authority in TL-119/TL-70, then integrate the
   real form and E2E. Broader operations dashboards and AI governance follow their existing backlog.

## Authorization contract

Roles group capabilities; backend checks permissions and resource scopes on every protected
operation. Portal access alone does not grant user/grant management. Instructor does not imply
platform administration or management of every course.

Define the instructor permission mapping before implementation. The current course-create use case
requires global `course:manage`; review a distinct create capability and owner/scoped management
rather than granting broad management merely to unlock the create button.

Expose effective role assignments to the current user through an additive typed contract, including
scope and expiry where relevant. Keep global permissions distinct from scoped assignments.
Do not trust role names, user IDs or permissions supplied by the browser.

Create-with-role is one idempotent application operation: validate both authorities and the requested
role/scope before effects, then commit the account, initial grant, audit and required outbox records
atomically. Use existing identity/application boundaries and grant logic. Concurrent duplicate
requests cannot create two users/grants. A failed grant must not leave an unexpected created user.
Native account status and verification rules remain effective even when a role is assigned.

The proposed onboarding default is an invitation/password-setup flow: administrators do not receive
or disclose a permanent user password. Exact invitation expiry and activation rules need recording
with TL-127 before endpoint implementation. Existing-user conflicts are explicit; never overwrite
credentials or attach an external identity by matching email.

## WebSocket behavior and transaction boundary

On committed grant/revoke/access changes, emit a versioned typed event through the existing outbox.
The grant mutation and outbox append share the transaction. An event is delivered after commit;
rollback produces no user-visible successful grant notification. Avoid a direct socket send inside
the mutation transaction or an in-process callback as the only durable handoff.

Use the authenticated principal as the notification recipient. Browser clients cannot select another
user's subscription, publish role changes, or use the internal delegation key. Authenticate the
connection and subscriptions, validate Origin, bound message size/rate, and handle logout, expiry,
suspension and revocation on existing connections. Do not freeze authorization at handshake time.

Transport messages include only the minimal event identity/type, target access-change hint and
reconciliation/version information. No credential, token, admin-only audit detail or full permission
snapshot is a client-side authorization source. On receipt, invalidate/refetch current-user roles,
permissions and affected queries, update navigation, and show localized feedback. No logout/login
cycle is required merely to pick up a grant.

Expect duplicate, delayed and reordered events. Deduplicate visible feedback by event identity and
use version/reconciliation rules to avoid reverting UI to stale access. On reconnect, page focus or
an authorization rejection, refetch current access even if no event was received. Multiple tabs and
sessions of the same user reconcile; unrelated users receive no personal event. A socket outage
does not roll back a successful grant or permit a revoked operation.

The initial notification surface is a personal in-app access-change message. A persistent notification
inbox/read-state/retention feature is a separate product decision; offline access correctness must
not depend on notification history.

## Architecture decisions before transport code

Write an ADR for the new communication path and update the cross-repo guide, which currently
documents HTTP BFF access only. Select raw WebSocket vs STOMP and a same-origin upgrade route
supported by the deployment gateway; do not assume the existing Next fetch proxy supports Upgrade.

Resolve connection authentication alongside the BFF session policy. Browser WebSocket handshakes
cannot attach arbitrary Authorization headers; do not put a long-lived access/refresh token in a
URL. Review session-based handshake or an authenticated application-level protocol before coding.
Document native and external-principal behavior and allowed origins. Multi-instance fan-out must
reach the instance holding the socket; choose routing/broker behavior with measured needs.
Keep authoritative mutations in Java REST and publish the new event/protocol contract from backend.

## Acceptance and verification

- Existing account: normal login has no instructor actions; admin grants instructor; the correct
  online user sees the notification and refreshed role without re-login; authorized draft creation
  succeeds once the TL-16 form/API slice exists.
- New account: admin submits create-with-instructor once; the approved activation flow completes;
  normal login resolves the initial role. Retry returns the same result without duplicate effects.
- Revocation: the user sees the change and loses the action; direct REST access is denied even with
  stale UI or disconnected WebSocket. Permission checks after the committed revocation are authoritative.
- Rollback/lost HTTP response/concurrent retry: account/grant/outbox/audit invariants hold and no
  false success notification is delivered.
- Wrong user, anonymous connection, forged subscription, revoked session, expired authentication
  and disallowed Origin cannot receive another user's event.
- Reconnect, duplicate/reordered events, multiple tabs and multiple backend instances recover to
  current access without duplicate business mutation.
- Run backend integration/security/contract checks with real PostgreSQL, web unit checks and
  Playwright with mocks disabled against isolated backend/web/Mailpit and the selected socket path.
  Feature E2E/regression tests are planned here; follow the owner's testing authorization when implementing.

No runtime implementation, new schema, dependency, infrastructure reset, deployment or new feature
test has been performed in this planning change.

## References

- [TL-125 admin access](https://tama-nguyen.atlassian.net/browse/TL-125)
- [TL-127 users and sessions](https://tama-nguyen.atlassian.net/browse/TL-127)
- [TL-128 roles and grants](https://tama-nguyen.atlassian.net/browse/TL-128)
- [Current native/BFF session decisions](../TL-112/plan-authentication-user-fe-be.md)
- [Existing cross-repo boundary](../../architecture/cross-repo.md)
- [Spring Security WebSocket authentication, authorization and Origin](https://docs.spring.io/spring-security/reference/7.0/servlet/integrations/websocket.html)
- [Spring browser token-authentication constraints](https://docs.spring.io/spring-framework/reference/7.0/web/websocket/stomp/authentication-token-based.html)
