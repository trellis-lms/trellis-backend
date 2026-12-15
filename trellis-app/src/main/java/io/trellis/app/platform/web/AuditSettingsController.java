package io.trellis.app.platform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.trellis.app.platform.application.usecase.audit.GetAuditSettingsUseCase;
import io.trellis.app.platform.dto.audit.AuditSettingsView;
import io.trellis.app.platform.mapper.AuditEventMapper;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuditSettingsController {
  private final GetAuditSettingsUseCase settings;

  @Operation(operationId = "getAuditSettings")
  @GetMapping("/api/platform/audit-settings")
  public AuditSettingsView get(final RequestContext ctx) {
    return AuditEventMapper.toAuditSettingsView(settings.execute(ctx));
  }
}
