package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_assignment_class} (ADR 0004). */
public interface VideoAssignmentClassJpaRepository
    extends JpaRepository<VideoAssignmentClassEntity, Long> {

  @Query(
      value =
          """
          SELECT DISTINCT c.class_id
            FROM video_assignment a
            JOIN video_assignment_class c ON c.assignment_id = a.id
           WHERE a.owner_id = :ownerId AND a.cancelled_at IS NULL
          """,
      nativeQuery = true)
  List<Long> findClassIdsOfOwner(@Param("ownerId") long ownerId);

  @Query(
      value =
          """
          SELECT c.*
            FROM video_assignment_class c
           WHERE c.assignment_id = ANY(:assignmentIds)
           ORDER BY c.id
          """,
      nativeQuery = true)
  List<VideoAssignmentClassEntity> findOfAssignments(@Param("assignmentIds") Long[] assignmentIds);
}
