# trellis-identity

Native email-and-password identity (table `users`): registration, email verification, sign-in, opaque sessions with refresh
rotation, password reset. It sits **beside** the OIDC provider rather than replacing it — a request may arrive
with a Keycloak JWT or with a native bearer token, and both resolve to the same `Actor`
(decision in [`docs/adr/0003-native-identity-and-oidc.md`](../docs/adr/0003-native-identity-and-oidc.md)).

Every principal has a `users` row (`type` `USER` for a person, `SERVICE` for an automated program). A
token from the identity provider is linked to its row through `user_identity` on first sight
(`ExternalPrincipalResolver`, [ADR 0013](../docs/adr/0013-linked-principals.md)), and `Actor.id()` is that
row's decimal id for native and external principals alike. Other modules store the id with no foreign key;
a disabled row rejects the principal's next request.

This module owns authentication only. **Authorization is not here**: what an actor may do comes from
`role_permission` and `role_grant`, owned by `trellis-platform`
([`docs/adr/0002-authorization-model.md`](../docs/adr/0002-authorization-model.md)).

## Layout

```text
io.trellis.identity
  IdentityModule                auto-configuration: scans application/, infrastructure/, web/
  IdentityProperties            token lifetimes, bcrypt strength, mail sender
  PasswordHashProperties        cap and wait timeout for concurrent hashing
  api/
    error/    IdentityErrorCode, IdentityErrors      wire codes + exception factories
  domain/
    user/     User, UserStatus, UserCredentials,
              EmailAddress, UserSignIn               native user and sign-in rules
    session/  UserSession                             refreshable native session
    token/    TokenType                               opaque secret families
    action/   UserActionToken, UserActionType         email verification and password reset
  application/
    usecase/  authentication/, registration/,
              password/, profile/                    one class and execute method per use case
    support/  ActionTokens, SignInGuard               shared application rules
    port/     UserRepository, PasswordHasher, TokenCodec, UserMailSender
    view/     AuthTokens, AuthenticatedUser         plain records returned by use cases
    mapper/   SessionMapper, UserMapper,
              AuthMethodSettingsMapper               static to<Target>(...) methods that build the views
  infrastructure/
    persistence/
      settings/   settings entities, adapters and AuthMethodSettingEntityMapper (entity -> view)
      user/       JPA adapter, user/password entities and repositories
      session/    session entity and repository
      action/     one-time action-token entity and repository
    security/     BcryptPasswordHasher, SecureTokenCodec, NativeTokenAuthenticationProvider
    messaging/    IdentityMailWorker, IdentityMailCipher, QueuedUserMailSender, ExpiredSessionPurgeWorker
    client/       SmtpUserMailSender
  web/rest/   AuthController                          /api/auth/*, one endpoint per use case
    dto/      LoginRequest, RegisterRequest, ...     request payloads, shape validation only
    mapper/   RoleGrantResponseMapper                application result -> response record
```

Its changesets live in `trellis-app/src/main/resources/db/changelog/schema/identity/` (ADR 0011).

## Tables

`users`, `user_credential`, `user_session`, `user_action_token` - plural, because `user` is a reserved word in
PostgreSQL. The credential (the password hash today; lockout and MFA
data later) lives in its own table so an account read never carries it. Sessions and action tokens store **only** a SHA-256 hash
of the secret: a database dump cannot be replayed as a token.

## Dev accounts

`trellis-app/.../db/changelog/data/dev/001-dev-users.sql` seeds `reader@example.test`, `staff@example.test` and
`admin@example.test` (passwords `reader-dev`, `staff-dev`, `admin-dev`) from `db.changelog-dev.yaml` only,
mirroring the Keycloak personas so both providers offer the same three roles. The same file grants them their
roles in `role_grant`, because a native actor carries the configured `trellis.identity.default-roles` (`learner,instructor`) — everything else a
native account may do is a stored grant. Details: [`docs/architecture/credential.md`](../docs/architecture/credential.md).

## What a copy of this base should check first

- `trellis.identity.*` in `application.yml`: token lifetimes, bcrypt strength, and the from-address.
- Whether native sign-in should exist at all. A product that only uses the IdP can drop this module from
  `settings.gradle.kts` and from `trellis-app`'s dependencies; nothing else depends on it.
