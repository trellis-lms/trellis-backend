package io.trellis.app.platform.application.usecase.maintenance;

import io.micrometer.observation.annotation.Observed;
import io.trellis.app.error.AppErrors;
import io.trellis.app.platform.application.port.MaintenanceSettings;
import io.trellis.app.platform.application.support.MaintenanceStateCache;
import io.trellis.app.platform.application.view.MaintenanceStatus;
import io.trellis.app.platform.domain.maintenance.MaintenanceSetting;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.SecurityAction;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Turns maintenance mode on or off, or edits what visitors read, with optimistic version checking.
 * The audit action says which of the three happened, which {@code @Audited} cannot express because
 * its action is fixed per method, so the row is recorded here in the same transaction.
 */
@Service
@RequiredArgsConstructor
public class UpdateMaintenanceUseCase {
  public static final String ACTION_ENABLED = "maintenance.enabled";
  public static final String ACTION_DISABLED = "maintenance.disabled";
  public static final String ACTION_UPDATED = "maintenance.updated";
  public static final String AGGREGATE_TYPE = "PlatformMaintenance";
  private static final String SINGLETON_ID = "1";

  private final MaintenanceSettings settings;
  private final MaintenanceStateCache cache;
  private final AuditRecorder auditRecorder;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.MAINTENANCE_MANAGE)
  @Transactional
  @Observed(name = "platform.maintenance.update")
  public MaintenanceStatus execute(
      final RequestContext ctx, final UpdateMaintenanceCommand command) {
    final MaintenanceSetting setting =
        MaintenanceSetting.of(command.enabled(), command.title(), command.message());
    // Read only to tell the audit action; the guarded update below is what detects a conflict.
    final MaintenanceStatus before = settings.current();

    final Instant now = clock.instant();
    final boolean applied =
        settings.update(
            setting, command.expectedVersion(), now, ActorIds.userIdOf(ctx.actor()).orElse(null));
    if (!applied) {
      throw AppErrors.maintenanceConflict();
    }
    cache.evictAfterCommit();

    auditRecorder.record(
        new AuditEntry(
            now, ctx, actionOf(before.enabled(), setting.enabled()), AGGREGATE_TYPE, SINGLETON_ID));
    return new MaintenanceStatus(
        setting.enabled(), setting.title(), setting.message(), command.expectedVersion() + 1, now);
  }

  private static String actionOf(final boolean wasEnabled, final boolean enabled) {
    if (wasEnabled == enabled) {
      return ACTION_UPDATED;
    }
    return enabled ? ACTION_ENABLED : ACTION_DISABLED;
  }
}
