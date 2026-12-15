package io.trellis.identity.application.view;

import io.trellis.identity.domain.session.SessionEndReason;
import java.time.Instant;

/**
 * One session of an account, from its permanent history. It never carries a token or its hash.
 *
 * @param active whether the session is still live and can refresh
 * @param clientIp the address the session was opened from, null when it was not recorded
 */
public record AdminUserSession(
    Long id,
    Instant createdAt,
    Instant endedAt,
    SessionEndReason endReason,
    boolean active,
    String clientIp,
    String userAgent) {}
