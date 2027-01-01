package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.ChooseVideoGroupsUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.ListHiddenVideosUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.ListVideoSortingUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.ListVideosToReviewUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.PublicVideoPageRequest;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.ResortVideoUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.SetVideoVisibilityUseCase;
import io.trellis.learningcontent.application.video.view.HiddenVideoPageView;
import io.trellis.learningcontent.application.video.view.VideoReviewPageView;
import io.trellis.learningcontent.application.video.view.VideoSortingListView;
import io.trellis.learningcontent.application.video.view.VideoVisibilityView;
import io.trellis.learningcontent.web.rest.dto.publiclibrary.ChooseVideoGroupsRequest;
import io.trellis.learningcontent.web.rest.dto.publiclibrary.SetVideoVisibilityRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The admin's say over the public list; needs {@code public-video:moderate}. */
@RestController
@RequestMapping("/api/admin/videos")
@RequiredArgsConstructor
class VideoModerationController {
  private final SetVideoVisibilityUseCase setVisibility;
  private final ListHiddenVideosUseCase listHidden;
  private final ListVideoSortingUseCase listSorting;
  private final ListVideosToReviewUseCase listToReview;
  private final ChooseVideoGroupsUseCase chooseGroups;
  private final ResortVideoUseCase resortVideo;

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

  @GetMapping("/review")
  public VideoReviewPageView listVideosToReview(
      final RequestContext ctx,
      @RequestParam(defaultValue = "0") final int page,
      @RequestParam(defaultValue = "" + PublicVideoPageRequest.DEFAULT_SIZE) final int size) {
    return listToReview.execute(ctx, new PublicVideoPageRequest(page, size));
  }

  @GetMapping("/sorting")
  public VideoSortingListView listVideoSorting(
      final RequestContext ctx, @RequestParam final List<String> videoIds) {
    return listSorting.execute(ctx, videoIds);
  }

  @PutMapping("/{videoId}/groups")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @RateLimited(policy = VideoRateLimitPolicies.PUBLIC_MODERATION)
  public void chooseVideoGroups(
      final RequestContext ctx,
      @PathVariable final String videoId,
      @Valid @RequestBody final ChooseVideoGroupsRequest request) {
    chooseGroups.execute(ctx, videoId, request.topic(), request.kind());
  }

  @PostMapping("/{videoId}/sort")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @RateLimited(policy = VideoRateLimitPolicies.PUBLIC_MODERATION)
  public void resortVideo(final RequestContext ctx, @PathVariable final String videoId) {
    resortVideo.execute(ctx, videoId);
  }
}
