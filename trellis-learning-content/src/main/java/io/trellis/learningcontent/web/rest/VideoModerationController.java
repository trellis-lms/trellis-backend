package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.ListHiddenVideosUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.PublicVideoPageRequest;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.SetVideoVisibilityUseCase;
import io.trellis.learningcontent.application.video.view.HiddenVideoPageView;
import io.trellis.learningcontent.application.video.view.VideoVisibilityView;
import io.trellis.learningcontent.web.rest.dto.publiclibrary.SetVideoVisibilityRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The admin's say over the public list; needs {@code public-video:moderate}. */
@RestController
@RequestMapping("/api/admin/videos")
@RequiredArgsConstructor
class VideoModerationController {
  private final SetVideoVisibilityUseCase setVisibility;
  private final ListHiddenVideosUseCase listHidden;

  @PutMapping("/{videoId}/visibility")
  @RateLimited(policy = VideoRateLimitPolicies.PUBLIC_MODERATION)
  public VideoVisibilityView setVideoVisibility(
      final RequestContext ctx,
      @PathVariable final String videoId,
      @Valid @RequestBody final SetVideoVisibilityRequest request) {
    return setVisibility.execute(ctx, videoId, request.toCommand());
  }

  @GetMapping("/hidden")
  public HiddenVideoPageView listHiddenVideos(
      final RequestContext ctx,
      @RequestParam(defaultValue = "0") final int page,
      @RequestParam(defaultValue = "" + PublicVideoPageRequest.DEFAULT_SIZE) final int size) {
    return listHidden.execute(ctx, new PublicVideoPageRequest(page, size));
  }
}
