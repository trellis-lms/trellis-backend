package io.trellis.identity.infrastructure.persistence.settings;

import io.trellis.identity.application.port.AuthMethodSettingsQueries;
import io.trellis.identity.application.view.AuthMethodSettingHistoryView;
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
                () ->
                    new IllegalStateException(
                        "Singleton auth_method_setting row (id = 1) is missing"));
    return AuthMethodSettingEntityMapper.toCurrentView(row);
  }

  @Override
  public List<AuthMethodSettingHistoryView> recentHistory(final int limit) {
    return history.findRecent(limit).stream()
        .map(AuthMethodSettingEntityMapper::toHistoryView)
        .toList();
  }
}
