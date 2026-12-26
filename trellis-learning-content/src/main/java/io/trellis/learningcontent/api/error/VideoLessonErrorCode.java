package io.trellis.learningcontent.api.error;

import io.trellis.common.error.ErrorCategory;
import io.trellis.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;

/** Error codes of video lessons; part of the API contract (clients branch on them). */
@RequiredArgsConstructor
public enum VideoLessonErrorCode implements ErrorCode {
  /** Video lessons belong to a user account (service or anonymous actors own none). */
  VIDEO_LESSON_OWNER_REQUIRED(
      ErrorCategory.FORBIDDEN, "A signed-in user account is required to make video lessons"),
  /** Unknown, malformed or another teacher's lesson (all alike). */
  VIDEO_LESSON_NOT_FOUND(ErrorCategory.NOT_FOUND, "Video lesson not found"),
  /** If-Match does not name the current version: the lesson was changed elsewhere. */
  VIDEO_LESSON_VERSION_MISMATCH(
      ErrorCategory.PRECONDITION_FAILED, "Video lesson was changed elsewhere"),
  /** If-Match is not a version ETag of this API. */
  VIDEO_LESSON_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API"),
  /** Unknown, malformed or another teacher's assignment (all alike). */
  VIDEO_ASSIGNMENT_NOT_FOUND(ErrorCategory.NOT_FOUND, "Video assignment not found"),
  /** Unknown, malformed or another teacher's class (all alike). */
  VIDEO_ASSIGNMENT_CLASS_NOT_FOUND(ErrorCategory.NOT_FOUND, "Class not found"),
  VIDEO_ASSIGNMENT_CLASS_ARCHIVED(ErrorCategory.CONFLICT, "The class is archived"),
  /** The lesson exists only as a draft. */
  VIDEO_ASSIGNMENT_NOT_SAVED(ErrorCategory.CONFLICT, "Save the lesson before giving it"),
  VIDEO_ASSIGNMENT_EMBED_REFUSED(
      ErrorCategory.CONFLICT, "The video cannot be played outside YouTube"),
  /** A class still has this lesson with its due date ahead. */
  VIDEO_ASSIGNMENT_ALREADY_GIVEN(ErrorCategory.CONFLICT, "The class already has this lesson"),
  /** Before the opening time a student reads the plan of the lesson and writes nothing. */
  VIDEO_ASSIGNMENT_NOT_OPEN(ErrorCategory.CONFLICT, "The lesson is not open yet"),
  /**
   * A cancelled assignment takes no further change or reminder, and its students can no longer open
   * it.
   */
  VIDEO_ASSIGNMENT_CANCELLED(ErrorCategory.CONFLICT, "The assignment was cancelled"),
  /** Changed by another request since this one read it. */
  VIDEO_ASSIGNMENT_CHANGED(ErrorCategory.CONFLICT, "The assignment was changed elsewhere"),
  VIDEO_ASSIGNMENT_STEP_NOT_ASSIGNED(ErrorCategory.CONFLICT, "The step was not assigned"),
  /** Not a key sentence of the lesson. */
  VIDEO_ASSIGNMENT_SENTENCE_NOT_FOUND(ErrorCategory.NOT_FOUND, "Sentence not found"),
  VIDEO_ASSIGNMENT_WORD_NOT_FOUND(ErrorCategory.NOT_FOUND, "Word not found"),
  VIDEO_ASSIGNMENT_ALL_FINISHED(ErrorCategory.CONFLICT, "Every student has finished"),
  VIDEO_ASSIGNMENT_STUDENT_FINISHED(ErrorCategory.CONFLICT, "The student has finished"),
  VIDEO_ASSIGNMENT_QUIZ_NOT_FOUND(ErrorCategory.NOT_FOUND, "Exam round not found"),
  /** Not given to every class of the assignment, or no longer to be taken. */
  VIDEO_ASSIGNMENT_QUIZ_NOT_USABLE(ErrorCategory.CONFLICT, "The exam cannot end this lesson"),
  /** Unknown to this assignment: never assigned, or gone without work. */
  VIDEO_ASSIGNMENT_STUDENT_NOT_FOUND(ErrorCategory.NOT_FOUND, "Student not found");

  private final ErrorCategory category;
  private final String title;

  @Override
  public String code() {
    return name();
  }

  @Override
  public ErrorCategory category() {
    return category;
  }

  @Override
  public String title() {
    return title;
  }
}
