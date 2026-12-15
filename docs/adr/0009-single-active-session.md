# 0009. Enforce a single active login session per account

- Status: accepted
- Date: 2026-12-13
- Updates: ADR 0003 and ADR 0006 on session concurrency and session client metadata retention

## Context

Trellis supports two user authentication paths (ADR 0003, ADR 0006):

1. First-party native accounts backed by opaque token hashes in `user_session`.
2. External OIDC JWTs (Keycloak in the local stack) verified statelessly by signature and issuer,
   mapped to issuer-scoped `oidc-user:<sha256>` principal identifiers. *Amended by ADR 0013: an
   external principal is a `users` row and its decimal id is the identifier; the single-session
   rule is unchanged.*

Previously, native sign-in always appended an unrestricted number of concurrent `user_session` rows,
and OIDC resource-server verification held no server-side session state. For high-stakes assessment
workflows, concurrent active sessions on one account facilitate proxy test-taking. Rejecting a newer
sign-in would lock out the legitimate owner whenever another party already holds a session, whereas
allowing the newer sign-in to supersede the existing one forces both parties into repeated
re-authentication and leaves an explicit replacement chain for investigation.

Reconstructing proxy sign-in incidents also requires network and client provenance beyond timestamps
and session identifiers alone, while keeping personal network metadata out of application logs,
generic audit tables and event buses.

## Decision

### Later sign-in wins behind a configuration toggle

Single-session enforcement is controlled by `trellis.identity.single-session.enabled` (default
`false`). The flag is read once, in `IdentityModule`, to select a `SessionConcurrencyPolicy`
(`SingleSessionPolicy` or `MultiSessionPolicy`); use cases and bearer authentication call the policy
and never test the flag. Native and OIDC principals remain distinct accounts and never share session
slots (ADR 0006).

When enabled, for **native sessions**:

- Sign-in locks the `users` row (`FOR UPDATE`), creates the new session, and ends every other active
  session of that user in one statement (`UPDATE … RETURNING`) with `end_reason = REPLACED`. The
  history row of each replaced session records `replaced_by_session_id`. Presenting an unexpired
  access token or refresh token of a replaced session returns HTTP 401 `SESSION_REPLACED`.
- Refresh locks only `user_session` (never `users`, avoiding lock-order cycles with sign-in) and
  records `previous_refresh_token_hash` on rotation: presenting the immediately superseded refresh
  token within `trellis.identity.single-session.refresh-grace` (default `PT30S`) returns 401
  `REFRESH_TOKEN_SUPERSEDED` without revoking the session so sibling browser tabs can re-read stored
  credentials, whereas presenting it after the grace window revokes the session with
  `end_reason = REPLAY`. Logout and password reset record `LOGOUT` and `PASSWORD_RESET`.

**OIDC sessions are Phase 3** and not part of this decision's first implementation: a
`SessionGate` invoked after bearer authentication for user JWTs (service JWTs and `X-Internal-Key`
bypass it), one slot per principal claimed when the incoming `(auth_time, sid_hash)` is greater, and
history keyed by `(principal_id, sid_hash, auth_time)` so both IdP logout and `prompt=login`
re-authentication (which increments `auth_time` while Keycloak keeps the SSO `sid`) preserve complete
replacement chains. Only `SHA-256(sid)` is persisted. Keycloak direct-grant
(`grant_type=password`) tokens carry `sid` but no `auth_time`, so they will be rejected while the
toggle is enabled. Schema, gate and the in-memory session key on authenticated tokens land together
with their first consumer.

### Replacement signals and audit

- Every replacement writes, in the sign-in transaction, an `audit_event`
  (`identity.session.replaced`, aggregate `UserSession` = the replaced session ID) and an outbox event
  `identity.session.replaced` v1 carrying principal and internal session keys, without credentials,
  emails or network addresses. The new session receives `previousSessionReplaced = true` in the
  `POST /api/auth/login` response.
- Sign-in and refresh keep the T8 aspects. `@Audited` and `@SecurityAudited` gained an optional SpEL
  `actor` attribute (e.g. `#result.actor()`), so their rows name the authenticated account instead of
  the anonymous caller. A rejection raised after the refresh token resolved to its account implements
  `AttributedRejection` (trellis-common), so the `security_event` names that account and, for
  replay, the action `REFRESH_REPLAY`. Rejected bearer requests record `AUTHENTICATE` with the
  specific code.
- `security_event` rows are written by `SecurityOutcomeAspect`, which runs outside the transaction:
  its own `REQUIRES_NEW` insert never needs a second pooled connection while the business
  transaction holds the first.

### Hot live sessions, cold permanent history

`user_session` holds only live state (token hashes, expiries, `revoked_at`, `end_reason`,
`previous_refresh_token_hash`) because it is read by access-token hash on every native request. A
scheduled job (`trellis.identity.session-purge.*`, serving app only) deletes rows whose access and
refresh tokens both lapsed more than the refresh grace ago, in bounded batches with
`FOR UPDATE SKIP LOCKED`, so several instances can purge concurrently.

`user_session_history` keeps one permanent row per native session: `created_at`, `ended_at`,
`end_reason` (adding `EXPIRED` for sessions closed by the purge), `replaced_by_session_id`,
`client_ip` and `user_agent`. It is written in the same transaction as session creation, and every
statement that ends a session updates the live row and the history row together (one statement,
live row first). The replacement chain (A → B → A) is reconstructable from this table alone.

### Permanent session client metadata in the history table only

Each native session creation records, in `user_session_history`:

- `client_ip` (`INET`), resolved exclusively through `ClientAddressResolver` so untrusted
  `X-Forwarded-For` headers are ignored; only IP literals are parsed (never DNS), and an unparseable
  value is stored as `NULL` rather than failing sign-in;
- `user_agent` (`VARCHAR(512)`), truncated to 512 Unicode code points.

These columns are retained permanently and exist only in the session history. They are never written
to logs, `audit_event`, `security_event` or outbox event payloads, and are not returned by
user-facing authentication APIs; dedicated administrative access and privacy-policy/account-deletion
handling belong to follow-up governance work.

## Consequences

- Native bearer authentication keeps a single join per request for active sessions; only a rejected
  token costs a second lookup to tell `SESSION_REPLACED` apart from an unknown token.
- The live table and its unique hash indexes stay proportional to live sessions; history grows with
  every sign-in but is never read on the request path.
- An already authenticated in-flight request running concurrently with replacement completes; the
  revocation takes effect on the next request.
- Client IP and user agent provide investigative provenance rather than device identity: shared NATs
  share IP addresses and user-agent headers are client-supplied.
- When Phase 3 lands, OIDC clients recovering from `SESSION_REPLACED` must force fresh IdP
  authentication (IdP logout or `prompt=login`); silent SSO token issuance with an older `auth_time`
  cannot reclaim the slot.
