package io.trellis.assessment.infrastructure.persistence.questionset;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code question_set} (ADR 0004). */
public interface QuestionSetJpaRepository extends JpaRepository<QuestionSetEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE question_set
             SET bank_id = :bankId,
                 latest_revision = :revision,
                 updated_at = :updatedAt
           WHERE id = :id
             AND latest_revision = :expectedRevision
          """,
      nativeQuery = true)
  int updateIfRevisionMatches(
      @Param("id") Long id,
      @Param("bankId") Long bankId,
      @Param("revision") int revision,
      @Param("updatedAt") Instant updatedAt,
      @Param("expectedRevision") int expectedRevision);
}
