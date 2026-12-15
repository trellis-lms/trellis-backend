package io.trellis.app.platform.application.usecase.audit;

import io.trellis.app.config.AuditProperties;
import io.trellis.app.platform.application.view.AuditSettings;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.PlatformPermissions;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetAuditSettingsUseCase {
  private final AuditProperties properties;

  @RequiresPermission(anyOf = PlatformPermissions.AUDIT_READ)
  public AuditSettings execute(final RequestContext ctx) {
    return new AuditSettings(properties.retention(), false);
  }
}
