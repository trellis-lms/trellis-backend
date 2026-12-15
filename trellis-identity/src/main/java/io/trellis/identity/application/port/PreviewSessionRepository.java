package io.trellis.identity.application.port;

import io.trellis.identity.api.dto.PreviewAudience;
import io.trellis.identity.api.dto.PreviewContentVersion;
import io.trellis.identity.domain.preview.PreviewSession;
import java.time.Instant;
import java.util.Optional;

/**
 * Persistence boundary for preview sessions. Callers start a preview while holding the owner's
 * {@code users} row lock, so the read-then-insert of {@link #countActive} and {@link #create}
 * cannot interleave for one user.
 */
public interface PreviewSessionRepository {

  PreviewSession create(PreviewSession session);

  Optional<PreviewSession> findById(Long id);

  /** Persists a slide or an end of an existing preview. */
  void update(PreviewSession session);

  Optional<PreviewSession> findActive(
      Long userId,
      PreviewAudience audience,
      String resourceType,
      String resourceId,
      PreviewContentVersion contentVersion,
      Instant now);

  int countActive(Long userId, Instant now);

  /** Ends every active preview of the user; returns how many ended. */
  int endActiveForUser(Long userId, Instant endedAt);

  /**
   * Ends every active preview of the user whose login session has this refresh token, whether or
   * not that session already ended. Logout only holds the token, not the user.
   */
  int endActiveForRefreshTokenOwner(String refreshTokenHash, Instant endedAt);

  /**
   * Deletes up to {@code limit} previews that ended or expired before {@code cutoff}. Rows locked
   * by another instance are skipped. Returns the number deleted.
   */
  int purgeFinished(Instant cutoff, int limit);
}
