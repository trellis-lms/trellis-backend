package io.trellis.learningcontent.web.rest;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.dto.CaptionTrackKind;
import io.trellis.learningcontent.api.dto.CefrLevel;
import io.trellis.learningcontent.api.dto.LengthBand;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.DeferVideoAvailabilityUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.ListPublicVideoSectionsUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.ListPublicVideosUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.PublicVideoPageRequest;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.RecordVideoAvailabilityUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.RecordVideoGroupsUseCase;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.RecordVideoSortFailureUseCase;
import io.trellis.learningcontent.application.video.view.PublicVideoPageView;
import io.trellis.learningcontent.application.video.view.PublicVideoSectionsView;
import io.trellis.learningcontent.application.video.view.VideoGroupsView;
import io.trellis.learningcontent.domain.video.value.PublicVideoFilter;
import io.trellis.learningcontent.domain.video.value.PublicVideoSort;
import io.trellis.learningcontent.domain.video.value.PublicVideoTopic;
import io.trellis.learningcontent.domain.video.value.SpokenLanguage;
import io.trellis.learningcontent.web.rest.dto.publiclibrary.RecordSortFailureRequest;
import io.trellis.learningcontent.web.rest.dto.publiclibrary.RecordVideoGroupsRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The public video list for learners and moderators, and the worker's sorting write, which needs
 * {@code public-video:classify}.
 */
@RestController
@RequestMapping("/api/videos/public")
@RequiredArgsConstructor
class PublicVideoController {
  private final ListPublicVideosUseCase listVideos;
  private final ListPublicVideoSectionsUseCase listSections;
  private final RecordVideoGroupsUseCase recordGroups;
  private final RecordVideoSortFailureUseCase recordSortFailure;
  private final RecordVideoAvailabilityUseCase recordAvailability;
  private final DeferVideoAvailabilityUseCase deferAvailability;

  @GetMapping
  public PublicVideoPageView listPublicVideos(
      final RequestContext ctx,
      @RequestParam(defaultValue = "0") final int page,
      @RequestParam(defaultValue = "" + PublicVideoPageRequest.DEFAULT_SIZE) final int size,
      @RequestParam(required = false) final String q,
      @RequestParam(required = false) final String language,
      @RequestParam(required = false) final VideoKind kind,
      @RequestParam(required = false) final PublicVideoTopic topic,
      @RequestParam(required = false) final CefrLevel level,
      @RequestParam(required = false) final LengthBand length,
      @RequestParam(required = false) final CaptionTrackKind captionKind,
      @RequestParam(defaultValue = "POPULAR") final PublicVideoSort sort) {
    final SpokenLanguage wanted =
        language == null || language.isBlank()
            ? null
            : SpokenLanguage.of(language).orElseThrow(VideoErrors::languageFilterUnsupported);
    return listVideos.execute(
        ctx,
        new PublicVideoFilter(q, wanted, kind, topic, level, length, captionKind),
        sort,
        new PublicVideoPageRequest(page, size));
  }

  @GetMapping("/sections")
  public PublicVideoSectionsView listPublicVideoSections(
      final RequestContext ctx,
      @RequestParam(defaultValue = "POPULAR") final PublicVideoSort sort,
      @RequestParam(required = false) final Integer size) {
    return listSections.execute(ctx, sort, size);
  }

  /** The answer to a repeated check: availability only, never the groups. */
  @PutMapping("/{videoId}/availability")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void recordVideoAvailability(
      final RequestContext ctx,
      @PathVariable final String videoId,
      @Valid @RequestBody final RecordVideoGroupsRequest.AvailabilityRequest request) {
    recordAvailability.execute(ctx, videoId, request.toAvailability());
  }

  /** The daily spend cap left the check unmade; it is asked again the next day. */
  @PutMapping("/{videoId}/availability/deferral")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deferVideoAvailability(final RequestContext ctx, @PathVariable final String videoId) {
    deferAvailability.execute(ctx, videoId);
  }

  /** A sort attempt that ended in an error; the groups stay as they were. */
  @PutMapping("/{videoId}/sort-failure")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void recordVideoSortFailure(
      final RequestContext ctx,
      @PathVariable final String videoId,
      @Valid @RequestBody final RecordSortFailureRequest request) {
    recordSortFailure.execute(ctx, videoId, request.errorClass());
  }

  @PutMapping("/{videoId}/groups")
  public VideoGroupsView recordVideoGroups(
      final RequestContext ctx,
      @PathVariable final String videoId,
      @Valid @RequestBody final RecordVideoGroupsRequest request) {
    return recordGroups.execute(
        ctx,
        videoId,
        request.toGroups(),
        request.toAvailability(),
        request.toSpokenLanguage(),
        request.outcome(),
        request.toDetail());
  }
}
