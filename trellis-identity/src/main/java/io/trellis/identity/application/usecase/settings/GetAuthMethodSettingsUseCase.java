package io.trellis.identity.application.usecase.settings;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.AuthMethodSettingsQueries;
import io.trellis.identity.application.port.AuthProviderReadiness;
import io.trellis.identity.application.view.AdminAuthMethodSettingsView;
import io.trellis.identity.application.view.AuthMethodSettingsCurrentView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads the current sign-in method settings, OIDC provider readiness, and revision history. */
@Service
@RequiredArgsConstructor
public class GetAuthMethodSettingsUseCase {
  static final int HISTORY_LIMIT = 50;

  private final AuthMethodSettingsQueries queries;
  private final AuthProviderReadiness providerReadiness;

  @RequiresPermission(anyOf = IdentityPermissions.SETTINGS_READ)
  @Transactional(readOnly = true)
  @Observed(name = "identity.settings.auth-methods.get")
  public AdminAuthMethodSettingsView execute(final RequestContext ctx) {
    final AuthMethodSettingsCurrentView current = queries.current();
    return new AdminAuthMethodSettingsView(
        current.authMethods(),
        providerReadiness.isGoogleConfigured(),
        current.revision(),
        current.updatedAt(),
        current.updatedBy(),
        queries.recentHistory(HISTORY_LIMIT));
  }
}
