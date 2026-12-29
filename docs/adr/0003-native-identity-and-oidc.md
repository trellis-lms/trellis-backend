# 0003. Native identity with OIDC as a second provider

- Status: accepted; external principals get a `users` row, amended by [0013](0013-linked-principals.md);
  registration answers like Forgot Password, and a reset verifies the address (amendment below)
- Date: 2026-11-23
- Supersedes: ADR 0002 only where it assigned all authentication to an external identity provider

## Context

Trellis needs first-party Register, Login and Forgot Password flows using email and password. Keycloak/OIDC
must remain available as a second SSO provider, not the only credential store. The authorization decision in
ADR 0002 remains valid: regardless of how a user authenticates, Trellis permissions and scoped grants are
resolved inside Trellis.

Putting native credentials into Keycloak would make the requested first-party identity lifecycle an adapter
around Keycloak rather than a Trellis-owned feature. Putting identity tables in the platform would make a
generic infrastructure library own product data and password policy. Identity therefore has its own bounded
context and module.

## Decision

`trellis-identity` owns native accounts, adaptive password hashes, sessions and one-time email action tokens.
Password plaintext is accepted only at the command boundary and is never persisted or logged. Access,
refresh and email-verification secrets are generated from a cryptographic RNG. Password recovery uses a
human-readable, cryptographically random 60-bit code scoped to the canonical email address. PostgreSQL stores
only SHA-256 hashes of secrets and scoped reset codes.

Native access tokens are opaque and short-lived. A dedicated Spring Security authentication provider resolves
their hash against an active session and constructs the same typed `Actor` used for JWT authentication.
Refresh rotates both tokens while preserving the session's absolute expiry. Password reset revokes every
session for the account. Email verification and reset tokens are typed, single-use and expiring.

Keycloak stays enabled as provider two through Authorization Code + PKCE. Its JWTs continue through the
existing decoder and actor mapper. Native and OIDC subjects are never merged merely because their email claims
match; a future link operation must re-authenticate both identities.

Register, Login and Forgot Password are rate-limited below the controller. Login does not distinguish unknown
email from wrong password. Forgot Password always returns 202 for unknown, disabled, SMTP-failed and valid
accounts, so the wire response cannot enumerate users. Account-action mail goes through an application port;
SMTP is the production adapter and Mailpit provides the local end-to-end path.

## Amendment: nothing public says who has an account

- Registration answers `202` with an empty body for a new and for a known address, and hashes the
  password for both. No user id is returned. A known address is told by mail: an active account gets a
  notice naming the way in (password, or Google for an account that has no password), a suspended or
  service account nothing. The stored password and name never change.
- A pending account's password may have been chosen by a stranger who registered the address first,
  and after a second registration nobody can say which of the two chose it. So the second one, in one
  transaction with the user row locked, removes the password, retires the verification links and
  replaces the stored name with the part of the address before the `@`, whether or not the mail budget
  still allows a mail. The mailbox gets a password reset code, and whoever owns it chooses the
  password. The code is typed on the web's reset page and is never part of a link.
- The explicit resend request mails a link while the account still has its password, with text that
  tells a person who did not create the account not to open it. An account without one gets a reset
  code instead. The missing password is the only record of the second registration.
- One per-address budget covers the account mail anyone can cause to an existing account (forgot
  password, resend verification, registering the address again), so switching between them buys
  nothing; past it the answer is the same and nothing is sent. The first mail of a new account is
  outside it. The registration quota itself counts every address alike.
- A password reset with the mailed code proves the mailbox, so it also verifies the address of a
  pending account, in the same transaction, and retires every outstanding link and code. A suspended
  account stays suspended.

## Consequences

- Trellis now stores security-sensitive identity data and must back it up, migrate it and apply retention rules.
- Keycloak is optional for native users but remains a supported SSO path; both paths share authorization.
- Native bearer authentication performs a database lookup per request, giving immediate revocation without a
  signing-key lifecycle. Caching can be added only if revocation lag is made explicit.
- The browser contract currently returns access and refresh tokens. Moving refresh tokens to an HTTP-only BFF
  cookie remains recommended before production browser deployment.
- Automatic native/OIDC account linking, MFA, recovery codes and personal access tokens remain deferred.

Rate limiting follows ADR 0005. Native auth POST routes have IP quotas, while application
operations retain distributed account quotas. Forgot-password email quota exhaustion suppresses
code issuance and mail delivery with the same 202 response.

ADR 0006 supersedes the earlier synchronous SMTP, external subject-ID and cache behavior.
Native action emails now enqueue encrypted durable jobs atomically and are sent outside the
business transaction. JWT identity has issuer/type provenance. Native bearer resolves users
against the users table. Identity changes now have transactional mutation audit and separate
security outcome records.

A password somebody else chose (an administrator with `user:set-password`, or the setup job that
creates a new server's first accounts) is temporary: it opens no session by any way, and its owner
replaces it through `POST /api/auth/temporary-password`, under the sign-in quota. An administrator
cannot set their own password or that of a recovery, service or external account.
