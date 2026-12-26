package io.trellis.assessment.infrastructure.persistence.mistake;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code mistake_item} (ADR 0004). */
public interface MistakeItemJpaRepository extends JpaRepository<MistakeItemEntity, Long> {
  String FILTERED =
      """
       WHERE (CAST(:state AS varchar) IS NULL OR (:state = 'FIXED') = (l.fixed_at IS NOT NULL))
         AND (CAST(:itemId AS bigint) IS NULL OR l.item_id = CAST(:itemId AS bigint))
      """;

  @Query(
      value =
          MistakeSql.LISTED
              + """
              SELECT l.item_id AS "itemId", l.source AS "source", l.kind AS "kind",
                     l.misses AS "misses", l.last_missed_at AS "lastMissedAt",
                     l.fixed_at AS "fixedAt", l.question_revision_id AS "questionRevisionId",
                     l.set_id AS "setId", l.question_id AS "questionId",
                     CAST(l.snapshot AS text) AS "snapshot"
                FROM listed l
              """
              + FILTERED
              + """
               ORDER BY CASE WHEN :sort = 'FIXED_AT' THEN l.fixed_at END DESC NULLS LAST,
                        CASE WHEN :sort = 'MOST_MISSED' THEN l.misses END DESC NULLS LAST,
                        l.last_missed_at DESC, l.item_id DESC
               LIMIT :size OFFSET :skip
              """,
      nativeQuery = true)
  List<EntryRow> page(
      @Param("learnerId") Long learnerId,
      @Param("now") Instant now,
      @Param("source") String source,
      @Param("originType") String originType,
      @Param("originId") String originId,
      @Param("pattern") String pattern,
      @Param("state") String state,
      @Param("itemId") Long itemId,
      @Param("sort") String sort,
      @Param("skip") long skip,
      @Param("size") int size);

  @Query(
      value =
          MistakeSql.LISTED
              + """
              SELECT l.source AS "source",
                     count(*) FILTER (WHERE l.fixed_at IS NULL) AS "open",
                     count(*) FILTER (WHERE l.fixed_at IS NOT NULL) AS "fixed"
                FROM listed l
               GROUP BY l.source
               ORDER BY l.source
              """,
      nativeQuery = true)
  List<CountRow> counts(
      @Param("learnerId") Long learnerId,
      @Param("now") Instant now,
      @Param("source") String source,
      @Param("originType") String originType,
      @Param("originId") String originId,
      @Param("pattern") String pattern);

  @Query(
      value =
          MistakeSql.ENTRIES
              + """
              SELECT e.kind AS "kind", CAST(sum(e.misses) AS bigint) AS "misses"
                FROM entry e
               GROUP BY e.kind
               ORDER BY 2 DESC, 1
              """,
      nativeQuery = true)
  List<KindRow> kinds(@Param("learnerId") Long learnerId, @Param("now") Instant now);

  @Query(
      value =
          MistakeSql.ENTRIES
              + """
              SELECT count(*) FROM entry e WHERE e.kind IN ('MATCHING', 'ORDERING')
              """,
      nativeQuery = true)
  long resultOnly(@Param("learnerId") Long learnerId, @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT i.id FROM mistake_item i
           WHERE i.id = :itemId AND i.learner_id = :learnerId
             FOR UPDATE
          """,
      nativeQuery = true)
  List<Long> lock(@Param("learnerId") Long learnerId, @Param("itemId") Long itemId);

  /** A later video answer without a title or translation keeps the ones already known. */
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO mistake_item (learner_id, source, item_key, kind, question_revision_id,
                 set_id, question_id, snapshot, search_text, created_at)
          SELECT DISTINCT ON (r."learnerId", r.source, r."itemKey")
                 r."learnerId", r.source, r."itemKey", r.kind, r."questionRevisionId", r."setId",
                 r."questionId", r.snapshot, r."searchText", r."occurredAt"
            FROM jsonb_to_recordset(CAST(:facts AS jsonb)) AS r(
                 "learnerId" bigint, source text, "itemKey" text, kind text,
                 "questionRevisionId" bigint, "setId" bigint, "questionId" text, snapshot jsonb,
                 "searchText" text, "occurredAt" timestamptz)
          ON CONFLICT (learner_id, source, item_key) DO UPDATE
             SET search_text = EXCLUDED.search_text,
                 snapshot = CASE WHEN EXCLUDED.source = 'VIDEO'
                   THEN jsonb_build_object('sentence', (mistake_item.snapshot -> 'sentence')
                        || jsonb_strip_nulls(EXCLUDED.snapshot -> 'sentence'))
                   ELSE EXCLUDED.snapshot END
          """,
      nativeQuery = true)
  void upsert(@Param("facts") String facts);

  /** An item is asked the way it was last missed. */
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          UPDATE mistake_item i SET kind = r.kind
            FROM jsonb_to_recordset(CAST(:facts AS jsonb)) AS r(
                 "learnerId" bigint, source text, "itemKey" text, kind text, correct boolean)
           WHERE i.learner_id = r."learnerId" AND i.source = r.source AND i.item_key = r."itemKey"
             AND NOT r.correct AND i.kind <> r.kind
          """,
      nativeQuery = true)
  void keepMissedKinds(@Param("facts") String facts);

  @Modifying(flushAutomatically = true)
  @Query(value = "DELETE FROM mistake_item WHERE set_id = :setId", nativeQuery = true)
  void deleteOfSet(@Param("setId") Long setId);

  @Query(
      value =
          """
          SELECT s.id AS "id", s.title AS "title", s.subject AS "subject"
            FROM self_study_set s
           WHERE s.learner_id = :learnerId AND s.id = ANY(:setIds)
          """,
      nativeQuery = true)
  List<SetRow> setNames(@Param("learnerId") Long learnerId, @Param("setIds") Long[] setIds);

  interface EntryRow {
    Long getItemId();

    String getSource();

    String getKind();

    int getMisses();

    Instant getLastMissedAt();

    Instant getFixedAt();

    Long getQuestionRevisionId();

    Long getSetId();

    String getQuestionId();

    String getSnapshot();
  }

  interface CountRow {
    String getSource();

    long getOpen();

    long getFixed();
  }

  interface KindRow {
    String getKind();

    long getMisses();
  }

  interface SetRow {
    Long getId();

    String getTitle();

    String getSubject();
  }
}
