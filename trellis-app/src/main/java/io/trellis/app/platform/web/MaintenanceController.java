package io.trellis.app.platform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.trellis.app.config.MaintenanceProperties;
import io.trellis.app.platform.application.usecase.maintenance.GetMaintenanceStatusUseCase;
import io.trellis.app.platform.application.usecase.maintenance.UpdateMaintenanceUseCase;
import io.trellis.app.platform.dto.maintenance.MaintenanceView;
import io.trellis.app.platform.dto.maintenance.UpdateMaintenanceRequest;
import io.trellis.app.platform.mapper.MaintenanceMapper;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.web.security.PublicEndpoint;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MaintenanceController {
  static final String PATH = "/api/platform/maintenance";

  private final GetMaintenanceStatusUseCase status;
  private final UpdateMaintenanceUseCase update;
  private final MaintenanceProperties properties;

  @PublicEndpoint
  @Operation(operationId = "getMaintenance")
  @GetMapping(PATH)
  public ResponseEntity<MaintenanceView> get() {
    // Shared caches and browsers may hold the answer for as long as the server's own copy lives.
    return ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(properties.cacheTtl()).cachePublic())
        .body(MaintenanceMapper.toMaintenanceView(status.execute()));
  }

  @Operation(operationId = "updateMaintenance")
  @PutMapping(PATH)
  public MaintenanceView update(
      final RequestContext ctx, @Valid @RequestBody final UpdateMaintenanceRequest request) {
    return MaintenanceMapper.toMaintenanceView(update.execute(ctx, request.toCommand()));
  }
}
