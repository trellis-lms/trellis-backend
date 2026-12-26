package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.videolesson.usecase.assigning.AssignVideoLessonUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.assigning.CancelVideoAssignmentUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.assigning.ChangeVideoAssignmentDueUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.reviewing.GetAssignmentStudentUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.reviewing.GetClassCardFiguresUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.reviewing.GetVideoAssignmentUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.reviewing.ListAssignmentStudentsUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.reviewing.ListClassVideoAssignmentsUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.reviewing.ListLessonAssignmentsUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.reviewing.RemindVideoAssignmentUseCase;
import io.trellis.learningcontent.application.videolesson.view.AssignmentStudentView;
import io.trellis.learningcontent.application.videolesson.view.ClassCardFiguresView;
import io.trellis.learningcontent.application.videolesson.view.CreatedAssignmentReminderView;
import io.trellis.learningcontent.application.videolesson.view.RosterStudentView;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentDetailView;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import io.trellis.learningcontent.web.rest.dto.videolesson.AssignVideoLessonRequest;
import io.trellis.learningcontent.web.rest.dto.videolesson.AssignmentStudentPage;
import io.trellis.learningcontent.web.rest.dto.videolesson.ChangeVideoAssignmentDueRequest;
import io.trellis.learningcontent.web.rest.dto.videolesson.RemindVideoAssignmentRequest;
import io.trellis.learningcontent.web.rest.dto.videolesson.VideoAssignmentPage;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Video lessons the signed-in teacher gave to classes. Another teacher's lesson, class or
 * assignment answers 404 like an unknown id.
 */
@RestController
@RequiredArgsConstructor
class VideoAssignmentController {
  static final String BASE_PATH = "/api/video-assignments";
  private static final String OF_LESSON = VideoLessonController.BASE_PATH + "/{id}/assignments";

  private final AssignVideoLessonUseCase assignLesson;
  private final ListLessonAssignmentsUseCase listOfLesson;
  private final ListClassVideoAssignmentsUseCase listOfClass;
  private final GetVideoAssignmentUseCase getAssignment;
  private final GetAssignmentStudentUseCase getStudent;
  private final ListAssignmentStudentsUseCase listStudents;
  private final RemindVideoAssignmentUseCase remind;
  private final ChangeVideoAssignmentDueUseCase changeDue;
  private final CancelVideoAssignmentUseCase cancel;
  private final GetClassCardFiguresUseCase getCardFigures;

  @GetMapping(OF_LESSON)
  public VideoAssignmentPage listLessonAssignments(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestParam(defaultValue = "" + ListLessonAssignmentsUseCase.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return pageOf(listOfLesson.execute(ctx, id, first, after));
  }

  @PostMapping(OF_LESSON)
  @RateLimited(policy = VideoRateLimitPolicies.LESSON_WRITE)
  public ResponseEntity<VideoAssignmentView> assignVideoLesson(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final AssignVideoLessonRequest request) {
    final VideoAssignmentView created =
        assignLesson.execute(ctx, id, request.toTerms(), idempotencyKey);
    return ResponseEntity.created(URI.create(BASE_PATH + "/" + created.id())).body(created);
  }

  @GetMapping(BASE_PATH)
  public VideoAssignmentPage listClassVideoAssignments(
      final RequestContext ctx,
      @RequestParam final String classId,
      @RequestParam(defaultValue = "" + ListClassVideoAssignmentsUseCase.DEFAULT_FIRST)
          final int first,
      @RequestParam(required = false) final String after) {
    return pageOf(listOfClass.execute(ctx, classId, first, after));
  }

  @GetMapping(BASE_PATH + "/card-figures")
  public ClassCardFiguresView getClassCardFigures(
      final RequestContext ctx, @RequestParam final String classId) {
    return getCardFigures.execute(ctx, classId);
  }

  @GetMapping(BASE_PATH + "/{id}")
  public VideoAssignmentDetailView getVideoAssignment(
      final RequestContext ctx, @PathVariable final String id) {
    return getAssignment.execute(ctx, id);
  }

  @GetMapping(BASE_PATH + "/{id}/students")
  public AssignmentStudentPage listAssignmentStudents(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestParam(required = false) final String q,
      @RequestParam(required = false) final RosterStatus status,
      @RequestParam(defaultValue = "" + ListAssignmentStudentsUseCase.DEFAULT_FIRST)
          final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<RosterStudentView> page =
        listStudents.execute(ctx, id, q, status, first, after);
    return new AssignmentStudentPage(page.items(), page.nextCursor(), page.hasNext());
  }

  @GetMapping(BASE_PATH + "/{id}/students/{studentId}")
  public AssignmentStudentView getAssignmentStudent(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final String studentId) {
    return getStudent.execute(ctx, id, studentId);
  }

  @PostMapping(BASE_PATH + "/{id}/reminders")
  @ResponseStatus(HttpStatus.CREATED)
  @RateLimited(policy = VideoRateLimitPolicies.ASSIGNMENT_REMINDER)
  public CreatedAssignmentReminderView remindVideoAssignment(
      final RequestContext ctx,
      @PathVariable final String id,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final RemindVideoAssignmentRequest request) {
    return remind.execute(ctx, id, request.studentIds(), request.text(), idempotencyKey);
  }

  @PutMapping(BASE_PATH + "/{id}/due-date")
  @RateLimited(policy = VideoRateLimitPolicies.LESSON_WRITE)
  public VideoAssignmentView changeVideoAssignmentDueDate(
      final RequestContext ctx,
      @PathVariable final String id,
      @Valid @RequestBody final ChangeVideoAssignmentDueRequest request) {
    return changeDue.execute(ctx, id, request.dueAt());
  }

  @PostMapping(BASE_PATH + "/{id}/cancel")
  @RateLimited(policy = VideoRateLimitPolicies.LESSON_WRITE)
  public VideoAssignmentView cancelVideoAssignment(
      final RequestContext ctx, @PathVariable final String id) {
    return cancel.execute(ctx, id);
  }

  private static VideoAssignmentPage pageOf(final CursorPage<VideoAssignmentView> page) {
    return new VideoAssignmentPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
