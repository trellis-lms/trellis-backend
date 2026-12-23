package io.trellis.assessment.infrastructure.persistence.questionset;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code question_set_revision}: rows are only inserted and read. */
public interface QuestionSetRevisionJpaRepository
    extends JpaRepository<QuestionSetRevisionEntity, Long> {
  @Query(
      value =
          """
          SELECT r.* FROM question_set_revision r
           WHERE r.question_set_id = :questionSetId AND r.number = :number
          """,
      nativeQuery = true)
  Optional<QuestionSetRevisionEntity> findByNumber(
      @Param("questionSetId") Long questionSetId, @Param("number") int number);

  @Query(
      value =
          """
          SELECT r.* FROM question_set_revision r
           WHERE r.question_set_id = :questionSetId
           ORDER BY r.number DESC
           LIMIT :limit
          """,
      nativeQuery = true)
  List<QuestionSetRevisionEntity> findNewest(
      @Param("questionSetId") Long questionSetId, @Param("limit") int limit);

  @Query(
      value =
          """
          SELECT r.* FROM question_set_revision r
            JOIN question_set s ON s.id = r.question_set_id AND s.latest_revision = r.number
           WHERE s.id = ANY(CAST(:questionSetIds AS bigint[]))
          """,
      nativeQuery = true)
  List<QuestionSetRevisionEntity> findLatestOf(@Param("questionSetIds") Long[] questionSetIds);
}
