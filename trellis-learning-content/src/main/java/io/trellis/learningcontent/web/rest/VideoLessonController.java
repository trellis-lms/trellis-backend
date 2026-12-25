package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.learningcontent.api.error.VideoLessonErrorCode;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonFilter;
import io.trellis.learningcontent.application.videolesson.usecase.authoring.CreateVideoLessonUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.authoring.DiscardVideoLessonDraftUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.authoring.GetVideoLessonTotalsUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.authoring.GetVideoLessonUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.authoring.ListVideoLessonsUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.authoring.RecordVideoLessonEmbeddingUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.authoring.SaveVideoLessonDraftUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.authoring.SaveVideoLessonRevisionUseCase;
import io.trellis.learningcontent.application.videolesson.view.LessonDraftView;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonTotalsView;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonView;
import io.trellis.learningcontent.domain.videolesson.value.LessonSort;
import io.trellis.learningcontent.domain.videolesson.value.LessonStatusFilter;
import io.trellis.learningcontent.web.rest.dto.videolesson.LessonContentRequest;
import io.trellis.learningcontent.web.rest.dto.videolesson.LessonEmbeddingRequest;
import io.trellis.learningcontent.web.rest.dto.videolesson.VideoLessonPage;
import io.trellis.learningcontent.web.rest.mapper.VideoLessonResponseMapper;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.OptionalLong;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The signed-in teacher's video lessons. Another teacher's lesson answers 404 like an unknown id. A
 * lesson carries its version as {@code ETag}; a write of its content requires it back in {@code
 * If-Match}.
 */
@RestController
@RequestMapping(VideoLessonController.BASE_PATH)
@RequiredArgsConstructor
class VideoLessonController {
  static final String BASE_PATH = "/api/video-lessons";
  private static final String LESSON = "/{id}";
  private static final String DRAFT = LESSON + "/draft";

  private final ListVideoLessonsUseCase listLessons;
  private final GetVideoLessonTotalsUseCase getTotals;
  private final CreateVideoLessonUseCase createLesson;
  private final GetVideoLessonUseCase getLesson;
  private final SaveVideoLessonDraftUseCase saveDraft;
  private final DiscardVideoLessonDraftUseCase discardDraft;
  private final SaveVideoLessonRevisionUseCase saveRevision;
  private final RecordVideoLessonEmbeddingUseCase recordEmbedding;

  @GetMapping
  public VideoLessonPage listVideoLessons(
      final RequestContext ctx,
      @RequestParam(required = false) final String q,
      @RequestParam(required = false) final LessonStatusFilter status,
      @RequestParam(required = false) final String language,
      @RequestParam(required = false) final LessonSort sort,
      @RequestParam(defaultValue = "" + VideoLessonFilter.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return VideoLessonResponseMapper.toVideoLessonPage(
        listLessons.execute(ctx, new VideoLessonFilter(q, status, language, sort, first, after)));
  }

  @GetMapping("/totals")
  public VideoLessonTotalsView getVideoLessonTotals(final RequestContext ctx) {
    return getTotals.execute(ctx);
  }

  @PostMapping
  @RateLimited(policy = VideoRateLimitPolicies.LESSON_WRITE)
  public ResponseEntity<VideoLessonView> createVideoLesson(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final LessonContentRequest request) {
    final VideoLessonView created = createLesson.execute(ctx, request.toContent(), idempotencyKey);
    return ResponseEntity.created(URI.create(BASE_PATH + "/" + created.id()))
        .eTag(VersionETags.of(created.version()))
        .body(created);
  }

  @GetMapping(LESSON)
  public ResponseEntity<VideoLessonView> getVideoLesson(
      final RequestContext ctx, @PathVariable final String id) {
    final VideoLessonView lesson = getLesson.execute(ctx, id);
    return ResponseEntity.ok().eTag(VersionETags.of(lesson.version())).body(lesson);
  }

  @PutMapping(DRAFT)
  @RateLimited(policy = VideoRateLimitPolicies.LESSON_WRITE)
  public ResponseEntity<LessonDraftView> saveVideoLessonDraft(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final LessonContentRequest request) {
    final LessonDraftView saved =
        saveDraft.execute(ctx, id, expectedVersion(ifMatch), request.toContent());
    return ResponseEntity.ok().eTag(VersionETags.of(saved.version())).body(saved);
  }

  @DeleteMapping(DRAFT)
  @RateLimited(policy = VideoRateLimitPolicies.LESSON_WRITE)
  public ResponseEntity<Void> discardVideoLessonDraft(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch) {
    final OptionalLong version = discardDraft.execute(ctx, id, expectedVersion(ifMatch));
    final HttpHeaders headers = new HttpHeaders();
    version.ifPresent(value -> headers.setETag(VersionETags.of(value)));
    return ResponseEntity.noContent().headers(headers).build();
  }

  @PostMapping(LESSON + "/revisions")
  @RateLimited(policy = VideoRateLimitPolicies.LESSON_WRITE)
  public ResponseEntity<VideoLessonView> saveVideoLesson(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final LessonContentRequest request) {
    final VideoLessonView saved =
        saveRevision.execute(ctx, id, expectedVersion(ifMatch), request.toContent());
    return ResponseEntity.created(URI.create(BASE_PATH + "/" + saved.id()))
        .eTag(VersionETags.of(saved.version()))
        .body(saved);
  }

  @PutMapping(LESSON + "/embedding")
  @RateLimited(policy = VideoRateLimitPolicies.LESSON_WRITE)
  public ResponseEntity<Void> recordVideoLessonEmbedding(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final LessonEmbeddingRequest request) {
    recordEmbedding.execute(ctx, id, request.refused());
    return ResponseEntity.noContent().build();
  }

  private static long expectedVersion(final String ifMatch) {
    return VersionETags.parse(ifMatch, VideoLessonErrorCode.VIDEO_LESSON_INVALID_PRECONDITION);
  }
}
