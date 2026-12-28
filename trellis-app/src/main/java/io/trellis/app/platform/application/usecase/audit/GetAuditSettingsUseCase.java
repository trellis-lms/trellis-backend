package io.trellis.app.platform.application.usecase.audit;

import io.trellis.app.config.AuditProperties;
import io.trellis.app.platform.application.view.AuditSettings;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetAuditSettingsUseCase {
  private final AuditProperties properties;

  @SecurityAudited(value = SecurityAction.AUDIT_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.AUDIT_READ)
  public AuditSettings execute(final RequestContext ctx) {
    return new AuditSettings(properties.retention(), false);
  }
}
