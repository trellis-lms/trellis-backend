package io.trellis.app.platform.web;

import io.trellis.app.platform.dto.media.MediaUploadRequest;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.media.api.MediaRateLimitPolicies;
import io.trellis.platform.media.application.usecase.CompleteMediaUploadUseCase;
import io.trellis.platform.media.application.usecase.GetMediaUrlUseCase;
import io.trellis.platform.media.application.usecase.RequestMediaUploadUseCase;
import io.trellis.platform.media.application.view.MediaUploadView;
import io.trellis.platform.media.application.view.MediaUrlView;
import io.trellis.platform.media.application.view.MediaView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Stored pictures (ADR 0021). The browser asks for an upload, PUTs the bytes to the presigned URL,
 * then confirms; reading asks for a short-lived link. There is no delete: unused pictures are
 * cleaned up.
 */
@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
class MediaController {

  private final RequestMediaUploadUseCase requestUpload;
  private final CompleteMediaUploadUseCase completeUpload;
  private final GetMediaUrlUseCase getUrl;

  @PostMapping("/uploads")
  @ResponseStatus(HttpStatus.CREATED)
  @RateLimited(policy = MediaRateLimitPolicies.UPLOAD)
  public MediaUploadView requestMediaUpload(
      final RequestContext ctx, @Valid @RequestBody final MediaUploadRequest request) {
    return requestUpload.execute(ctx, request.contentType(), request.sizeBytes());
  }

  @PostMapping("/uploads/{id}/complete")
  public MediaView completeMediaUpload(final RequestContext ctx, @PathVariable final String id) {
    return completeUpload.execute(ctx, id);
  }

  @GetMapping("/{id}/url")
  public MediaUrlView getMediaUrl(final RequestContext ctx, @PathVariable final String id) {
    return getUrl.execute(ctx, id);
  }
}
