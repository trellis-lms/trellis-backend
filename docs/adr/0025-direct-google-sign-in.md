# 0025. Sign in with Google directly

- Status: accepted
- Date: 2026-12-28
- Amends: [0003](0003-native-identity-and-oidc.md) (a second way into a native account),
  [0013](0013-linked-principals.md) (an identity may link to an existing account)

## Context

Google sign-in was to go through Keycloak, which a first deployment does not want to run. The browser
talks only to the web app (a BFF), and native sessions already carry refresh, logout, single-session
and exam device binding.

## Decision

The backend is the OAuth client. The BFF creates state, nonce and the PKCE verifier and keeps them in
its sealed cookie; the backend holds the client secret, exchanges the code, verifies the ID token and
opens an ordinary native session. The provider sits behind an application port; only Google exists.

- The identity is `(issuer, USER, subject)`, never the email, stored with one spelling of the issuer.
  The provider must report the email as verified.
- A new person gets a `users` row with a login email and no password, plus a `user_identity` row.
- **An existing password account is linked only after its password is entered**, through a single-use
  link token that lasts ten minutes and allows five password checks. A submit refused by the sign-in
  quota checks nothing and counts as none. An email match alone never links.
- The sign-in screen is offered Google only when the administrator's switch is on and the client is
  configured. The administrator's settings show the two separately.
- A registration that never verified its email is activated for the proven owner of the address; its
  password, emailed links and sessions are removed.
- A login email marks a first-party account: it keeps the native default roles. A principal
  provisioned from an external bearer token has no login email and keeps none.
- A Google token is never accepted as an API credential.
- External bearer JWTs can be switched off, so a deployment can run without any OIDC server.

## Consequences

- A second secret to manage, and Google must be reachable to sign in with it.
- An account created through Google has no password until it uses password reset.
- Password sign-in still cannot be turned off: the recovery accounts depend on it.
- Another provider needs its own adapter and configuration; no table or screen chooses among several.
