package io.trellis.app.platform.infrastructure.persistence.seo;

import io.trellis.app.error.AppMessages;
import io.trellis.app.platform.application.port.SeoSettings;
import io.trellis.app.platform.application.view.StoredSeoSetting;
import io.trellis.app.platform.domain.seo.SeoSetting;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** JPA adapter for {@link SeoSettings}. */
@Repository
@RequiredArgsConstructor
class JpaSeoSettings implements SeoSettings {
  private final PlatformSeoJpaRepository rows;
  private final PlatformSeoEntityMapper mapper;

  @Override
  public StoredSeoSetting current() {
    return rows.findSingleton()
        .map(mapper::toStoredSeoSetting)
        .orElseThrow(() -> new IllegalStateException(AppMessages.SEO_SETTING_MISSING));
  }

  @Override
  public boolean update(
      final SeoSetting setting,
      final long expectedVersion,
      final Instant updatedAt,
      final Long updatedBy) {
    return rows.updateIfVersionMatches(
            setting.googleSiteVerification(),
            setting.bingSiteVerification(),
            mapper.write(setting.extraMetaTags()),
            setting.indexingAllowed(),
            setting.locales().vi().title(),
            setting.locales().vi().description(),
            setting.locales().en().title(),
            setting.locales().en().description(),
            setting.locales().zh().title(),
            setting.locales().zh().description(),
            setting.defaultShareImageUrl(),
            updatedAt,
            updatedBy,
            expectedVersion)
        == 1;
  }
}
