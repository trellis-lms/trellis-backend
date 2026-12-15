package io.trellis.platform.security;

/**
 * The claims of a verified token that identify its principal. {@code displayName} and {@code email}
 * are presentation data: they may be null and are never used to decide authority.
 */
public record ExternalPrincipal(
    ExternalPrincipalKind kind,
    String issuer,
    String externalId,
    String displayName,
    String email) {}
