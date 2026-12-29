package io.trellis.app.config.mapper;

import io.trellis.app.config.AppConfigController;
import io.trellis.app.config.ClientFeatureFlags;
import io.trellis.identity.api.dto.AuthMethods;

public final class AppConfigMapper {
  private AppConfigMapper() {}

  public static AppConfigController.AppConfig toAppConfig(
      final ClientFeatureFlags featureFlags,
      final AuthMethods authMethods,
      final boolean mailAvailable) {
    return new AppConfigController.AppConfig(featureFlags, authMethods, mailAvailable);
  }
}
