package io.trellis.identity.infrastructure.persistence.settings;

import io.trellis.identity.application.port.AuthMethodSettingHistoryRecord;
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
        toAuthMethodsView(row),
        row.isSelfTeachingEnabled(),
        row.getVersion(),
        row.getUpdatedAt(),
        row.getUpdatedBy());
  }

  static AuthMethodSettingHistoryRecord toHistoryRecord(final AuthMethodSettingHistoryEntity row) {
    return new AuthMethodSettingHistoryRecord(
        row.getRevision(),
        row.isPasswordEnabled(),
        row.isGoogleEnabled(),
        row.isSelfTeachingEnabled(),
        row.getReason(),
        row.getChangedBy(),
        row.getChangedAt());
  }
}
