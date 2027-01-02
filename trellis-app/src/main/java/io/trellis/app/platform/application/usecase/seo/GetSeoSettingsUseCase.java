package io.trellis.app.platform.application.usecase.seo;

import io.trellis.app.platform.application.mapper.SeoSettingsMapper;
import io.trellis.app.platform.application.port.SeoSettings;
import io.trellis.app.platform.application.support.SeoEditorNames;
import io.trellis.app.platform.application.view.SeoAdminSettings;
import io.trellis.app.platform.application.view.StoredSeoSetting;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads past the cache, so an editor never starts from a stale version. */
@Service
@RequiredArgsConstructor
public class GetSeoSettingsUseCase {
  private final SeoSettings settings;
  private final SeoEditorNames editorNames;

  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.SEO_MANAGE)
  @Transactional(readOnly = true)
  public SeoAdminSettings execute(final RequestContext ctx) {
    final StoredSeoSetting stored = settings.current();
    return SeoSettingsMapper.toSeoAdminSettings(stored, editorNames.nameOf(stored.updatedBy()));
  }
}
