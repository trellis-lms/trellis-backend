package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoErrorCode;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.video.usecase.captionsource.CaptionChangesRequest;
import io.trellis.learningcontent.application.video.usecase.captionsource.GetCaptionPolicyUseCase;
import io.trellis.learningcontent.application.video.usecase.captionsource.GetCaptionSourcesUseCase;
import io.trellis.learningcontent.application.video.usecase.captionsource.ListCaptionChangesUseCase;
import io.trellis.learningcontent.application.video.usecase.captionsource.SaveCaptionPolicyUseCase;
import io.trellis.learningcontent.application.video.view.CaptionSourcesView;
import io.trellis.learningcontent.web.rest.dto.captionsource.CaptionChangePage;
import io.trellis.learningcontent.web.rest.dto.captionsource.SaveCaptionPolicyRequest;
import io.trellis.learningcontent.web.rest.mapper.CaptionSourceResponseMapper;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Where the worker gets captions. Admin routes need {@code caption-source:manage}; {@code /policy}
 * is what the worker follows. The ETag is the version of the whole policy.
 */
@RestController
@RequestMapping("/api/video-caption-sources")
@RequiredArgsConstructor
class CaptionSourceController {
  private final GetCaptionSourcesUseCase getSources;
  private final GetCaptionPolicyUseCase getPolicy;
  private final SaveCaptionPolicyUseCase savePolicy;
  private final ListCaptionChangesUseCase listChanges;

  @GetMapping
  public ResponseEntity<CaptionSourcesView> getCaptionSources(final RequestContext ctx) {
    return withETag(getSources.execute(ctx));
  }

  @PutMapping
  @RateLimited(policy = VideoRateLimitPolicies.CAPTION_ADMIN)
  public ResponseEntity<CaptionSourcesView> saveCaptionPolicy(
      final RequestContext ctx,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final SaveCaptionPolicyRequest request) {
    final long expected = VersionETags.parse(ifMatch, VideoErrorCode.CAPTION_INVALID_PRECONDITION);
    return withETag(savePolicy.execute(ctx, request.toCommand(expected)));
  }

  @GetMapping("/changes")
  public CaptionChangePage listCaptionChanges(
      final RequestContext ctx,
      @RequestParam(defaultValue = "" + CaptionChangesRequest.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return CaptionSourceResponseMapper.toCaptionChangePage(
        listChanges.execute(ctx, new CaptionChangesRequest(first, after)));
  }

  @GetMapping("/policy")
  public CaptionSourcesView getCaptionPolicy(final RequestContext ctx) {
    return getPolicy.execute(ctx);
  }

  private static ResponseEntity<CaptionSourcesView> withETag(final CaptionSourcesView view) {
    return ResponseEntity.ok().eTag(VersionETags.of(view.version())).body(view);
  }
}
