package io.trellis.identity.web.rest.dto.useradmin;

import io.trellis.identity.domain.session.SessionEndReason;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * One session of an account. It shows where the session came from, never a token or its hash.
 * {@code endReason} and {@code endedAt} are null while the session is live.
 */
public record AdminUserSessionView(
    @NotNull String id,
    @NotNull Instant createdAt,
    Instant endedAt,
    SessionEndReason endReason,
    @NotNull boolean active,
    String clientIp,
    String userAgent) {}
