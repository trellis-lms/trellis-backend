package io.trellis.learningcontent.domain.course.model;

import io.trellis.common.error.ConflictException;
import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.dto.CourseStatus;
import io.trellis.learningcontent.api.error.CourseErrorCode;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.course.value.CourseCode;
import java.time.Instant;

/**
 * The Course aggregate. Immutable: each transition returns the next state with {@code version + 1};
 * the repository writes it only if the stored version is still the one that was read (optimistic
 * concurrency).
 *
 * <p>Generated skeleton: add the fields and transitions of the real aggregate here, and keep every
 * rule that can be decided from the aggregate alone in this class (not in the use case, not in the
 * controller).
 *
 * @param version starts at 1, increases by one per change; exposed as the ETag
 */
public record Course(
    Long id,
    CourseCode code,
    CourseDetails details,
    CourseStatus status,
    Long ownerId,
    long version,
    Instant createdAt,
    Instant updatedAt,
    Instant activatedAt,
    Instant archivedAt) {
  public static final String AGGREGATE_TYPE = "Course";
  private static final long FIRST_VERSION = 1;

  public Course {
    Checks.notNull(id, LearningContentMessages.Fields.ID);
    Checks.notNull(code, LearningContentMessages.Fields.CODE);
    Checks.notNull(details, LearningContentMessages.Fields.DETAILS);
    Checks.notNull(status, LearningContentMessages.Fields.STATUS);
  }

  /**
   * @param ownerId the id of the creator's {@code users} row; null for a course the system itself
   *     created, which has no human owner and so is owned by nobody
   */
  public static Draft draft(
      final CourseCode code, final CourseDetails details, final Long ownerId, final Instant now) {
    return new Draft(code, details, ownerId, now);
  }

  public record Draft(CourseCode code, CourseDetails details, Long ownerId, Instant createdAt) {
    public Draft {
      Checks.notNull(code, LearningContentMessages.Fields.CODE);
      Checks.notNull(details, LearningContentMessages.Fields.DETAILS);
      Checks.notNull(createdAt, LearningContentMessages.Fields.CREATED_AT);
    }

    public CourseStatus status() {
      return CourseStatus.DRAFT;
    }

    public long version() {
      return FIRST_VERSION;
    }

    public Instant updatedAt() {
      return createdAt;
    }
  }

  /**
   * Drafts and active courses can be edited; an archived one is frozen until it is activated again.
   */
  public Course edit(CourseDetails newDetails, Instant now) {
    require(status != CourseStatus.ARCHIVED, "An archived course cannot be edited");
    return new Course(
        id,
        code,
        newDetails,
        status,
        ownerId,
        version + 1,
        createdAt,
        now,
        activatedAt,
        archivedAt);
  }

  public Course activate(Instant now) {
    require(status != CourseStatus.ACTIVE, "The course is already active");
    return new Course(
        id,
        code,
        details,
        CourseStatus.ACTIVE,
        ownerId,
        version + 1,
        createdAt,
        now,
        activatedAt == null ? now : activatedAt,
        null);
  }

  /**
   * The platform archives instead of deleting: the row stays auditable and a cursor page never
   * shifts.
   */
  public Course archive(Instant now) {
    require(status != CourseStatus.ARCHIVED, "The course is already archived");
    return new Course(
        id,
        code,
        details,
        CourseStatus.ARCHIVED,
        ownerId,
        version + 1,
        createdAt,
        now,
        activatedAt,
        now);
  }

  /** False for everyone when the course has no owner or the caller has no user id. */
  public boolean isOwnedBy(final Long userId) {
    return ownerId != null && ownerId.equals(userId);
  }

  private static void require(boolean allowed, String message) {
    if (!allowed) {
      throw new ConflictException(CourseErrorCode.COURSE_INVALID_TRANSITION, message);
    }
  }
}
