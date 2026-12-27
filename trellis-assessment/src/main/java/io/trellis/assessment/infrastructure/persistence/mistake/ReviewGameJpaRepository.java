package io.trellis.assessment.infrastructure.persistence.mistake;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code review_game_best} and the released questions behind a game (ADR 0004). */
public interface ReviewGameJpaRepository extends JpaRepository<ReviewGameBestEntity, Long> {
  /**
   * One row per round: of the papers with a question to play, the one handed in last, so an older
   * one stands in when the newest shows nothing. A game asks no matching or ordering question.
   * Search ignores accents, as the public video search does.
   */
  String DECKS =
      MistakeSql.SEEN
          + """
          , paper AS (
            SELECT p.round_id, s.attempt_id, a.handed_in_at,
                   count(*) AS questions,
                   count(*) FILTER (WHERE NOT s.correct) AS missed,
                   count(*) FILTER (WHERE i.kind <> 'MULTIPLE') AS raceable,
                   bool_or(p.partial) AS partial
              FROM seen s
              JOIN mistake_item i ON i.id = s.item_id
              JOIN mistake_paper p ON p.attempt_id = s.attempt_id
              JOIN exam_attempt a ON a.id = s.attempt_id
             WHERE i.kind NOT IN ('MATCHING', 'ORDERING')
             GROUP BY p.round_id, s.attempt_id, a.handed_in_at),
          deck AS (
            SELECT DISTINCT ON (round_id) * FROM paper
             ORDER BY round_id, handed_in_at DESC, attempt_id DESC),
          listed AS (
            SELECT d.*, b.best_score
              FROM deck d
              JOIN exam_round r ON r.id = d.round_id
              LEFT JOIN review_game_best b
                     ON b.learner_id = :learnerId AND b.round_id = d.round_id
             WHERE (CAST(:pattern AS varchar) IS NULL OR unaccent(r.name) ILIKE unaccent(CAST(:pattern AS varchar)))
               AND (CAST(:roundId AS bigint) IS NULL OR d.round_id = CAST(:roundId AS bigint)))
          """;

  @Query(
      value =
          DECKS
              + """
              SELECT l.round_id AS "roundId", l.attempt_id AS "attemptId",
                     l.questions AS "questions", l.missed AS "missed",
                     l.raceable AS "raceable", l.partial AS "partial",
                     l.best_score AS "bestScore"
                FROM listed l
               ORDER BY l.round_id DESC
               LIMIT :size OFFSET :skip
              """,
      nativeQuery = true)
  List<DeckProjection> decks(
      @Param("learnerId") Long learnerId,
      @Param("now") Instant now,
      @Param("pattern") String pattern,
      @Param("roundId") Long roundId,
      @Param("skip") long skip,
      @Param("size") int size);

  @Query(value = DECKS + "SELECT count(*) FROM listed", nativeQuery = true)
  long countDecks(
      @Param("learnerId") Long learnerId,
      @Param("now") Instant now,
      @Param("pattern") String pattern,
      @Param("roundId") Long roundId);

  @Query(
      value =
          MistakeSql.SEEN
              + """
              SELECT i.question_revision_id AS "questionRevisionId", i.kind AS "kind",
                     s.correct AS "correct", s.explanations_from AS "explanationsFrom"
                FROM seen s
                JOIN mistake_item i ON i.id = s.item_id
               WHERE s.attempt_id = :attemptId AND i.kind NOT IN ('MATCHING', 'ORDERING')
              """,
      nativeQuery = true)
  List<PlayableProjection> playable(
      @Param("learnerId") Long learnerId,
      @Param("now") Instant now,
      @Param("attemptId") Long attemptId);

  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO review_game_best (learner_id, round_id, best_score, updated_at)
          VALUES (:learnerId, :roundId, :score, :at)
          ON CONFLICT (learner_id, round_id) DO UPDATE
             SET best_score = EXCLUDED.best_score, updated_at = EXCLUDED.updated_at
           WHERE review_game_best.best_score < EXCLUDED.best_score
          """,
      nativeQuery = true)
  void keepBest(
      @Param("learnerId") Long learnerId,
      @Param("roundId") Long roundId,
      @Param("score") int score,
      @Param("at") Instant at);

  @Query(
      value =
          """
          SELECT b.best_score FROM review_game_best b
           WHERE b.learner_id = :learnerId AND b.round_id = :roundId
          """,
      nativeQuery = true)
  int bestOf(@Param("learnerId") Long learnerId, @Param("roundId") Long roundId);

  interface DeckProjection {
    Long getRoundId();

    Long getAttemptId();

    int getQuestions();

    int getMissed();

    int getRaceable();

    boolean getPartial();

    Integer getBestScore();
  }

  interface PlayableProjection {
    Long getQuestionRevisionId();

    String getKind();

    boolean getCorrect();

    Instant getExplanationsFrom();
  }
}
