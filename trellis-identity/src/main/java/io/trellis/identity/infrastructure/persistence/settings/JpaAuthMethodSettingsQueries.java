package io.trellis.identity.infrastructure.persistence.settings;

import io.trellis.identity.application.port.AuthMethodSettingsQueries;
import io.trellis.identity.application.view.AuthMethodSettingHistoryView;
import io.trellis.identity.application.view.AuthMethodSettingsCurrentView;
import io.trellis.identity.application.view.AuthMethodsView;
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
    return new AuthMethodSettingsCurrentView(
        new AuthMethodsView(row.isPasswordEnabled(), row.isGoogleEnabled()),
        row.getVersion(),
        row.getUpdatedAt(),
        row.getUpdatedBy());
  }

  @Override
  public List<AuthMethodSettingHistoryView> recentHistory(final int limit) {
    return history.findRecent(limit).stream()
        .map(
            row ->
                new AuthMethodSettingHistoryView(
                    row.getRevision(),
                    row.isPasswordEnabled(),
                    row.isGoogleEnabled(),
                    row.getReason(),
                    row.getChangedBy(),
                    row.getChangedAt()))
        .toList();
  }
}
