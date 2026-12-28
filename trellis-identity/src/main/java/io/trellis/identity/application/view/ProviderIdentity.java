package io.trellis.identity.application.view;

/**
 * What a verified ID token says about a person. {@code issuer} is the canonical spelling, and
 * {@code (issuer, subject)} is the identity; the email never is.
 */
public record ProviderIdentity(
    String issuer, String subject, String email, boolean emailVerified, String name) {}
