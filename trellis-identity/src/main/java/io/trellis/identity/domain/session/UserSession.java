package io.trellis.identity.domain.session;

import io.trellis.identity.domain.user.User;
import java.time.Instant;

/**
 * Locked session row used for refresh-token validation, rotation and replay detection. It is found
 * by its current or its immediately previous refresh token; {@code rotatedAt} is set whenever a
 * previous token exists.
 */
public record UserSession(
    Long id,
    User user,
    String refreshTokenHash,
    Instant refreshExpiresAt,
    Instant rotatedAt,
    Instant revokedAt,
    SessionEndReason endReason) {

  public boolean isRevoked() {
    return revokedAt != null;
  }

  public boolean isCurrentRefreshToken(final String presentedHash) {
    return refreshTokenHash.equals(presentedHash);
  }
}
