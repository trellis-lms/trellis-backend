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
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API");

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
