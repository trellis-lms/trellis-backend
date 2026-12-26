package io.trellis.classroom.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code teaching_class_member} (ADR 0004). */
public interface TeachingClassMemberJpaRepository
    extends JpaRepository<TeachingClassMemberEntity, Long> {
  /**
   * Inserts nothing when the student already has an active row, including one another transaction
   * is committing: the partial unique index decides, so the caller never sees a 500.
   */
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO teaching_class_member (class_id, student_id, joined_at, joined_by_invite_id)
          VALUES (:classId, :studentId, :now, :inviteId)
          ON CONFLICT (class_id, student_id) WHERE removed_at IS NULL DO NOTHING
          """,
      nativeQuery = true)
  int insertIfAbsent(
      @Param("classId") Long classId,
      @Param("studentId") Long studentId,
      @Param("inviteId") Long inviteId,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE teaching_class_member SET removed_at = :now
           WHERE class_id = :classId AND student_id = :studentId AND removed_at IS NULL
          """,
      nativeQuery = true)
  int removeActive(
      @Param("classId") Long classId,
      @Param("studentId") Long studentId,
      @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT EXISTS (SELECT 1 FROM teaching_class_member m
                          WHERE m.class_id = :classId AND m.student_id = :studentId
                            AND m.removed_at IS NULL)
          """,
      nativeQuery = true)
  boolean isActiveMember(@Param("classId") Long classId, @Param("studentId") Long studentId);

  @Query(
      value =
          """
          SELECT m.id AS "memberId", m.student_id AS "studentId" FROM teaching_class_member m
           WHERE m.class_id = :classId AND m.removed_at IS NULL
          """,
      nativeQuery = true)
  List<Seat> activeSeatsOf(@Param("classId") Long classId);

  interface Seat {
    Long getMemberId();

    Long getStudentId();
  }

  @Query(
      value =
          """
          SELECT m.* FROM teaching_class_member m
           WHERE m.class_id = ANY(CAST(:classIds AS bigint[])) AND m.removed_at IS NULL
           ORDER BY m.class_id, m.id
          """,
      nativeQuery = true)
  List<TeachingClassMemberEntity> activeOfClasses(@Param("classIds") Long[] classIds);

  @Query(
      value =
          """
          SELECT m.* FROM teaching_class_member m
           WHERE m.student_id = ANY(CAST(:studentIds AS bigint[])) AND m.removed_at IS NULL
           ORDER BY m.student_id, m.id
          """,
      nativeQuery = true)
  List<TeachingClassMemberEntity> activeOfStudents(@Param("studentIds") Long[] studentIds);

  /** The student's active classes, latest joined first, with their active member counts. */
  @Query(
      value =
          """
          SELECT c.id AS "classId", c.name AS "name", c.description AS "description",
                 c.owner_id AS "ownerId", c.archived_at IS NOT NULL AS "archived",
                 m.joined_at AS "joinedAt",
                 (SELECT count(*) FROM teaching_class_member o
                   WHERE o.class_id = c.id AND o.removed_at IS NULL) AS "studentCount"
            FROM teaching_class_member m
            JOIN teaching_class c ON c.id = m.class_id
           WHERE m.student_id = :studentId AND m.removed_at IS NULL
             AND (CAST(:classId AS bigint) IS NULL OR c.id = :classId)
           ORDER BY m.id DESC
          """,
      nativeQuery = true)
  List<MyClassRow> classesOf(@Param("studentId") Long studentId, @Param("classId") Long classId);

  interface MyClassRow {
    Long getClassId();

    String getName();

    String getDescription();

    Long getOwnerId();

    Boolean getArchived();

    Instant getJoinedAt();

    Long getStudentCount();
  }

  @Query(
      value =
          """
          SELECT m.class_id AS "classId", bool_or(m.removed_at IS NULL) AS "active"
            FROM teaching_class_member m
           WHERE m.student_id = :studentId
           GROUP BY m.class_id
          """,
      nativeQuery = true)
  List<PlaceRow> placesOf(@Param("studentId") Long studentId);

  interface PlaceRow {
    Long getClassId();

    boolean getActive();
  }
}
