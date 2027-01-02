package io.trellis.app.platform.application.usecase.seo;

import io.micrometer.observation.annotation.Observed;
import io.trellis.app.error.AppErrors;
import io.trellis.app.platform.application.mapper.SeoSettingsMapper;
import io.trellis.app.platform.application.port.SeoSettings;
import io.trellis.app.platform.application.support.SeoEditorNames;
import io.trellis.app.platform.application.support.SeoStateCache;
import io.trellis.app.platform.application.view.SeoAdminSettings;
import io.trellis.app.platform.application.view.StoredSeoSetting;
import io.trellis.app.platform.domain.seo.SeoSetting;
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

@Service
@RequiredArgsConstructor
public class UpdateSeoSettingsUseCase {
  public static final String ACTION_UPDATED = "seo.updated";
  public static final String AGGREGATE_TYPE = "PlatformSeo";
  private static final String SINGLETON_ID = "1";

  private final SeoSettings settings;
  private final SeoStateCache cache;
  private final SeoEditorNames editorNames;
  private final AuditRecorder auditRecorder;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.SEO_MANAGE)
  @Transactional
  @Observed(name = "platform.seo.update")
  public SeoAdminSettings execute(
      final RequestContext ctx, final UpdateSeoSettingsCommand command) {
    final SeoSetting setting = command.draft().validated();
    final Instant now = clock.instant();
    final Long editor = ActorIds.userIdOf(ctx.actor()).orElse(null);

    if (!settings.update(setting, command.expectedVersion(), now, editor)) {
      throw AppErrors.seoConflict();
    }
    cache.evictAfterCommit();
    auditRecorder.record(new AuditEntry(now, ctx, ACTION_UPDATED, AGGREGATE_TYPE, SINGLETON_ID));

    final StoredSeoSetting stored =
        new StoredSeoSetting(setting, command.expectedVersion() + 1, now, editor);
    return SeoSettingsMapper.toSeoAdminSettings(stored, editorNames.nameOf(editor));
  }
}
