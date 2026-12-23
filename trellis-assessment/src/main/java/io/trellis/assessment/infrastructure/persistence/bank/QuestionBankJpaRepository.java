package io.trellis.assessment.infrastructure.persistence.bank;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code question_bank} (ADR 0004). */
public interface QuestionBankJpaRepository extends JpaRepository<QuestionBankEntity, Long> {
  @Query(
      value = "SELECT b.* FROM question_bank b WHERE b.owner_id = :ownerId ORDER BY b.id",
      nativeQuery = true)
  List<QuestionBankEntity> findAllOwnedBy(@Param("ownerId") Long ownerId);

  @Query(
      value =
          """
          SELECT b.* FROM question_bank b
           WHERE b.owner_id = :ownerId AND b.archived_at IS NULL
           ORDER BY b.is_default DESC, b.id
           LIMIT 1
          """,
      nativeQuery = true)
  Optional<QuestionBankEntity> findFallback(@Param("ownerId") Long ownerId);

  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO question_bank (owner_id, name, is_default, version, created_at, updated_at)
          VALUES (:ownerId, :name, TRUE, 1, :now, :now)
          ON CONFLICT (owner_id) WHERE is_default AND archived_at IS NULL DO NOTHING
          """,
      nativeQuery = true)
  int insertDefaultIfAbsent(
      @Param("ownerId") Long ownerId, @Param("name") String name, @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE question_bank
             SET name = :name,
                 subject = :subject,
                 archived_at = :archivedAt,
                 version = :version,
                 updated_at = :updatedAt
           WHERE id = :id
             AND version = :version - 1
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") Long id,
      @Param("name") String name,
      @Param("subject") String subject,
      @Param("archivedAt") Instant archivedAt,
      @Param("version") long version,
      @Param("updatedAt") Instant updatedAt);

  @Query(
      value =
          """
          SELECT q.bank_id AS "bankId", count(*) AS "questionCount"
            FROM question q
           WHERE q.owner_id = :ownerId
           GROUP BY q.bank_id
          """,
      nativeQuery = true)
  List<BankQuestionCount> countQuestionsByBank(@Param("ownerId") Long ownerId);

  interface BankQuestionCount {
    Long getBankId();

    Long getQuestionCount();
  }
}
