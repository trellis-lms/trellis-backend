package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_assignment_progress} (ADR 0004). */
public interface VideoAssignmentProgressJpaRepository
    extends JpaRepository<VideoAssignmentProgressEntity, Long> {

  @Query(
      value =
          """
          SELECT p.id, p.assignment_id, p.student_id, p.completed_at, p.created_at, p.updated_at
            FROM video_assignment_progress p
           WHERE p.assignment_id = ANY(:assignmentIds)
          """,
      nativeQuery = true)
  List<VideoAssignmentProgressEntity> findOfAssignments(
      @Param("assignmentIds") Long[] assignmentIds);

  @Query(
      value =
          """
          SELECT p.id, p.assignment_id, p.student_id, p.completed_at, p.created_at, p.updated_at
            FROM video_assignment_progress p
           WHERE p.student_id = :studentId AND p.assignment_id = ANY(:assignmentIds)
          """,
      nativeQuery = true)
  List<VideoAssignmentProgressEntity> findOfStudentAmong(
      @Param("studentId") long studentId, @Param("assignmentIds") Long[] assignmentIds);

  @Query(
      value =
          """
          SELECT p.id, p.assignment_id, p.student_id, p.completed_at, p.created_at, p.updated_at
            FROM video_assignment_progress p
           WHERE p.assignment_id = :assignmentId AND p.student_id = :studentId
          """,
      nativeQuery = true)
  Optional<VideoAssignmentProgressEntity> findOfStudent(
      @Param("assignmentId") long assignmentId, @Param("studentId") long studentId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_assignment_progress
                 (assignment_id, student_id, created_at, updated_at)
          VALUES (:assignmentId, :studentId, :now, :now)
          ON CONFLICT (assignment_id, student_id) DO NOTHING
          """,
      nativeQuery = true)
  int start(
      @Param("assignmentId") long assignmentId,
      @Param("studentId") long studentId,
      @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT p.id, p.assignment_id, p.student_id, p.completed_at, p.created_at, p.updated_at
            FROM video_assignment_progress p
           WHERE p.assignment_id = :assignmentId AND p.student_id = :studentId
             FOR UPDATE
          """,
      nativeQuery = true)
  VideoAssignmentProgressEntity lockOfStudent(
      @Param("assignmentId") long assignmentId, @Param("studentId") long studentId);

  /** A completion date already there is never replaced. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_assignment_progress
             SET completed_at = COALESCE(completed_at, :completedAt),
                 updated_at = :now
           WHERE assignment_id = :assignmentId AND student_id = :studentId
          """,
      nativeQuery = true)
  int complete(
      @Param("assignmentId") long assignmentId,
      @Param("studentId") long studentId,
      @Param("completedAt") Instant completedAt,
      @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT CAST(p.saved_word_ids AS text)
            FROM video_assignment_progress p
           WHERE p.assignment_id = :assignmentId AND p.student_id = :studentId
          """,
      nativeQuery = true)
  Optional<String> findSavedWords(
      @Param("assignmentId") long assignmentId, @Param("studentId") long studentId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_assignment_progress
             SET saved_word_ids = CAST(:wordIds AS jsonb), updated_at = :now
           WHERE assignment_id = :assignmentId AND student_id = :studentId
          """,
      nativeQuery = true)
  int saveWords(
      @Param("assignmentId") long assignmentId,
      @Param("studentId") long studentId,
      @Param("wordIds") String wordIds,
      @Param("now") Instant now);
}
