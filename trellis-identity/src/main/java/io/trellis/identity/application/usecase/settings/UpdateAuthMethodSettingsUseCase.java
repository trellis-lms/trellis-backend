package io.trellis.identity.application.usecase.settings;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.mapper.AuthMethodSettingsMapper;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.AuthProviderReadiness;
import io.trellis.identity.application.support.AuthMethodSettingHistory;
import io.trellis.identity.application.view.AdminAuthMethodSettingsView;
import io.trellis.identity.domain.settings.AuthMethodSettings;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Updates enabled user sign-in methods and the self-start teaching switch with optimistic revision
 * checking, anti-lockout rules, and transactional audit recording.
 */
@Service
@RequiredArgsConstructor
public class UpdateAuthMethodSettingsUseCase {
  private final AuthMethodSettingsRepository settingsRepository;
  private final AuthMethodSettingHistory history;
  private final AuthProviderReadiness providerReadiness;
  private final ValidationPipeline<UpdateAuthMethodSettingsCommand> validationPipeline;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.SETTINGS_WRITE)
  @Transactional
  @Audited(
      action = IdentityAuditActions.AUTH_METHODS_UPDATED,
      aggregateType = IdentityAuditActions.AUTH_SETTINGS_AGGREGATE_TYPE,
      aggregateId = "#result.revision()")
  @Observed(name = "identity.settings.auth-methods.update")
  public AdminAuthMethodSettingsView execute(
      final RequestContext ctx, final UpdateAuthMethodSettingsCommand command) {
    validationPipeline.validate(ctx, command);

    final boolean googleConfigured = providerReadiness.isGoogleConfigured();

    // A stale revision is refused by the update below, so reading the kept value here is safe.
    final boolean selfTeaching =
        command.selfTeaching() == null
            ? settingsRepository.load().selfTeachingEnabled()
            : command.selfTeaching();
    final AuthMethodSettings next =
        new AuthMethodSettings(
            command.password(),
            command.google(),
            selfTeaching,
            command.expectedRevision() + 1,
            clock.instant(),
            ctx.actor().id());
    // Shape errors are collected by the pipeline first; the anti-lockout rules need a whole,
    // well-formed change and answer with their own codes.
    next.requireSignInPossible(googleConfigured);
    if (!settingsRepository.update(next, command.expectedRevision(), command.reason().trim())) {
      throw IdentityErrors.authSettingsConflict();
    }
    return AuthMethodSettingsMapper.toAdminAuthMethodSettingsView(
        next, googleConfigured, history.recent());
  }
}
