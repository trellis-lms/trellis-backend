package io.trellis.identity.domain.session;

import java.time.Instant;

/** A session about to be opened: its token hashes, lifetimes and client provenance. */
public record NewUserSession(
    Long userId,
    String accessTokenHash,
    String refreshTokenHash,
    Instant accessExpiresAt,
    Instant refreshExpiresAt,
    Instant createdAt,
    SessionClientMetadata clientMetadata) {}
