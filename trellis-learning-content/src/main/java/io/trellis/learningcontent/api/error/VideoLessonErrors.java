package io.trellis.learningcontent.api.error;

import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.TrellisException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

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

  public static NotFoundException assignmentNotFound(final String id) {
    return new NotFoundException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_NOT_FOUND,
        LearningContentMessages.VIDEO_ASSIGNMENT_NOT_FOUND.formatted(id));
  }

  public static NotFoundException classNotFound(final String classId) {
    return new NotFoundException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_CLASS_NOT_FOUND,
        LearningContentMessages.VIDEO_ASSIGNMENT_CLASS_NOT_FOUND.formatted(classId));
  }

  public static TrellisException classArchived(final String classId) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_CLASS_ARCHIVED,
        LearningContentMessages.VIDEO_ASSIGNMENT_CLASS_ARCHIVED.formatted(classId));
  }

  public static TrellisException notSaved(final String lessonId) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_NOT_SAVED,
        LearningContentMessages.VIDEO_ASSIGNMENT_NOT_SAVED.formatted(lessonId));
  }

  public static TrellisException embedRefused(final String lessonId) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_EMBED_REFUSED,
        LearningContentMessages.VIDEO_ASSIGNMENT_EMBED_REFUSED.formatted(lessonId));
  }

  /** The problem names the classes and the due date, so the teacher knows when to try again. */
  public static TrellisException alreadyGiven(final List<String> classNames, final Instant dueAt) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_ALREADY_GIVEN,
        LearningContentMessages.VIDEO_ASSIGNMENT_ALREADY_GIVEN.formatted(
            String.join(", ", classNames), dueAt),
        Map.of("classNames", classNames, "dueAt", dueAt.toString()),
        null);
  }

  public static TrellisException notOpen(final String id, final Instant opensAt) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_NOT_OPEN,
        LearningContentMessages.VIDEO_ASSIGNMENT_NOT_OPEN.formatted(id, opensAt));
  }

  /** The student still reads the lesson but writes nothing, and the teacher changes nothing. */
  public static TrellisException classesArchived(final String id) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_CLASS_ARCHIVED,
        LearningContentMessages.VIDEO_ASSIGNMENT_CLASSES_ARCHIVED.formatted(id));
  }

  public static TrellisException assignmentCancelled(final String id) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_CANCELLED,
        LearningContentMessages.VIDEO_ASSIGNMENT_CANCELLED.formatted(id));
  }

  public static TrellisException assignmentChanged(final String id) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_CHANGED,
        LearningContentMessages.VIDEO_ASSIGNMENT_CHANGED.formatted(id));
  }

  public static TrellisException stepNotAssigned(final String step) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_STEP_NOT_ASSIGNED,
        LearningContentMessages.VIDEO_ASSIGNMENT_STEP_NOT_ASSIGNED.formatted(step));
  }

  public static NotFoundException sentenceNotFound(final int cueIndex) {
    return new NotFoundException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_SENTENCE_NOT_FOUND,
        LearningContentMessages.VIDEO_ASSIGNMENT_SENTENCE_NOT_FOUND.formatted(cueIndex));
  }

  public static NotFoundException studentNotFound(final String studentId) {
    return new NotFoundException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_STUDENT_NOT_FOUND,
        LearningContentMessages.VIDEO_ASSIGNMENT_STUDENT_NOT_FOUND.formatted(studentId));
  }

  public static NotFoundException wordNotFound(final String wordId) {
    return new NotFoundException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_WORD_NOT_FOUND,
        LearningContentMessages.VIDEO_ASSIGNMENT_WORD_NOT_FOUND.formatted(wordId));
  }

  public static TrellisException allFinished(final String id) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_ALL_FINISHED,
        LearningContentMessages.VIDEO_ASSIGNMENT_ALL_FINISHED.formatted(id));
  }

  public static TrellisException studentFinished(final String studentId) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_STUDENT_FINISHED,
        LearningContentMessages.VIDEO_ASSIGNMENT_STUDENT_FINISHED.formatted(studentId));
  }

  public static NotFoundException quizNotFound(final String roundId) {
    return new NotFoundException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_QUIZ_NOT_FOUND,
        LearningContentMessages.VIDEO_ASSIGNMENT_QUIZ_NOT_FOUND.formatted(roundId));
  }

  public static TrellisException quizNotUsable(final String roundId) {
    return new TrellisException(
        VideoLessonErrorCode.VIDEO_ASSIGNMENT_QUIZ_NOT_USABLE,
        LearningContentMessages.VIDEO_ASSIGNMENT_QUIZ_NOT_USABLE.formatted(roundId));
  }
}
