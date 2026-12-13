package io.trellis.identity.application.view;

import jakarta.validation.constraints.NotNull;

/**
 * Native opaque access and refresh token pair. {@code previousSessionReplaced} tells a new session
 * that signing in ended another one (ADR 0009); it says nothing about that session.
 */
public record AuthTokens(
    @NotNull String accessToken, @NotNull String refreshToken, boolean previousSessionReplaced) {}
