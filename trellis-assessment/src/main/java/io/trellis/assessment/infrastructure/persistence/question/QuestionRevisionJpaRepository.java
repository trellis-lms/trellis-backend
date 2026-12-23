package io.trellis.assessment.infrastructure.persistence.question;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code question_revision}: rows are only inserted and read. */
public interface QuestionRevisionJpaRepository extends JpaRepository<QuestionRevisionEntity, Long> {
  @Query(
      value =
          """
          SELECT r.* FROM question_revision r
           WHERE r.question_id = :questionId AND r.number = :number
          """,
      nativeQuery = true)
  Optional<QuestionRevisionEntity> findByQuestionAndNumber(
      @Param("questionId") Long questionId, @Param("number") int number);

  @Query(
      value =
          """
          SELECT r.* FROM question_revision r
           WHERE r.question_id = :questionId
           ORDER BY r.number DESC
           LIMIT :limit
          """,
      nativeQuery = true)
  List<QuestionRevisionEntity> findNewestOf(
      @Param("questionId") Long questionId, @Param("limit") int limit);

  @Query(
      value =
          """
          SELECT r.* FROM question_revision r
            JOIN question q ON q.id = r.question_id AND q.current_revision = r.number
           WHERE q.id = ANY(CAST(:questionIds AS bigint[]))
          """,
      nativeQuery = true)
  List<QuestionRevisionEntity> findCurrentOf(@Param("questionIds") Long[] questionIds);
}
