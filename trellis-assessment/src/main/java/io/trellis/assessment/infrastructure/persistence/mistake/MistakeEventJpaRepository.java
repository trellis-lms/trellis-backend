package io.trellis.assessment.infrastructure.persistence.mistake;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code mistake_event} (ADR 0004). */
public interface MistakeEventJpaRepository extends JpaRepository<MistakeEventEntity, Long> {
  String ORIGINS =
      MistakeSql.LISTED
          + """
          , origin AS (
            SELECT o.context_type, o.context_id, max(o.occurred_at) AS at,
                   (array_agg(o.context_title ORDER BY o.occurred_at DESC)
                       FILTER (WHERE o.context_title IS NOT NULL))[1] AS title
              FROM seen o
             WHERE NOT o.correct AND o.context_type IS NOT NULL
               AND o.item_id IN (SELECT l.item_id FROM listed l)
               AND (CAST(:source AS varchar) IS NULL OR o.context_type = :source)
             GROUP BY o.context_type, o.context_id)
          """;

  @Query(
      value =
          MistakeSql.SEEN
              + """
              SELECT s.item_id AS "itemId", s.correct AS "correct", s.occurred_at AS "occurredAt",
                     CAST(s.answer AS text) AS "answer", s.context_type AS "contextType",
                     s.context_id AS "contextId", s.context_title AS "contextTitle",
                     s.attempt_id AS "attemptId", s.responses_from AS "responsesFrom",
                     s.explanations_from AS "explanationsFrom"
                FROM seen s
               WHERE s.item_id = ANY(:itemIds)
               ORDER BY s.occurred_at, s.id
              """,
      nativeQuery = true)
  List<EventRow> seenOf(
      @Param("learnerId") Long learnerId,
      @Param("now") Instant now,
      @Param("itemIds") Long[] itemIds);

  @Query(
      value =
          ORIGINS
              + """
              SELECT o.context_type AS "type", o.context_id AS "id", o.title AS "title",
                     o.at AS "at"
                FROM origin o
               ORDER BY o.at DESC, o.context_type, o.context_id
               LIMIT :size OFFSET :skip
              """,
      nativeQuery = true)
  List<OriginRow> origins(
      @Param("learnerId") Long learnerId,
      @Param("now") Instant now,
      @Param("source") String source,
      @Param("originType") String originType,
      @Param("originId") String originId,
      @Param("pattern") String pattern,
      @Param("skip") long skip,
      @Param("size") int size);

  @Query(value = ORIGINS + "SELECT count(*) FROM origin", nativeQuery = true)
  long countOrigins(
      @Param("learnerId") Long learnerId,
      @Param("now") Instant now,
      @Param("source") String source,
      @Param("originType") String originType,
      @Param("originId") String originId,
      @Param("pattern") String pattern);

  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO mistake_event (item_id, learner_id, event_key, correct, answer, occurred_at,
                 context_type, context_id, context_title, attempt_id, key_may_show)
          SELECT DISTINCT ON (i.id, r."eventKey")
                 i.id, r."learnerId", r."eventKey", r.correct, r.answer, r."occurredAt",
                 r."contextType", r."contextId", r."contextTitle", r."attemptId", r."keyMayShow"
            FROM jsonb_to_recordset(CAST(:facts AS jsonb)) AS r(
                 "learnerId" bigint, source text, "itemKey" text, "eventKey" text, correct boolean,
                 answer jsonb, "occurredAt" timestamptz, "contextType" text, "contextId" text,
                 "contextTitle" text, "attemptId" bigint, "keyMayShow" boolean)
            JOIN mistake_item i ON i.learner_id = r."learnerId" AND i.source = r.source
                               AND i.item_key = r."itemKey"
          ON CONFLICT (item_id, event_key) DO UPDATE
             SET correct = EXCLUDED.correct, answer = EXCLUDED.answer,
                 key_may_show = EXCLUDED.key_may_show
          """,
      nativeQuery = true)
  void upsert(@Param("facts") String facts);

  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO mistake_event (item_id, learner_id, event_key, correct, answer, occurred_at,
                 key_may_show)
          VALUES (:itemId, :learnerId, :eventKey, :correct, CAST(:answer AS jsonb), :at, TRUE)
          """,
      nativeQuery = true)
  void insertRetry(
      @Param("learnerId") Long learnerId,
      @Param("itemId") Long itemId,
      @Param("eventKey") String eventKey,
      @Param("correct") boolean correct,
      @Param("answer") String answer,
      @Param("at") Instant at);

  @Query(
      value =
          """
          SELECT e.item_id AS "itemId", CAST(e.answer AS text) AS "answer", e.correct AS "correct"
            FROM mistake_event e
           WHERE e.learner_id = :learnerId AND e.event_key = :eventKey
             AND e.event_key LIKE 'retry:%'
          """,
      nativeQuery = true)
  List<RetryRow> retries(@Param("learnerId") Long learnerId, @Param("eventKey") String eventKey);

  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM mistake_event
           WHERE item_id IN (SELECT i.id FROM mistake_item i WHERE i.set_id = :setId)
          """,
      nativeQuery = true)
  void deleteOfSet(@Param("setId") Long setId);

  interface EventRow {
    Long getItemId();

    boolean getCorrect();

    Instant getOccurredAt();

    String getAnswer();

    String getContextType();

    String getContextId();

    String getContextTitle();

    Long getAttemptId();

    Instant getResponsesFrom();

    Instant getExplanationsFrom();
  }

  interface OriginRow {
    String getType();

    String getId();

    String getTitle();

    Instant getAt();
  }

  interface RetryRow {
    Long getItemId();

    String getAnswer();

    boolean getCorrect();
  }
}
