package io.trellis.identity.infrastructure.persistence.settings;

import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.AuthMethodSettingHistoryRecord;
import io.trellis.identity.application.port.AuthMethodSettingsQueries;
import io.trellis.identity.application.view.AuthMethodSettingsCurrentView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** JPA adapter for {@link AuthMethodSettingsQueries}: entity rows straight into views. */
@Repository
@RequiredArgsConstructor
class JpaAuthMethodSettingsQueries implements AuthMethodSettingsQueries {
  private final AuthMethodSettingJpaRepository settings;
  private final AuthMethodSettingHistoryJpaRepository history;

  @Override
  public AuthMethodSettingsCurrentView current() {
    final AuthMethodSettingEntity row =
        settings
            .findSingleton()
            .orElseThrow(
                () -> new IllegalStateException(IdentityMessages.AUTH_METHOD_SETTING_MISSING));
    return AuthMethodSettingEntityMapper.toCurrentView(row);
  }

  @Override
  public List<AuthMethodSettingHistoryRecord> recentHistory(final int limit) {
    return history.findRecent(limit).stream()
        .map(AuthMethodSettingEntityMapper::toHistoryRecord)
        .toList();
  }
}
