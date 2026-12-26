package io.trellis.assessment.infrastructure.persistence.questionset;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code question_set_share} (ADR 0004). */
public interface QuestionSetShareJpaRepository extends JpaRepository<QuestionSetShareEntity, Long> {
  String SHARED_WITH =
      """
        FROM question_set_share sh
        JOIN question_set s ON s.id = sh.question_set_id
        JOIN question_set_revision v
          ON v.question_set_id = s.id AND v.number = s.latest_revision
       WHERE sh.user_id = :userId
         AND (CAST(:search AS text) IS NULL
              OR (v.title || ' ' || COALESCE(v.subject, ''))
                 ILIKE CAST(:search AS text) ESCAPE '\\')
         AND (CAST(:subject AS text) IS NULL OR v.subject = CAST(:subject AS text))
      """;

  interface SharedRow {
    Long getQuestionSetId();

    Long getOwnerId();

    String getTitle();

    String getSubject();

    int getQuestionCount();

    BigDecimal getTotalPoints();

    Instant getSharedAt();

    Instant getUpdatedAt();
  }

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO question_set_share (question_set_id, user_id, created_at)
          VALUES (:questionSetId, :userId, :createdAt)
          ON CONFLICT (question_set_id, user_id) DO NOTHING
          """,
      nativeQuery = true)
  void insertIfAbsent(
      @Param("questionSetId") Long questionSetId,
      @Param("userId") Long userId,
      @Param("createdAt") Instant createdAt);

  @Query(
      value =
          """
          SELECT sh.* FROM question_set_share sh
           WHERE sh.question_set_id = :questionSetId AND sh.user_id = :userId
          """,
      nativeQuery = true)
  Optional<QuestionSetShareEntity> findByUser(
      @Param("questionSetId") Long questionSetId, @Param("userId") Long userId);

  @Query(
      value =
          """
          SELECT sh.* FROM question_set_share sh
           WHERE sh.question_set_id = :questionSetId AND sh.id = :id
          """,
      nativeQuery = true)
  Optional<QuestionSetShareEntity> findOfSet(
      @Param("questionSetId") Long questionSetId, @Param("id") Long id);

  @Query(
      value =
          """
          SELECT sh.* FROM question_set_share sh
           WHERE sh.question_set_id = :questionSetId
           ORDER BY sh.id
          """,
      nativeQuery = true)
  List<QuestionSetShareEntity> findOfSet(@Param("questionSetId") Long questionSetId);

  @Query(
      value = "SELECT count(*) FROM question_set_share WHERE question_set_id = :questionSetId",
      nativeQuery = true)
  int countOfSet(@Param("questionSetId") Long questionSetId);

  @Query(
      value =
          """
          SELECT s.id AS "questionSetId", s.owner_id AS "ownerId", v.title AS "title",
                 v.subject AS "subject", v.question_count AS "questionCount",
                 v.total_points AS "totalPoints", sh.created_at AS "sharedAt",
                 s.updated_at AS "updatedAt"
          """
              + SHARED_WITH
              + " ORDER BY sh.id DESC LIMIT :size OFFSET :offset",
      nativeQuery = true)
  List<SharedRow> sharedWith(
      @Param("userId") Long userId,
      @Param("search") String search,
      @Param("subject") String subject,
      @Param("size") int size,
      @Param("offset") long offset);

  @Query(value = "SELECT count(*) " + SHARED_WITH, nativeQuery = true)
  long countSharedWith(
      @Param("userId") Long userId,
      @Param("search") String search,
      @Param("subject") String subject);

  @Query(
      value =
          """
          SELECT DISTINCT v.subject
            FROM question_set_share sh
            JOIN question_set s ON s.id = sh.question_set_id
            JOIN question_set_revision v
              ON v.question_set_id = s.id AND v.number = s.latest_revision
           WHERE sh.user_id = :userId AND v.subject IS NOT NULL
           ORDER BY v.subject
          """,
      nativeQuery = true)
  List<String> subjectsSharedWith(@Param("userId") Long userId);

  @Query(
      value =
          """
          SELECT EXISTS (
            SELECT 1
              FROM question_set_share sh
              JOIN question_set s ON s.id = sh.question_set_id
              JOIN question_set_revision v
                ON v.question_set_id = s.id AND v.number = s.latest_revision
              JOIN question_set_revision_item i ON i.revision_id = v.id
             WHERE sh.user_id = :userId
               AND i.question_revision_id = ANY(CAST(:questionRevisionIds AS bigint[])))
          """,
      nativeQuery = true)
  boolean sharesQuestion(
      @Param("userId") Long userId, @Param("questionRevisionIds") Long[] questionRevisionIds);
}
