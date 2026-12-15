package io.trellis.identity.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.preview.PreviewContentVersion;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.usecase.preview.EndPreviewUseCase;
import io.trellis.identity.application.usecase.preview.GetPreviewUseCase;
import io.trellis.identity.application.usecase.preview.StartPreviewUseCase;
import io.trellis.identity.web.rest.dto.preview.PreviewResponse;
import io.trellis.identity.web.rest.dto.preview.StartPreviewRequest;
import io.trellis.identity.web.rest.mapper.PreviewResponseMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Self-service audience previews: look at a resource as its audience would. */
@RestController
@RequestMapping("/api/previews")
@RequiredArgsConstructor
class PreviewController {
  private final StartPreviewUseCase startPreview;
  private final GetPreviewUseCase getPreview;
  private final EndPreviewUseCase endPreview;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @RateLimited(policy = IdentityRateLimitPolicies.PREVIEW_START)
  public PreviewResponse start(
      final RequestContext ctx, @Valid @RequestBody final StartPreviewRequest request) {
    final PreviewContentVersion contentVersion =
        request.contentVersion() == null
            ? PreviewContentVersion.PUBLISHED
            : request.contentVersion();
    return PreviewResponseMapper.toPreviewResponse(
        startPreview.execute(
            ctx, request.audience(), request.resourceType(), request.resourceId(), contentVersion));
  }

  @GetMapping("/{id}")
  PreviewResponse get(final RequestContext ctx, @PathVariable final long id) {
    return PreviewResponseMapper.toPreviewResponse(getPreview.execute(ctx, id));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void end(final RequestContext ctx, @PathVariable final long id) {
    endPreview.execute(ctx, id);
  }
}
