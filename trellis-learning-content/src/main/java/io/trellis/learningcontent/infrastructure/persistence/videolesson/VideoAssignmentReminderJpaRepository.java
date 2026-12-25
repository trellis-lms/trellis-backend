package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_assignment_reminder} (ADR 0004). */
public interface VideoAssignmentReminderJpaRepository
    extends JpaRepository<VideoAssignmentReminderEntity, Long> {

  @Query(
      value =
          """
          SELECT r.* FROM video_assignment_reminder r
           WHERE r.assignment_id = :assignmentId
           ORDER BY r.id
          """,
      nativeQuery = true)
  List<VideoAssignmentReminderEntity> findOfAssignment(@Param("assignmentId") long assignmentId);
}
