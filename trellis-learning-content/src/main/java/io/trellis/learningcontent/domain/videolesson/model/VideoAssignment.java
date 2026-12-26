package io.trellis.learningcontent.domain.videolesson.model;

import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * One saved revision of a lesson given to classes of one teacher.
 *
 * @param ownerId {@code users.id} of the teacher
 * @param steps in working order
 * @param quizRoundId the exam round that ends the lesson, or null
 * @param openedAt when the opening notice was queued, or null while it is still to come
 * @param cancelledAt when the teacher cancelled it, or null; students no longer have it
 * @param version counts the teacher's changes
 */
public record VideoAssignment(
    Long id,
    Long ownerId,
    Long lessonId,
    int lessonRevision,
    List<Long> classIds,
    Instant opensAt,
    Instant dueAt,
    List<LessonStep> steps,
    Long quizRoundId,
    Instant openedAt,
    Instant createdAt,
    Instant cancelledAt,
    long version) {
  public static final String AGGREGATE_TYPE = "VideoAssignment";

  public VideoAssignment {
    classIds = List.copyOf(classIds);
    steps = List.copyOf(steps);
  }

  /**
   * The due date is still ahead: the lesson cannot be given to these classes again, and students
   * who have not finished keep their class from being archived. A cancelled one is over.
   */
  public boolean isLive(final Instant now) {
    return !isCancelled() && now.isBefore(dueAt);
  }

  public boolean isCancelled() {
    return cancelledAt != null;
  }

  public VideoAssignment dueOn(final Instant newDueAt) {
    return new VideoAssignment(
        id,
        ownerId,
        lessonId,
        lessonRevision,
        classIds,
        opensAt,
        newDueAt,
        steps,
        quizRoundId,
        openedAt,
        createdAt,
        cancelledAt,
        version + 1);
  }

  /** Opening time has come and students have not been told. */
  public boolean isDueToOpen(final Instant now) {
    return !isCancelled() && openedAt == null && !opensAt.isAfter(now);
  }

  public boolean isOwnedBy(final Long userId) {
    return ownerId.equals(userId);
  }

  public boolean isGivenToAnyOf(final Collection<Long> ids) {
    return classIds.stream().anyMatch(ids::contains);
  }
}
