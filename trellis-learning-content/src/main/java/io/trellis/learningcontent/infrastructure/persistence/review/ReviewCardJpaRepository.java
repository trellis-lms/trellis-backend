package io.trellis.learningcontent.infrastructure.persistence.review;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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

  @Query(
      value = "SELECT c.id FROM review_card c WHERE c.learner_id = :learnerId AND c.id IN (:ids)",
      nativeQuery = true)
  List<Long> ownedIds(@Param("learnerId") long learnerId, @Param("ids") Collection<Long> ids);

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
  /**
   * One row of totals over a class. Cards come from {@code ix_review_card_learner_due}, answers
   * from {@code ix_review_log_learner_day}; {@code oldestStudyDate} only narrows that scan, the
   * window of each learner is its own {@code today}. Retention is the learner statistic of {@code
   * ReviewLogJpaRepository.retention}.
   */
  @Query(
      value =
          """
          WITH given AS (
            SELECT DISTINCT a.lesson_id
              FROM video_assignment_class ac
              JOIN video_assignment a ON a.id = ac.assignment_id
             WHERE ac.class_id = :classId AND a.opens_at <= :now AND a.cancelled_at IS NULL
          ), held AS (
            SELECT c.id, c.learner_id,
                   CAST((CAST(:now AS timestamptz) AT TIME ZONE
          """
              + StudyDaySql.LEARNER_ZONE
              + ")"
              + StudyDaySql.SHIFT
              + """
                        AS date) AS today,
                   (c.suspended_at IS NULL AND c.state <> 'NEW' AND c.due_at <= :now
                    AND (c.buried_until IS NULL OR c.buried_until <= :now)) AS due
              FROM video_learner v
              JOIN review_card c ON c.learner_id = v.id
             WHERE v.user_id = ANY(CAST(:studentIds AS bigint[]))
               AND c.deck_kind = 'LESSON'
               AND c.lesson_id IN (SELECT g.lesson_id FROM given g)
          ), per_learner AS (
            SELECT s.active, s.answers, s.known
              FROM (SELECT DISTINCT h.learner_id, h.today FROM held h) o
             CROSS JOIN LATERAL (
               SELECT bool_or(l.reviewed_at >= :activeSince) AS active,
                      count(*) FILTER (WHERE l.state_before = 'REVIEW'
                          AND l.study_date BETWEEN o.today - (:retentionDays - 1) AND o.today)
                          AS answers,
                      count(*) FILTER (WHERE l.state_before = 'REVIEW'
                          AND l.rating IN ('GOOD', 'EASY')
                          AND l.study_date BETWEEN o.today - (:retentionDays - 1) AND o.today)
                          AS known
                 FROM review_log l
                WHERE l.learner_id = o.learner_id AND l.study_date >= :oldestStudyDate
                  AND l.undone_at IS NULL AND l.card_id IN (SELECT h.id FROM held h)
             ) s
          )
          SELECT (SELECT count(DISTINCT h.learner_id) FROM held h) AS "students",
                 (SELECT count(*) FROM held h WHERE h.due) AS "cardsDue",
                 count(*) FILTER (WHERE p.active) AS "activeStudents",
                 count(*) FILTER (WHERE p.answers > 0) AS "reviewers",
                 round(avg(CAST(p.known AS numeric) / NULLIF(p.answers, 0)), 6) AS "retention"
            FROM per_learner p
          """,
      nativeQuery = true)
  ClassTotalsRow classTotals(
      @Param("classId") long classId,
      @Param("studentIds") Long[] studentIds,
      @Param("now") Instant now,
      @Param("activeSince") Instant activeSince,
      @Param("retentionDays") int retentionDays,
      @Param("oldestStudyDate") LocalDate oldestStudyDate);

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
                  spoken_in_video, lesson_id, lesson_title, state, suspended_at, buried_until, due_at,
                  stability,
                  difficulty, reps, lapses, learning_step, scheduled_days, last_reviewed_at,
                  created_at, updated_at, version)
          VALUES (:learnerId, :cardType, :language, :cardKey, :surface, :meaning, :note,
                  :partOfSpeech, CAST(:pronunciation AS jsonb), :searchText, :topic, :topicChoice,
                  :deckKind, :videoId, :transcriptId, :startMs, :endMs, :videoTitle,
                  :spokenInVideo, :lessonId, :lessonTitle, :state, NULL, NULL, :dueAt, :stability,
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
      @Param("lessonId") Long lessonId,
      @Param("lessonTitle") String lessonTitle,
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

  @Query(
      value =
          """
          SELECT r.id FROM video_transcript_reading r
           WHERE r.transcript_id = :transcriptId
             FOR SHARE
          """,
      nativeQuery = true)
  Optional<Long> shareLockReading(@Param("transcriptId") long transcriptId);

  /**
   * Segments and reading lines pair by position. Served by {@code ix_review_card_unread_sentence};
   * a null {@code cardId} means every such card of the transcript.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE review_card c
             SET pronunciation = l.line -> 'pieces'
            FROM video_transcript t
            JOIN video_transcript_reading r ON r.transcript_id = t.id
           CROSS JOIN LATERAL jsonb_array_elements(t.segments) WITH ORDINALITY AS s(segment, n)
            JOIN LATERAL jsonb_array_elements(r.lines) WITH ORDINALITY AS l(line, n) ON l.n = s.n
           WHERE t.id = :transcriptId
             AND c.transcript_id = :transcriptId
             AND c.card_type = 'SENTENCE'
             AND c.pronunciation = '[]'
             AND (CAST(:cardId AS bigint) IS NULL OR c.id = :cardId)
             AND CAST(s.segment ->> 'startMs' AS bigint) = c.segment_start_ms
             AND s.segment ->> 'text' = c.surface
          """,
      nativeQuery = true)
  void copyReadings(@Param("transcriptId") long transcriptId, @Param("cardId") Long cardId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE review_card
             SET pronunciation = CAST(:pronunciation AS jsonb), search_text = :searchText
           WHERE id = :id
          """,
      nativeQuery = true)
  void fillPronunciation(
      @Param("id") long id,
      @Param("pronunciation") String pronunciation,
      @Param("searchText") String searchText);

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
                 topic_suggestions = CAST(:topicSuggestions AS jsonb),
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
      @Param("topicSuggestions") String topicSuggestions,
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

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE review_card
             SET topic = :topic, topic_suggestions = CAST(:suggestions AS jsonb)
           WHERE id = :id AND card_type = 'WORD' AND topic_choice = 'AUTOMATIC'
          """,
      nativeQuery = true)
  int applySortedTopic(
      @Param("id") long id, @Param("topic") String topic, @Param("suggestions") String suggestions);

  /** The home's buckets in one row; young and mature split at {@code :mature} days. */
  @Query(
      value =
          """
          SELECT count(*) FILTER (WHERE c.suspended_at IS NULL AND c.state = 'NEW') AS "newCards",
                 count(*) FILTER (WHERE c.suspended_at IS NULL
                                    AND c.state IN ('LEARNING', 'RELEARNING')) AS "learning",
                 count(*) FILTER (WHERE c.suspended_at IS NULL AND c.state = 'REVIEW'
                                    AND c.scheduled_days < :mature) AS "young",
                 count(*) FILTER (WHERE c.suspended_at IS NULL AND c.state = 'REVIEW'
                                    AND c.scheduled_days >= :mature) AS "mature",
                 count(*) FILTER (WHERE c.suspended_at IS NOT NULL) AS "suspended",
                 count(*) FILTER (WHERE c.lapses >= :forgetful) AS "forgetful",
                 count(*) AS "total"
            FROM review_card c
           WHERE c.learner_id = :learnerId
          """,
      nativeQuery = true)
  TotalsRow totals(
      @Param("learnerId") long learnerId,
      @Param("mature") int mature,
      @Param("forgetful") int forgetful);

  @Query(
      value =
          "SELECT DISTINCT c.language FROM review_card c WHERE c.learner_id = :learnerId"
              + " ORDER BY c.language",
      nativeQuery = true)
  List<String> languages(@Param("learnerId") long learnerId);

  /** Words by topic; an empty {@code :language} matches every language. */
  @Query(
      value =
          """
          SELECT c.topic AS "topic",
                 count(*) AS "words",
                 count(*) FILTER (WHERE c.suspended_at IS NULL AND c.state = 'REVIEW'
                                    AND c.scheduled_days >= :mature) AS "known",
                 max(c.created_at) AS "latestAt",
                 string_agg(DISTINCT c.language, ',') AS "languages",
                 count(*) FILTER (WHERE c.suspended_at IS NULL
                                    AND (c.buried_until IS NULL OR c.buried_until <= :now)
                                    AND c.state IN ('LEARNING', 'RELEARNING')
                                    AND c.due_at <= :learnAhead) AS "learningDue",
                 count(*) FILTER (WHERE c.suspended_at IS NULL
                                    AND (c.buried_until IS NULL OR c.buried_until <= :now)
                                    AND c.state = 'REVIEW' AND c.due_at < :nextDay) AS "reviewsDue",
                 count(*) FILTER (WHERE c.suspended_at IS NULL
                                    AND (c.buried_until IS NULL OR c.buried_until <= :now)
                                    AND c.state = 'NEW') AS "fresh"
            FROM review_card c
           WHERE c.learner_id = :learnerId AND c.card_type = 'WORD'
             AND (:language = '' OR c.language = :language)
           GROUP BY c.topic
          """,
      nativeQuery = true)
  List<TopicRow> topicCounts(
      @Param("learnerId") long learnerId,
      @Param("language") String language,
      @Param("mature") int mature,
      @Param("now") Instant now,
      @Param("learnAhead") Instant learnAhead,
      @Param("nextDay") Instant nextDay);

  /** The own deck (null key), then one row per video deck and per lesson deck. */
  @Query(
      value =
          """
          SELECT c.deck_kind AS "kind",
                 CASE c.deck_kind WHEN 'VIDEO' THEN c.youtube_video_id
                                  WHEN 'LESSON' THEN CAST(c.lesson_id AS text) END AS "key",
                 max(CASE WHEN c.deck_kind = 'LESSON' THEN c.lesson_title ELSE c.video_title END)
                     AS "title",
                 count(*) FILTER (WHERE c.suspended_at IS NULL AND c.state <> 'NEW'
                                    AND GREATEST(c.due_at, c.buried_until) < :nextDay) AS "due",
                 count(*) FILTER (WHERE c.suspended_at IS NULL AND c.state = 'NEW'
                                    AND (c.buried_until IS NULL OR c.buried_until <= :now))
                     AS "fresh",
                 count(*) AS "total"
            FROM review_card c
           WHERE c.learner_id = :learnerId
           GROUP BY 1, 2
           ORDER BY c.deck_kind <> 'OWN', 1 DESC, 2
          """,
      nativeQuery = true)
  List<DeckRow> deckCounts(
      @Param("learnerId") long learnerId,
      @Param("now") Instant now,
      @Param("nextDay") Instant nextDay);

  /**
   * Active cards by the study day of their effective due (the later of due and bury) in the
   * learner's zone, a day that starts at 04:00; overdue cards count on {@code :today}.
   */
  @Query(
      value =
          """
          SELECT GREATEST(
                     ((GREATEST(c.due_at, c.buried_until) AT TIME ZONE :zone)
          """
              + StudyDaySql.SHIFT
              + """
                     )::date,
                     :today) AS "day",
                 count(*) AS "count"
            FROM review_card c
           WHERE c.learner_id = :learnerId AND c.suspended_at IS NULL AND c.state <> 'NEW'
           GROUP BY 1
           ORDER BY 1
          """,
      nativeQuery = true)
  List<DayRow> forecast(
      @Param("learnerId") long learnerId,
      @Param("zone") String zone,
      @Param("today") LocalDate today);

  @Query(
      value =
          """
          SELECT c.* FROM review_card c
           WHERE c.learner_id = :learnerId AND c.card_type = 'SENTENCE'
             AND c.youtube_video_id = :videoId
           ORDER BY c.segment_start_ms, c.id
          """,
      nativeQuery = true)
  List<ReviewCardEntity> sentencesOfVideo(
      @Param("learnerId") long learnerId, @Param("videoId") String videoId);

  @Query(
      value =
          """
          SELECT c.id AS "cardId", s.id AS "sourceId", c.surface AS "surface",
                 c.card_key AS "lemma", s.segment_start_ms AS "startMs",
                 s.segment_end_ms AS "endMs", s.sentence AS "sentence", c.meaning AS "meaning",
                 CAST(c.pronunciation AS text) AS "pronunciation"
            FROM review_card_source s
            JOIN review_card c ON c.id = s.card_id
           WHERE s.learner_id = :learnerId AND s.youtube_video_id = :videoId
           ORDER BY s.segment_start_ms, s.id
          """,
      nativeQuery = true)
  List<SavedWordRow> wordsOfVideo(
      @Param("learnerId") long learnerId, @Param("videoId") String videoId);

  interface ClassTotalsRow {
    Long getStudents();

    Long getCardsDue();

    Long getActiveStudents();

    Long getReviewers();

    BigDecimal getRetention();
  }

  interface TotalsRow {
    Long getNewCards();

    Long getLearning();

    Long getYoung();

    Long getMature();

    Long getSuspended();

    Long getForgetful();

    Long getTotal();
  }

  interface TopicRow {
    String getTopic();

    Long getWords();

    Long getKnown();

    Instant getLatestAt();

    String getLanguages();

    Long getLearningDue();

    Long getReviewsDue();

    Long getFresh();
  }

  interface DeckRow {
    String getKind();

    String getKey();

    String getTitle();

    Long getDue();

    Long getFresh();

    Long getTotal();
  }

  interface DayRow {
    LocalDate getDay();

    Long getCount();
  }

  interface SavedWordRow {
    Long getCardId();

    Long getSourceId();

    String getSurface();

    String getLemma();

    Long getStartMs();

    Long getEndMs();

    String getSentence();

    String getMeaning();

    String getPronunciation();
  }
}
