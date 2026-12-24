package io.trellis.learningcontent.infrastructure.persistence.review;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code review_card} (ADR 0004). Every statement is scoped to the learner. */
public interface ReviewCardJpaRepository extends JpaRepository<ReviewCardEntity, Long> {

  @Query(
      value = "SELECT c.* FROM review_card c WHERE c.id = :id AND c.learner_id = :learnerId",
      nativeQuery = true)
  Optional<ReviewCardEntity> findOwned(@Param("id") long id, @Param("learnerId") long learnerId);

  @Query(
      value =
          """
          SELECT c.* FROM review_card c
           WHERE c.id = :id AND c.learner_id = :learnerId
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<ReviewCardEntity> lockOwned(@Param("id") long id, @Param("learnerId") long learnerId);

  @Query(
      value =
          """
          SELECT c.* FROM review_card c
           WHERE c.id IN (:ids) AND c.learner_id = :learnerId
           ORDER BY c.id
             FOR UPDATE
          """,
      nativeQuery = true)
  List<ReviewCardEntity> lockOwnedAll(
      @Param("ids") Collection<Long> ids, @Param("learnerId") long learnerId);

  /** Served by {@code uq_review_card_word}. */
  @Query(
      value =
          """
          SELECT c.* FROM review_card c
           WHERE c.learner_id = :learnerId AND c.card_type = 'WORD'
             AND c.language = :language AND c.card_key = :lemma
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<ReviewCardEntity> lockWord(
      @Param("learnerId") long learnerId,
      @Param("language") String language,
      @Param("lemma") String lemma);

  /** Served by {@code uq_review_card_sentence}: the md5 is what the index holds. */
  @Query(
      value =
          """
          SELECT c.* FROM review_card c
           WHERE c.learner_id = :learnerId AND c.card_type = 'SENTENCE'
             AND c.youtube_video_id = :videoId AND md5(c.card_key) = md5(:sentenceKey)
             AND c.card_key = :sentenceKey
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<ReviewCardEntity> lockSentence(
      @Param("learnerId") long learnerId,
      @Param("videoId") String videoId,
      @Param("sentenceKey") String sentenceKey);

  /**
   * One statement, so two first saves of one word (or one sentence) race on the unique index and
   * exactly one row lands; the loser gets no id back and reads the winner.
   */
  @Query(
      value =
          """
          INSERT INTO review_card
                 (learner_id, card_type, language, card_key, surface, meaning, note,
                  part_of_speech, pronunciation, search_text, topic, topic_choice, deck_kind,
                  youtube_video_id, transcript_id, segment_start_ms, segment_end_ms, video_title,
                  spoken_in_video, state, suspended_at, buried_until, due_at, stability,
                  difficulty, reps, lapses, learning_step, scheduled_days, last_reviewed_at,
                  created_at, updated_at, version)
          VALUES (:learnerId, :cardType, :language, :cardKey, :surface, :meaning, :note,
                  :partOfSpeech, CAST(:pronunciation AS jsonb), :searchText, :topic, :topicChoice,
                  :deckKind, :videoId, :transcriptId, :startMs, :endMs, :videoTitle,
                  :spokenInVideo, :state, NULL, NULL, :dueAt, :stability,
                  :difficulty, :reps, :lapses, :learningStep, :scheduledDays, :lastReviewedAt,
                  :now, :now, :version)
          ON CONFLICT DO NOTHING
          RETURNING id
          """,
      nativeQuery = true)
  List<Long> insertIfAbsent(
      @Param("learnerId") long learnerId,
      @Param("cardType") String cardType,
      @Param("language") String language,
      @Param("cardKey") String cardKey,
      @Param("surface") String surface,
      @Param("meaning") String meaning,
      @Param("note") String note,
      @Param("partOfSpeech") String partOfSpeech,
      @Param("pronunciation") String pronunciation,
      @Param("searchText") String searchText,
      @Param("topic") String topic,
      @Param("topicChoice") String topicChoice,
      @Param("deckKind") String deckKind,
      @Param("videoId") String videoId,
      @Param("transcriptId") Long transcriptId,
      @Param("startMs") Long startMs,
      @Param("endMs") Long endMs,
      @Param("videoTitle") String videoTitle,
      @Param("spokenInVideo") Boolean spokenInVideo,
      @Param("state") String state,
      @Param("dueAt") Instant dueAt,
      @Param("stability") double stability,
      @Param("difficulty") double difficulty,
      @Param("reps") int reps,
      @Param("lapses") int lapses,
      @Param("learningStep") int learningStep,
      @Param("scheduledDays") int scheduledDays,
      @Param("lastReviewedAt") Instant lastReviewedAt,
      @Param("now") Instant now,
      @Param("version") long version);

  /** Everything a card change may touch; the key, type and video never change. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE review_card
             SET surface = :surface,
                 meaning = :meaning,
                 note = :note,
                 search_text = :searchText,
                 topic = :topic,
                 topic_choice = :topicChoice,
                 state = :state,
                 suspended_at = :suspendedAt,
                 buried_until = :buriedUntil,
                 due_at = :dueAt,
                 stability = :stability,
                 difficulty = :difficulty,
                 reps = :reps,
                 lapses = :lapses,
                 learning_step = :learningStep,
                 scheduled_days = :scheduledDays,
                 last_reviewed_at = :lastReviewedAt,
                 updated_at = :updatedAt,
                 version = :version
           WHERE id = :id AND learner_id = :learnerId AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") long id,
      @Param("learnerId") long learnerId,
      @Param("surface") String surface,
      @Param("meaning") String meaning,
      @Param("note") String note,
      @Param("searchText") String searchText,
      @Param("topic") String topic,
      @Param("topicChoice") String topicChoice,
      @Param("state") String state,
      @Param("suspendedAt") Instant suspendedAt,
      @Param("buriedUntil") Instant buriedUntil,
      @Param("dueAt") Instant dueAt,
      @Param("stability") double stability,
      @Param("difficulty") double difficulty,
      @Param("reps") int reps,
      @Param("lapses") int lapses,
      @Param("learningStep") int learningStep,
      @Param("scheduledDays") int scheduledDays,
      @Param("lastReviewedAt") Instant lastReviewedAt,
      @Param("updatedAt") Instant updatedAt,
      @Param("version") long version,
      @Param("expectedVersion") long expectedVersion);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "DELETE FROM review_card WHERE id = :id AND learner_id = :learnerId",
      nativeQuery = true)
  int deleteOwned(@Param("id") long id, @Param("learnerId") long learnerId);
}
