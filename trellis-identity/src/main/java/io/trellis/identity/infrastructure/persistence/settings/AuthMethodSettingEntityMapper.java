package io.trellis.identity.infrastructure.persistence.settings;

import io.trellis.identity.application.view.AuthMethodSettingHistoryView;
import io.trellis.identity.application.view.AuthMethodSettingsCurrentView;
import io.trellis.identity.application.view.AuthMethodsView;

/** Maps settings entities to read views; entities never leave the infrastructure layer. */
final class AuthMethodSettingEntityMapper {
  private AuthMethodSettingEntityMapper() {}

  static AuthMethodsView toAuthMethodsView(final AuthMethodSettingEntity row) {
    return new AuthMethodsView(row.isPasswordEnabled(), row.isGoogleEnabled());
  }

  static AuthMethodSettingsCurrentView toCurrentView(final AuthMethodSettingEntity row) {
    return new AuthMethodSettingsCurrentView(
        toAuthMethodsView(row), row.getVersion(), row.getUpdatedAt(), row.getUpdatedBy());
  }

  static AuthMethodSettingHistoryView toHistoryView(final AuthMethodSettingHistoryEntity row) {
    return new AuthMethodSettingHistoryView(
        row.getRevision(),
        row.isPasswordEnabled(),
        row.isGoogleEnabled(),
        row.getReason(),
        row.getChangedBy(),
        row.getChangedAt());
  }
}
