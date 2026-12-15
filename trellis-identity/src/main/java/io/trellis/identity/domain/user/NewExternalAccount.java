package io.trellis.identity.domain.user;

import java.time.Instant;

/**
 * A principal seen for the first time on a verified token: the {@code users} row and the identity
 * that links it to its provider. {@code email} is the provider's claim; it is kept on the identity
 * only and never becomes a native login.
 */
public record NewExternalAccount(
    UserType type,
    String displayName,
    ExternalIdentityKind kind,
    String issuer,
    String externalId,
    String email,
    Instant createdAt) {}
