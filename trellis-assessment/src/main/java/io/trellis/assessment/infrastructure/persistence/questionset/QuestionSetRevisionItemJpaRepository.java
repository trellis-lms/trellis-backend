package io.trellis.assessment.infrastructure.persistence.questionset;

import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code question_set_revision_item}: rows are only inserted and read. */
public interface QuestionSetRevisionItemJpaRepository
    extends JpaRepository<QuestionSetRevisionItemEntity, Long> {
  @Query(
      value =
          """
          SELECT i.* FROM question_set_revision_item i
           WHERE i.revision_id = :revisionId
           ORDER BY i.section_position, i.position
          """,
      nativeQuery = true)
  List<QuestionSetRevisionItemEntity> findByRevision(@Param("revisionId") Long revisionId);

  @Query(
      value =
          """
          SELECT DISTINCT i.question_id FROM question_set_revision_item i
           WHERE i.question_id = ANY(CAST(:questionIds AS bigint[]))
          """,
      nativeQuery = true)
  Set<Long> findUsedAmong(@Param("questionIds") Long[] questionIds);
}
