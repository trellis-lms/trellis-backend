package io.trellis.app.config.mapper;

import io.trellis.app.config.AppConfigController;
import io.trellis.identity.api.dto.AuthMethods;
import java.util.Map;

public final class AppConfigMapper {
  private AppConfigMapper() {}

  public static AppConfigController.AppConfig toAppConfig(
      final Map<String, Boolean> featureFlags, final AuthMethods authMethods) {
    return new AppConfigController.AppConfig(featureFlags, authMethods);
  }
}
