package io.trellis.assessment.infrastructure.persistence.gradebook;

import io.trellis.assessment.infrastructure.persistence.round.ExamRoundEntity;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Native SQL over the rounds of one teacher (ADR 0004). */
public interface GradebookJpaRepository extends Repository<ExamRoundEntity, Long> {
  String CLASS_SOURCE = "CLASS";
  String GUEST_SOURCE = "GUEST";

  @Query(
      value =
          """
          SELECT 'CLASS' AS "source", c.class_id AS "id"
            FROM exam_round r
            JOIN exam_round_class c ON c.round_id = r.id
           WHERE r.owner_id = :ownerId AND r.state NOT IN ('DRAFT', 'CANCELLED')
             AND r.audience = 'CLASSES'
          UNION
          SELECT CASE WHEN p.guest_id IS NULL THEN 'STUDENT' ELSE 'GUEST' END,
                 COALESCE(p.student_id, p.guest_id)
            FROM exam_round r
            JOIN exam_round_participant p ON p.round_id = r.id
           WHERE r.owner_id = :ownerId AND r.state NOT IN ('DRAFT', 'CANCELLED')
             AND (r.audience = 'CLASSES' OR p.entry = 'LINK')
          UNION
          SELECT 'STUDENT', s.student_id
            FROM exam_round r
            JOIN exam_round_student s ON s.round_id = r.id
           WHERE r.owner_id = :ownerId AND r.state NOT IN ('DRAFT', 'CANCELLED')
             AND r.audience = 'STUDENTS'
          """,
      nativeQuery = true)
  List<CandidateRow> candidatesOf(@Param("ownerId") Long ownerId);

  interface CandidateRow {
    String getSource();

    Long getId();
  }
}
