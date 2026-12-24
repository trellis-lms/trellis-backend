package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
