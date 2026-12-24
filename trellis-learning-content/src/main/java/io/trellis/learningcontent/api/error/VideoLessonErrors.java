package io.trellis.learningcontent.api.error;

import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.TrellisException;

/** Exceptions of video lessons, so every entry point reports the same code and wording. */
public final class VideoLessonErrors {
  private VideoLessonErrors() {}

  public static TrellisException ownerRequired() {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_LESSON_OWNER_REQUIRED,
        LearningContentMessages.VIDEO_LESSON_OWNER_REQUIRED);
  }

  public static NotFoundException lessonNotFound(final String id) {
    return new NotFoundException(
        VideoLessonErrorCode.VIDEO_LESSON_NOT_FOUND,
        LearningContentMessages.VIDEO_LESSON_NOT_FOUND.formatted(id));
  }

  public static TrellisException versionMismatch(final String id, final long expectedVersion) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_LESSON_VERSION_MISMATCH,
        LearningContentMessages.VIDEO_LESSON_VERSION_CONFLICT.formatted(id, expectedVersion));
  }
}
