package io.trellis.identity.infrastructure.persistence.guide;

import io.trellis.identity.application.port.GuidePreferenceRepository;
import io.trellis.identity.application.view.GuidePreferenceView;
import io.trellis.identity.domain.guide.GuideRole;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Implements the guide preference port over Spring Data JPA. */
@Repository
@RequiredArgsConstructor
public class JpaGuidePreferenceRepository implements GuidePreferenceRepository {
  private final UserGuidePreferenceJpaRepository preferences;

  @Override
  public List<GuidePreferenceView> findByUser(final Long userId) {
    return preferences.findByOwner(userId).stream()
        .map(UserGuidePreferenceEntityMapper::toGuidePreferenceView)
        .toList();
  }

  @Override
  public boolean save(
      final Long userId,
      final GuideRole role,
      final String key,
      final boolean enabled,
      final Instant now,
      final int maxPerUser) {
    return preferences.upsert(userId, role.name(), key, enabled, now, maxPerUser) > 0;
  }

  @Override
  public void saveIfAbsent(
      final Long userId,
      final GuideRole role,
      final String key,
      final boolean enabled,
      final Instant now,
      final int maxPerUser) {
    preferences.insertIfAbsent(userId, role.name(), key, enabled, now, maxPerUser);
  }
}
