package io.trellis.app.platform.application.port;

import io.trellis.app.platform.application.view.StoredSeoSetting;
import io.trellis.app.platform.domain.seo.SeoSetting;
import java.time.Instant;

/** Storage of the singleton SEO setting. */
public interface SeoSettings {

  StoredSeoSetting current();

  /**
   * Replaces the setting only when it is still at {@code expectedVersion}, and moves it to the next
   * version.
   *
   * @param updatedBy the {@code users.id} of the editor, or null for a system actor
   * @return false when another edit got there first
   */
  boolean update(SeoSetting setting, long expectedVersion, Instant updatedAt, Long updatedBy);
}
