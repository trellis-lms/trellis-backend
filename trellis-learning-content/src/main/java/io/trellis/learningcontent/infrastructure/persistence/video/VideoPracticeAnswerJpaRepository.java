package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_practice_answer} (ADR 0004). */
public interface VideoPracticeAnswerJpaRepository
    extends JpaRepository<VideoPracticeAnswerEntity, Long> {

  /**
   * Appends an answer, or returns null for a client id the learner already used; {@code ON
   * CONFLICT} is why this is not {@code save}.
   */
  @Query(
      value =
          """
          INSERT INTO video_practice_answer
                 (learner_id, youtube_video_id, transcript_id, language, exercise_kind,
                  segment_start_ms, segment_end_ms, sentence, correct_count, total_count,
                  score, answered_at, study_date, outcome, self_rating, context, sentence_key,
                  client_answer_id, typed_text, grader_version, review_card_id)
          VALUES (:learnerId, :videoId, :transcriptId, :language, :kind,
                  :startMs, :endMs, :sentence, :correctCount, :totalCount,
                  :score, :answeredAt, :studyDate, :outcome, :selfRating, :context, :sentenceKey,
                  :clientAnswerId, :typedText, :graderVersion, :reviewCardId)
          ON CONFLICT (learner_id, client_answer_id) WHERE client_answer_id IS NOT NULL
          DO NOTHING
          RETURNING id
          """,
      nativeQuery = true)
  Long append(
      @Param("learnerId") long learnerId,
      @Param("videoId") String videoId,
      @Param("transcriptId") Long transcriptId,
      @Param("language") String language,
      @Param("kind") String kind,
      @Param("startMs") long startMs,
      @Param("endMs") long endMs,
      @Param("sentence") String sentence,
      @Param("correctCount") int correctCount,
      @Param("totalCount") int totalCount,
      @Param("score") int score,
      @Param("answeredAt") Instant answeredAt,
      @Param("studyDate") LocalDate studyDate,
      @Param("outcome") String outcome,
      @Param("selfRating") String selfRating,
      @Param("context") String context,
      @Param("sentenceKey") String sentenceKey,
      @Param("clientAnswerId") String clientAnswerId,
      @Param("typedText") String typedText,
      @Param("graderVersion") String graderVersion,
      @Param("reviewCardId") Long reviewCardId);

  /**
   * The outcome of the learner's newest exercise done for a review card since {@code since}, served
   * by {@code ix_video_practice_answer_review_card}.
   */
  @Query(
      value =
          """
          SELECT a.outcome
            FROM video_practice_answer a
           WHERE a.learner_id = :learnerId
             AND a.review_card_id = :cardId
             AND a.answered_at >= :since
           ORDER BY a.answered_at DESC, a.id DESC
           LIMIT 1
          """,
      nativeQuery = true)
  Optional<String> newestOutcomeForCard(
      @Param("learnerId") long learnerId,
      @Param("cardId") long cardId,
      @Param("since") Instant since);

  /**
   * The newest answers of one sentence of one video, newest first, served by {@code
   * ix_video_practice_answer_sentence}. Rows from before the outcome existed have no key and are
   * left out.
   */
  @Query(
      value =
          """
          SELECT a.*
            FROM video_practice_answer a
           WHERE a.learner_id = :learnerId
             AND a.youtube_video_id = :videoId
             AND md5(a.sentence_key) = md5(:sentenceKey)
             AND a.sentence_key = :sentenceKey
           ORDER BY a.answered_at DESC, a.id DESC
           LIMIT :limit
          """,
      nativeQuery = true)
  List<VideoPracticeAnswerEntity> newestOfSentence(
      @Param("learnerId") long learnerId,
      @Param("videoId") String videoId,
      @Param("sentenceKey") String sentenceKey,
      @Param("limit") int limit);

  /**
   * The newest answer of each (exercise kind, segment) of one video, for one learner. Served by
   * {@code ix_video_practice_answer_learner_video}; the {@code LIMIT} bounds the size of a video
   * practised in every segment and every kind.
   */
  @Query(
      value =
          """
          SELECT DISTINCT ON (a.exercise_kind, a.segment_start_ms) a.*
            FROM video_practice_answer a
           WHERE a.learner_id = :learnerId
             AND a.youtube_video_id = :videoId
           ORDER BY a.exercise_kind, a.segment_start_ms, a.answered_at DESC, a.id DESC
           LIMIT :limit
          """,
      nativeQuery = true)
  List<VideoPracticeAnswerEntity> latestPerSegment(
      @Param("learnerId") long learnerId,
      @Param("videoId") String videoId,
      @Param("limit") int limit);
}
