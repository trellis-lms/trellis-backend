package io.trellis.identity.application.port;

import io.trellis.identity.application.view.GuidePreferenceView;
import io.trellis.identity.domain.guide.GuideRole;
import java.time.Instant;
import java.util.List;

/** The guide choices of one user. Every method is scoped by the owner. */
public interface GuidePreferenceRepository {

  List<GuidePreferenceView> findByUser(Long userId);

  /**
   * Stores the choice, replacing an earlier one.
   *
   * @return false when it would be a new entry and the user already holds {@code maxPerUser}
   */
  boolean save(
      Long userId, GuideRole role, String key, boolean enabled, Instant now, int maxPerUser);

  /** Stores the choice only when the user has none for this guide; never changes one. */
  void saveIfAbsent(
      Long userId, GuideRole role, String key, boolean enabled, Instant now, int maxPerUser);
}
