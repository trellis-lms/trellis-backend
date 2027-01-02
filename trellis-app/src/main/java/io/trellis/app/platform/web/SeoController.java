package io.trellis.app.platform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.trellis.app.config.SeoProperties;
import io.trellis.app.platform.application.usecase.seo.GetSeoSettingsUseCase;
import io.trellis.app.platform.application.usecase.seo.GetSeoUseCase;
import io.trellis.app.platform.application.usecase.seo.UpdateSeoSettingsUseCase;
import io.trellis.app.platform.dto.seo.SeoSettingsView;
import io.trellis.app.platform.dto.seo.SeoView;
import io.trellis.app.platform.dto.seo.UpdateSeoSettingsRequest;
import io.trellis.app.platform.mapper.SeoMapper;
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
public class SeoController {
  static final String PATH = "/api/platform/seo";
  private static final String SETTINGS_PATH = "/api/platform/seo/settings";

  private final GetSeoUseCase publicRead;
  private final GetSeoSettingsUseCase adminRead;
  private final UpdateSeoSettingsUseCase update;
  private final SeoProperties properties;

  @PublicEndpoint
  @Operation(operationId = "getSeo")
  @GetMapping(PATH)
  public ResponseEntity<SeoView> get() {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(properties.cacheTtl()).cachePublic())
        .body(SeoMapper.toSeoView(publicRead.execute()));
  }

  @Operation(operationId = "getSeoSettings")
  @GetMapping(SETTINGS_PATH)
  public SeoSettingsView settings(final RequestContext ctx) {
    return SeoMapper.toSeoSettingsView(adminRead.execute(ctx));
  }

  @Operation(operationId = "updateSeoSettings")
  @PutMapping(SETTINGS_PATH)
  public SeoSettingsView update(
      final RequestContext ctx, @Valid @RequestBody final UpdateSeoSettingsRequest request) {
    return SeoMapper.toSeoSettingsView(update.execute(ctx, SeoMapper.toCommand(request)));
  }
}
