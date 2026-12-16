package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.learningcontent.api.error.VideoErrorCode;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.video.usecase.library.GetLibraryVideoUseCase;
import io.trellis.learningcontent.application.video.usecase.library.ImportVideoLibraryUseCase;
import io.trellis.learningcontent.application.video.usecase.library.LibraryPageRequest;
import io.trellis.learningcontent.application.video.usecase.library.ListLibraryVideosUseCase;
import io.trellis.learningcontent.application.video.usecase.library.OpenLibraryVideoUseCase;
import io.trellis.learningcontent.application.video.usecase.library.RecordVideoPositionUseCase;
import io.trellis.learningcontent.application.video.usecase.library.RemoveLibraryVideoUseCase;
import io.trellis.learningcontent.application.video.usecase.noting.AddVideoNoteUseCase;
import io.trellis.learningcontent.application.video.usecase.noting.DeleteVideoNoteUseCase;
import io.trellis.learningcontent.application.video.usecase.noting.ListVideoNotesUseCase;
import io.trellis.learningcontent.application.video.usecase.noting.UpdateVideoNoteUseCase;
import io.trellis.learningcontent.application.video.view.LibraryImportView;
import io.trellis.learningcontent.application.video.view.LibraryVideoView;
import io.trellis.learningcontent.application.video.view.VideoNoteView;
import io.trellis.learningcontent.web.rest.dto.library.ImportVideoLibraryRequest;
import io.trellis.learningcontent.web.rest.dto.library.LibraryVideoPage;
import io.trellis.learningcontent.web.rest.dto.library.OpenLibraryVideoRequest;
import io.trellis.learningcontent.web.rest.dto.library.RecordVideoPositionRequest;
import io.trellis.learningcontent.web.rest.dto.noting.VideoNotePage;
import io.trellis.learningcontent.web.rest.dto.noting.VideoNoteRequest;
import io.trellis.learningcontent.web.rest.mapper.VideoLibraryResponseMapper;
import io.trellis.platform.web.rest.VersionETags;
import jakarta.validation.Valid;
import java.net.URI;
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
 * The signed-in learner's video library: recent videos with the resume position, the notes on each
 * video, and the one-time import of what the browser kept. Another learner's data is never
 * addressable: it answers 404 like an unknown id. A note carries its version as {@code ETag} and an
 * edit requires it back in {@code If-Match}; adding a note takes an optional {@code
 * Idempotency-Key}.
 */
@RestController
@RequestMapping(VideoLibraryController.BASE_PATH)
@RequiredArgsConstructor
class VideoLibraryController {
  static final String BASE_PATH = "/api/video-study/me";
  private static final String VIDEO = "/videos/{videoId}";
  private static final String NOTES = "/notes";

  private final OpenLibraryVideoUseCase openVideo;
  private final RecordVideoPositionUseCase recordPosition;
  private final ListLibraryVideosUseCase listVideos;
  private final GetLibraryVideoUseCase getVideo;
  private final RemoveLibraryVideoUseCase removeVideo;
  private final ImportVideoLibraryUseCase importLibrary;
  private final ListVideoNotesUseCase listNotes;
  private final AddVideoNoteUseCase addNote;
  private final UpdateVideoNoteUseCase updateNote;
  private final DeleteVideoNoteUseCase deleteNote;

  @PutMapping(VIDEO)
  @RateLimited(policy = VideoRateLimitPolicies.LIBRARY_WRITE)
  public LibraryVideoView openVideo(
      final RequestContext ctx,
      @PathVariable final String videoId,
      @Valid @RequestBody final OpenLibraryVideoRequest request) {
    return openVideo.execute(ctx, request.toCommand(videoId));
  }

  @PutMapping(VIDEO + "/position")
  @RateLimited(policy = VideoRateLimitPolicies.POSITION)
  public ResponseEntity<Void> recordPosition(
      final RequestContext ctx,
      @PathVariable final String videoId,
      @Valid @RequestBody final RecordVideoPositionRequest request) {
    recordPosition.execute(ctx, videoId, request.toCommand());
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/videos")
  public LibraryVideoPage listVideos(
      final RequestContext ctx,
      @RequestParam(defaultValue = "" + LibraryPageRequest.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return VideoLibraryResponseMapper.toLibraryVideoPage(
        listVideos.execute(ctx, new LibraryPageRequest(first, after)));
  }

  @GetMapping(VIDEO)
  public LibraryVideoView getVideo(final RequestContext ctx, @PathVariable final String videoId) {
    return getVideo.execute(ctx, videoId);
  }

  @DeleteMapping(VIDEO)
  @RateLimited(policy = VideoRateLimitPolicies.LIBRARY_WRITE)
  public ResponseEntity<Void> removeVideo(
      final RequestContext ctx, @PathVariable final String videoId) {
    removeVideo.execute(ctx, videoId);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/import")
  @RateLimited(policy = VideoRateLimitPolicies.LIBRARY_IMPORT)
  public LibraryImportView importLibrary(
      final RequestContext ctx, @Valid @RequestBody final ImportVideoLibraryRequest request) {
    return importLibrary.execute(ctx, request.toCommand());
  }

  @GetMapping(VIDEO + NOTES)
  public VideoNotePage listNotes(
      final RequestContext ctx,
      @PathVariable final String videoId,
      @RequestParam(defaultValue = "" + LibraryPageRequest.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return VideoLibraryResponseMapper.toVideoNotePage(
        listNotes.execute(ctx, videoId, new LibraryPageRequest(first, after)));
  }

  @PostMapping(VIDEO + NOTES)
  @RateLimited(policy = VideoRateLimitPolicies.LIBRARY_WRITE)
  public ResponseEntity<VideoNoteView> addNote(
      final RequestContext ctx,
      @PathVariable final String videoId,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final VideoNoteRequest request) {
    final VideoNoteView added = addNote.execute(ctx, videoId, request.toCommand(), idempotencyKey);
    return ResponseEntity.created(URI.create(BASE_PATH + NOTES + "/" + added.id()))
        .eTag(VersionETags.of(added.version()))
        .body(added);
  }

  @PutMapping(NOTES + "/{id}")
  @RateLimited(policy = VideoRateLimitPolicies.LIBRARY_WRITE)
  public ResponseEntity<VideoNoteView> updateNote(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(HttpHeaders.IF_MATCH) final String ifMatch,
      @Valid @RequestBody final VideoNoteRequest request) {
    final long expected =
        VersionETags.parse(ifMatch, VideoErrorCode.VIDEO_NOTE_INVALID_PRECONDITION);
    final VideoNoteView updated = updateNote.execute(ctx, id, expected, request.toCommand());
    return ResponseEntity.ok().eTag(VersionETags.of(updated.version())).body(updated);
  }

  @DeleteMapping(NOTES + "/{id}")
  @RateLimited(policy = VideoRateLimitPolicies.LIBRARY_WRITE)
  public ResponseEntity<Void> deleteNote(final RequestContext ctx, @PathVariable final String id) {
    deleteNote.execute(ctx, id);
    return ResponseEntity.noContent().build();
  }
}
