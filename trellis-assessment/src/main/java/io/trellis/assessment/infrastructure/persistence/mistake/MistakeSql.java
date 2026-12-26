package io.trellis.assessment.infrastructure.persistence.mistake;

/**
 * The notebook as a learner may see it at a moment. An answer of an exam paper is seen only once
 * the paper's key is open, which is a comparison with the time written beside the paper.
 */
final class MistakeSql {
  private MistakeSql() {}

  static final String SEEN =
      """
      WITH seen AS (
        SELECT e.*, p.responses_from, p.explanations_from
          FROM mistake_event e
          LEFT JOIN mistake_paper p ON p.attempt_id = e.attempt_id
         WHERE e.learner_id = :learnerId
           AND (e.attempt_id IS NULL OR (p.key_from <= :now AND e.key_may_show)))
      """;

  /** An exam entry needs a miss on a paper: a wrong retry alone must not outlive the paper. */
  static final String ENTRIES =
      SEEN
          + """
          , marked AS (
            SELECT s.*,
                   max(ARRAY[extract(epoch FROM s.occurred_at), s.id]) FILTER (WHERE NOT s.correct)
                       OVER (PARTITION BY s.item_id) AS last_miss
              FROM seen s),
          entry AS (
            SELECT i.id AS item_id, i.source, i.kind, i.question_revision_id, i.set_id,
                   i.question_id, i.snapshot, i.search_text,
                   count(*) FILTER (WHERE NOT m.correct) AS misses,
                   max(m.occurred_at) FILTER (WHERE NOT m.correct) AS last_missed_at,
                   min(m.occurred_at) FILTER (
                       WHERE m.correct
                         AND ARRAY[extract(epoch FROM m.occurred_at), m.id] > m.last_miss) AS fixed_at
              FROM mistake_item i
              JOIN marked m ON m.item_id = i.id
             WHERE i.learner_id = :learnerId
             GROUP BY i.id
            HAVING bool_or(NOT m.correct AND (i.source <> 'EXAM' OR m.attempt_id IS NOT NULL)))
          """;

  static final String LISTED =
      ENTRIES
          + """
          , listed AS (
            SELECT t.* FROM entry t
             WHERE t.kind NOT IN ('MATCHING', 'ORDERING')
               AND (CAST(:source AS varchar) IS NULL OR t.source = :source)
               AND (CAST(:originType AS varchar) IS NULL OR t.item_id IN (
                      SELECT o.item_id FROM seen o
                       WHERE NOT o.correct AND o.context_type = :originType
                         AND o.context_id = :originId))
               AND (CAST(:pattern AS varchar) IS NULL
                    OR t.search_text ILIKE :pattern
                    OR t.item_id IN (
                      SELECT o.item_id FROM seen o
                        LEFT JOIN exam_round r ON r.id = CASE WHEN o.context_type = 'EXAM'
                             THEN CAST(o.context_id AS bigint) END
                        LEFT JOIN self_study_set ss ON ss.id = CASE WHEN o.context_type = 'OWN_SET'
                             THEN CAST(o.context_id AS bigint) END
                       WHERE NOT o.correct
                         AND COALESCE(r.name, ss.title, o.context_title) ILIKE :pattern)))
          """;
}
