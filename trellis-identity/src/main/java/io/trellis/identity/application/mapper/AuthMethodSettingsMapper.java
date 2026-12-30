package io.trellis.identity.application.mapper;

import io.trellis.identity.application.port.AuthMethodSettingHistoryRecord;
import io.trellis.identity.application.view.AdminAuthMethodSettingsView;
import io.trellis.identity.application.view.AuthMethodSettingHistoryView;
import io.trellis.identity.application.view.AuthMethodSettingsCurrentView;
import io.trellis.identity.application.view.AuthMethodsView;
import io.trellis.identity.domain.settings.AuthMethodSettings;
import java.util.List;

/** Composes the admin settings response from the domain state or the read-side current row. */
public final class AuthMethodSettingsMapper {
  private AuthMethodSettingsMapper() {}

  public static AuthMethodSettingHistoryView toAuthMethodSettingHistoryView(
      final AuthMethodSettingHistoryRecord record, final String changedByName) {
    return new AuthMethodSettingHistoryView(
        record.revision(),
        record.password(),
        record.google(),
        record.selfTeaching(),
        record.reason(),
        record.changedBy(),
        changedByName,
        record.changedAt());
  }

  public static AuthMethodsView toAuthMethodsView(final AuthMethodSettings settings) {
    return new AuthMethodsView(settings.passwordEnabled(), settings.googleEnabled());
  }

  public static AdminAuthMethodSettingsView toAdminAuthMethodSettingsView(
      final AuthMethodSettings settings,
      final boolean googleConfigured,
      final List<AuthMethodSettingHistoryView> history) {
    return new AdminAuthMethodSettingsView(
        toAuthMethodsView(settings),
        googleConfigured,
        settings.selfTeachingEnabled(),
        settings.revision(),
        settings.updatedAt(),
        settings.updatedBy(),
        history);
  }

  public static AdminAuthMethodSettingsView toAdminAuthMethodSettingsView(
      final AuthMethodSettingsCurrentView current,
      final boolean googleConfigured,
      final List<AuthMethodSettingHistoryView> history) {
    return new AdminAuthMethodSettingsView(
        current.authMethods(),
        googleConfigured,
        current.selfTeaching(),
        current.revision(),
        current.updatedAt(),
        current.updatedBy(),
        history);
  }
}
