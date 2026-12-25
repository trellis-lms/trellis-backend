package io.trellis.assessment.infrastructure.persistence.livechallenge;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code live_challenge_question} (ADR 0004). */
public interface LiveChallengeQuestionJpaRepository
    extends JpaRepository<LiveChallengeQuestionEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO live_challenge_question
                 (challenge_id, position, question_revision_id, voided)
          SELECT :challengeId, q.position, q.question_revision_id, FALSE
            FROM unnest(CAST(:revisionIds AS bigint[])) WITH ORDINALITY
                 AS q(question_revision_id, position)
          """,
      nativeQuery = true)
  void insertAll(@Param("challengeId") Long challengeId, @Param("revisionIds") Long[] revisionIds);

  @Query(
      value =
          """
          SELECT q.* FROM live_challenge_question q
           WHERE q.challenge_id = :challengeId ORDER BY q.position
          """,
      nativeQuery = true)
  List<LiveChallengeQuestionEntity> ofChallenge(@Param("challengeId") Long challengeId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge_question q SET opened_at = :openedAt, closes_at = :closesAt
           WHERE q.challenge_id = :challengeId AND q.position = :position
             AND EXISTS (SELECT 1 FROM live_challenge c
                          WHERE c.id = q.challenge_id AND c.epoch = :epoch)
          """,
      nativeQuery = true)
  int open(
      @Param("challengeId") Long challengeId,
      @Param("epoch") long epoch,
      @Param("position") int position,
      @Param("openedAt") Instant openedAt,
      @Param("closesAt") Instant closesAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge_question q SET closed_at = :now, voided = :voided
           WHERE q.challenge_id = :challengeId AND q.position = :position AND q.closed_at IS NULL
             AND EXISTS (SELECT 1 FROM live_challenge c
                          WHERE c.id = q.challenge_id AND c.epoch = :epoch)
          """,
      nativeQuery = true)
  int close(
      @Param("challengeId") Long challengeId,
      @Param("epoch") long epoch,
      @Param("position") int position,
      @Param("voided") boolean voided,
      @Param("now") Instant now);

  /** For rooms ended from the database: a question left open counts for nobody. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE live_challenge_question q SET closed_at = :now, voided = TRUE
           WHERE q.challenge_id = ANY(CAST(:challengeIds AS bigint[]))
             AND q.opened_at IS NOT NULL AND q.closed_at IS NULL
             AND EXISTS (SELECT 1 FROM live_challenge c
                          WHERE c.id = q.challenge_id
                            AND c.phase IN ('FINISHED', 'CANCELLED'))
          """,
      nativeQuery = true)
  void voidOpen(@Param("challengeIds") Long[] challengeIds, @Param("now") Instant now);

  /**
   * Whether a player may see a picture used by one of the given question revisions: a prompt from
   * the reveal before it, options once their question is prepared, an explanation once revealed.
   */
  @Query(
      value =
          """
          SELECT EXISTS (
            SELECT 1
              FROM live_challenge_player p
              JOIN live_challenge c ON c.id = p.challenge_id
              JOIN live_challenge_question q ON q.challenge_id = c.id
             WHERE p.student_id = :studentId
               AND (p.removed_at IS NULL OR c.phase = 'FINISHED')
               AND ((q.question_revision_id = ANY(CAST(:prompts AS bigint[]))
                     AND (q.closed_at IS NOT NULL
                          OR (c.phase NOT IN ('LOBBY', 'FINISHED', 'CANCELLED')
                              AND q.position <= c.position
                                  + CASE WHEN c.phase = 'REVEAL' THEN 1 ELSE 0 END)))
                 OR (q.question_revision_id = ANY(CAST(:choices AS bigint[]))
                     AND (q.closed_at IS NOT NULL
                          OR (c.phase NOT IN ('LOBBY', 'FINISHED', 'CANCELLED')
                              AND q.position <= c.position)))
                 OR (q.question_revision_id = ANY(CAST(:explanations AS bigint[]))
                     AND q.closed_at IS NOT NULL AND NOT q.voided)))
          """,
      nativeQuery = true)
  boolean playerMaySee(
      @Param("studentId") Long studentId,
      @Param("prompts") Long[] prompts,
      @Param("choices") Long[] choices,
      @Param("explanations") Long[] explanations);
}
