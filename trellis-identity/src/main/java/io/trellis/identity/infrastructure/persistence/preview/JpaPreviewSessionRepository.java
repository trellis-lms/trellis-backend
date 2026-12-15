package io.trellis.identity.infrastructure.persistence.preview;

import io.trellis.identity.api.dto.PreviewAudience;
import io.trellis.identity.api.dto.PreviewContentVersion;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.domain.preview.PreviewSession;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Implements the preview port over Spring Data JPA. */
@Repository
@RequiredArgsConstructor
public class JpaPreviewSessionRepository implements PreviewSessionRepository {
  private final PreviewSessionJpaRepository previews;

  @Override
  public PreviewSession create(final PreviewSession session) {
    return PreviewSessionEntityMapper.toDomain(
        previews.saveAndFlush(PreviewSessionEntityMapper.toNewEntity(session)));
  }

  @Override
  public Optional<PreviewSession> findById(final Long id) {
    return previews.findById(id).map(PreviewSessionEntityMapper::toDomain);
  }

  @Override
  public void update(final PreviewSession session) {
    final PreviewSessionEntity row = previews.findById(session.id()).orElseThrow();
    row.setExpiresAt(session.expiresAt());
    row.setEndedAt(session.endedAt());
    previews.saveAndFlush(row);
  }

  @Override
  public Optional<PreviewSession> findActive(
      final Long userId,
      final PreviewAudience audience,
      final String resourceType,
      final String resourceId,
      final PreviewContentVersion contentVersion,
      final Instant now) {
    return previews
        .findActive(userId, audience.name(), resourceType, resourceId, contentVersion.name(), now)
        .map(PreviewSessionEntityMapper::toDomain);
  }

  @Override
  public int countActive(final Long userId, final Instant now) {
    return previews.countActive(userId, now);
  }

  @Override
  public int endActiveForUser(final Long userId, final Instant endedAt) {
    return previews.endActiveForUser(userId, endedAt);
  }

  @Override
  public int endActiveForRefreshTokenOwner(final String refreshTokenHash, final Instant endedAt) {
    return previews.endActiveForRefreshTokenOwner(refreshTokenHash, endedAt);
  }

  @Override
  public int purgeFinished(final Instant cutoff, final int limit) {
    return previews.purgeFinished(cutoff, limit);
  }
}
