package io.trellis.assessment.infrastructure.persistence.question;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code question} (ADR 0004). */
public interface QuestionJpaRepository extends JpaRepository<QuestionEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE question
             SET bank_id = :bankId,
                 current_revision = :revision,
                 updated_at = :updatedAt
           WHERE id = :id
             AND current_revision = :expectedRevision
          """,
      nativeQuery = true)
  int updateIfRevisionMatches(
      @Param("id") Long id,
      @Param("bankId") Long bankId,
      @Param("revision") int revision,
      @Param("updatedAt") Instant updatedAt,
      @Param("expectedRevision") int expectedRevision);
}
