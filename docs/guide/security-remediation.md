# Security remediation operations

The implementation follows ADR 0006 and the remediation plan. JDK 21 build includes PostgreSQL
and Redis Testcontainers checks. Deployment validation and migration require the actual deployment
inventory and cannot be inferred from the development test database.

## Required deployment configuration

Set trellis.security.issuer-uri whenever JWKS/issuer JWT authentication is enabled. The public
issuer can differ from the internal JWKS HTTP address. Keep the production audience allowlist.
Native-only dev/test can omit both issuer and JWKS; JWTs are then rejected.

Provide TRELLIS_IDENTITY_MAIL_ENCRYPTION_KEY as a Base64-encoded, randomly generated 32-byte AES key.
The committed dev/test key is a development fixture. Store production key material in the deployment
secret manager and classify/redact it. trellis.identity.mail.key-version selects its version.
Deploy the same key/version to all mail workers. Worker defaults use a one-minute lease, five
attempts and a 30-second retry-delay multiplier after the lease. SMTP timeouts are configured
below the normal lease duration. Monitor trellis.identity.mail outcomes and due/exhausted jobs.

The test profile and the setup job disable delivery. When rotating the key, stop new issuance and drain
jobs under the current version before swapping the key/version on all replicas. A job encrypted
under an unavailable version is retried, then marked FAILED at the attempt bound. Keep the old key until
all jobs and rollback requirements are resolved. This implementation intentionally has one active
decryption version, so a rolling key change cannot safely process old jobs without the drain.

## External principals

Every external user and service has a `users` row (ADR 0013). The first verified token of a principal
creates the row and its `user_identity` (issuer, kind and subject or client id) in one short
transaction; the actor id is then the decimal id of that row, for people and services alike. A native
account never links to an external one, even with an equal email, and a claim longer than its column
is rejected rather than cut. Disabling the `users` row rejects the principal's next token and its
`X-User-Id` delegation.

The encoded `oidc-user:` and `oidc-service:` ids, the principal-mapping operator scripts and their
tests were removed before the first deployment: nothing was stored under those ids, so no mapping is
needed. If an environment ever held such ids, add the rows with a reviewed one-off statement; the
application never rewrites identity data at startup.

### New grant target contract

`GrantRoleUseCase` validates new targets inside its transaction, after permission/idempotency
advice. The subject is the canonical positive decimal id of an existing `users` row, and its `users.type`
(`USER` or `SERVICE`) must equal the stated `subjectType`; the type is not stored on the grant and is
derived from the row when grants are read. Existence is checked without requiring ACTIVE status. An
external principal must have signed in once before it can be a subject; no IdP call is made.

Global scope is exactly `(*, *)`. Non-global scope types require a registered `GrantResourceLookup`;
currently `course` resolves a canonical positive decimal course Long ID through the existing JPA repository.
Register further lookups only for scopes actually used by their authorization consumers. Unknown
types and partial wildcards are rejected. Invalid subjects/scopes (including a type mismatch) return 400; missing
users/resources return 404. Denied callers receive 403 before target lookup. A successful idempotent
replay returns its original response and does not create or revalidate a new grant.

This is existence validation at creation. The database has no foreign key on `role_grant.user_id` (ADR 0004
and 0013), so an id written outside this path is not checked; accounts are disabled, never deleted.

## Schema and transaction changes

Apply new Liquibase changesets through the deployment's schema workflow. The pre-deployment
baseline (ADR 0010) creates `user_action_token` with the partial unique index
`uq_user_action_token_outstanding` (one outstanding action per user and type) in
`identity/003-user-action-token.sql`; the former data-fix changeset that retired older duplicates no
longer exists, because no deployed database ever held them. The unique index and the user-row locking
protocol work together: issuance retires the previous action under the lock, and the index rejects a
second outstanding one that bypasses it.

identity_mail_job and security_event are new tables. Enqueue and business mutation commit together.
A send acknowledged by SMTP can repeat after a worker crash before completion. New issuance
invalidates the previous action; pending mail for invalid actions is retired on polling after any
active lease expires. External send still has a race with newer issuance or consumption.

Queue payload is encrypted at rest. SENT/CANCELLED jobs clear their payload. FAILED jobs retain
ciphertext while their action remains valid, allowing reviewed requeue after repairing delivery/key
configuration. When that action expires or is consumed, polling clears the failed payload too.
To requeue a specific valid FAILED job, transactionally set status=PENDING, attempts=0,
completed_at=NULL, lease_id=NULL, lease_until=NULL and next_attempt_at to current time, conditioned
on the action still being active and ciphertext being nonempty. Do not issue a new secret for a retry.
Worker cleanup deletes
completed rows older than one day. If workers remain disabled, schedule equivalent maintenance
with the same lease/invalidation conditions before deleting data. Keep action/token retention policy
separate from mail-job retention.

## Revocation, audit and monitoring

Role permissions and grants now read current primary-DB state; grants.cache-ttl/cache-max-size are
removed. Ensure the datasource routes authorization reads to the intended primary, and measure
query count, p95 latency and connection pressure. Revocation does not cancel work already authorized.
Token direct permissions and token-role mappings are separate authority sources and require their
own token/mapping lifecycle when revocation must remove those rights too.

audit_event records committed annotated mutations. security_event stores the fixed fields ID,
time, actor type/ID, action, outcome, stable error code and correlation ID. Anonymous login failures
carry no claimed email identity. SUCCESS outcomes occur after commit; REJECTED/ERROR outcomes survive
business rollback. Inspect trellis.security.audit{outcome=unavailable} and fallback logs for sink
failure. A success outcome can be absent after a crash between commit and record, while the
transactional mutation audit remains authoritative.

security_event has no public query endpoint. Restrict database reads to authorized operations/security
roles and use the organization's approved retention period. Purge by occurred_at in bounded batches
under that policy. Avoid exporting payloads, credentials or mail contents into log/analytics stores.

## One active sign-in session per account

Off by default. The rules and their rationale are in [ADR 0009](../adr/0009-single-active-session.md);
this section only says how to run it.

| Key | Environment variable | Default |
| --- | --- | --- |
| `trellis.identity.single-session.enabled` | `TRELLIS_IDENTITY_SINGLE_SESSION_ENABLED` | `false` |
| `trellis.identity.single-session.refresh-grace` | `TRELLIS_IDENTITY_SINGLE_SESSION_REFRESH_GRACE` | `PT30S` |
| `trellis.identity.session-purge.worker-enabled` | `TRELLIS_IDENTITY_SESSION_PURGE_WORKER_ENABLED` | `true` |
| `trellis.identity.session-purge.interval` | `TRELLIS_IDENTITY_SESSION_PURGE_INTERVAL` | `PT15M` |
| `trellis.identity.session-purge.batch-size` | `TRELLIS_IDENTITY_SESSION_PURGE_BATCH_SIZE` | `500` |

To enable: roll out frontends that handle `SESSION_REPLACED` and `REFRESH_TOKEN_SUPERSEDED` first, then
set the first variable to `true` and restart. Turning it off again stops enforcement; history rows stay.

- A native sign-in replaces the account's other session. The new session's login response carries
  `previousSessionReplaced`; the old one gets 401 `SESSION_REPLACED` on requests and on refresh.
- A refresh with the just-rotated token inside the grace window gets 401 `REFRESH_TOKEN_SUPERSEDED`
  and the session survives; the client re-reads its stored credentials. After the window the same
  replay revokes the session.
- Every replacement writes an audit row and an `identity.session.replaced` v1 event (outbox).
  `user_session_history` keeps the replacement chain, client IP and user agent permanently; the purge
  job only deletes expired live rows.

Limits:

- The server identifies a session, not a person or a device. Two people sharing one browser, or a
  token copied to another machine, are not detected; replacement makes proxy sign-in visible, it does
  not prevent it.
- OIDC (Keycloak) sessions are not enforced yet, and the backend is not told about a logout done
  directly in Keycloak (no back-channel logout).
- When OIDC enforcement arrives, `trellis-cli` password-grant tokens will be rejected, because they
  carry `sid` but no `auth_time`; use the authorization-code flow for those checks.

## Verification

Run targeted JUnit classes, then `./gradlew build` on JDK 21. The security scenarios are grouped into
`NativeAuthenticationTest`, `OidcIdentityIsolationTest`, `CourseAuthorizationTest`, `RoleGrantTest`,
`ActionTokenConcurrencyTest`, `AuthenticationAuditTest` and `IdentityMailDeliveryTest` under the app's
`identity`, `security` and `course` test packages. They retain real HTTP/PostgreSQL checks and mock
external SMTP delivery. See [the test refactor plan](../tasks/TL-117/plan-refactor-security-tests.md) for the
scenario mapping and verification commands. `JwtDecodersTest` uses signed JWTs and a local JWKS
endpoint. `ExternalPrincipalTest`, `IdentityMailCipherTest` and `SecurityEventRecorderTest`
exercise isolated invariants.

Production rollout still needs the issuer/JWKS topology (an external principal gets its `users` row on its first verified token, so there is no mapping step), mail secret,
SMTP delivery checks and authorization-query load measurements. See
[the grant/compatibility follow-up](../tasks/TL-116/plan-grant-targets-and-identity-compatibility.md)
for the approved target contract and local verification evidence.
