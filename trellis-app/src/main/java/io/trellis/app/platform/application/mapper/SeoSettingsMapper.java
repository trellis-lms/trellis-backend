package io.trellis.app.platform.application.mapper;

import io.trellis.app.platform.application.view.SeoAdminSettings;
import io.trellis.app.platform.application.view.StoredSeoSetting;

public final class SeoSettingsMapper {
  private SeoSettingsMapper() {}

  public static SeoAdminSettings toSeoAdminSettings(
      final StoredSeoSetting stored, final String updatedByName) {
    return new SeoAdminSettings(
        stored.setting(), stored.version(), stored.updatedAt(), updatedByName);
  }
}
