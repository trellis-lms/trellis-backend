package io.trellis.assessment.infrastructure.persistence.gradebook;

/**
 * The rows of the gradebook as one SELECT, the SQL form of the round roster and of the paper a row
 * shows. Class memberships and sort names come in as arrays, because classroom and identity own
 * them.
 */
final class GradebookStatement {
  /*
   * The rounds that are open, closed or archived at :now, as ExamRound.stateAt decides it: a stored
   * scheduled round counts once it has opened or closed. Written without CASE, so the planner can
   * estimate how many rounds pass.
   */
  private static final String IN_SCOPE =
      """
      (r.state IN ('OPEN', 'CLOSED', 'ARCHIVED')
       OR (r.state = 'SCHEDULED'
           AND (r.opens_at IS NULL OR r.opens_at <= :now OR r.closes_at <= :now)))
      """;

  private static final String ROUNDS =
      """
      WITH mine AS (
        SELECT r.id, r.name, r.audience, r.due_at,
               COALESCE(r.published_at, r.created_at) AS given_at
          FROM exam_round r
         WHERE r.owner_id = :ownerId AND %s %s),
      """;

  private static final String OF_ROUND = "AND r.id = :roundId";

  private static final String ROSTER =
      """
      member AS (
        SELECT * FROM unnest(CAST(:memberClassIds AS bigint[]),
                             CAST(:memberStudentIds AS bigint[]),
                             CAST(:memberClassRanks AS bigint[]))
                   AS m(class_id, student_id, class_rank)),
      contact AS (
        SELECT * FROM unnest(CAST(:seatKeys AS bigint[]), CAST(:sortNames AS text[]))
                   AS c(seat_key, sort_name)),
      seat AS (
        SELECT m.id AS round_id, mb.student_id, CAST(NULL AS bigint) AS guest_id,
               mb.class_id, mb.class_rank
          FROM mine m
          JOIN exam_round_class c ON c.round_id = m.id
          JOIN member mb ON mb.class_id = c.class_id
         WHERE m.audience = 'CLASSES'
        UNION ALL
        SELECT m.id, p.student_id, p.guest_id, NULL, NULL
          FROM mine m
          JOIN exam_round_participant p ON p.round_id = m.id
         WHERE m.audience = 'CLASSES' OR p.entry = 'LINK'
        UNION ALL
        SELECT m.id, s.student_id, NULL, mb.class_id, mb.class_rank
          FROM mine m
          JOIN exam_round_student s ON s.round_id = m.id
          LEFT JOIN member mb ON mb.student_id = s.student_id
         WHERE m.audience = 'STUDENTS'),
      rostered AS (
        SELECT round_id, student_id, guest_id, COALESCE(student_id, -guest_id) AS seat_key,
               (array_agg(class_id ORDER BY class_rank)
                  FILTER (WHERE class_id IS NOT NULL %s))[1] AS class_id
          FROM seat
         GROUP BY round_id, student_id, guest_id
         %s)
      """;

  private static final String OF_CLASS = "AND class_id = :classId";
  private static final String IN_CLASS = "HAVING bool_or(class_id = :classId)";

  /*
   * The paper of a row, as PaperStanding decides it: tier 0 is the newest handed-in one while it
   * waits for marking, tier 1 the highest fully marked, the earlier of equals; tier 2 is an older
   * paper still waiting, which never wins over the other two. A paper without a grade yet waits,
   * and has no status. An overdue paper counts as handed in at its deadline before anything stores
   * that.
   */
  private static final String ROWS =
      """
      SELECT -CAST(EXTRACT(EPOCH FROM m.given_at) * 1000000 AS bigint) AS given_key,
             x.round_id, COALESCE(ct.sort_name, '') COLLATE "C" AS sort_name, x.seat_key,
             x.student_id, x.guest_id, COALESCE(p.entry, 'AUDIENCE') AS entry, x.class_id, m.name AS round_name, m.given_at, m.due_at,
             CASE WHEN paper.id IS NULL THEN 'NOT_HANDED_IN'
                  WHEN paper.handed_at > m.due_at THEN 'LATE'
                  ELSE 'HANDED_IN' END AS hand_in_status,
             paper.handed_at AS handed_in_at,
             CASE WHEN paper.tier = 0 AND paper.score IS NOT NULL THEN 'TO_MARK'
                  WHEN paper.tier = 1 AND released.score IS NULL THEN 'READY'
                  WHEN paper.tier = 1 AND released.score = paper.score THEN 'RELEASED'
                  WHEN paper.tier = 1 THEN 'CHANGED' END AS marking_status,
             CASE WHEN paper.tier = 1 THEN paper.score END AS score,
             CASE WHEN paper.tier < 2 THEN paper.max_score END AS max_score,
             CASE WHEN paper.tier = 1
                  THEN round(paper.score * 10 / NULLIF(paper.max_score, 0), 2) END AS score_ten,
             CASE WHEN paper.tier < 2 THEN paper.id END AS attempt_id
        FROM rostered x
        JOIN mine m ON m.id = x.round_id
        LEFT JOIN contact ct ON ct.seat_key = x.seat_key
        LEFT JOIN exam_round_participant p
          ON p.round_id = x.round_id
         AND COALESCE(p.student_id, -p.guest_id) = x.seat_key
        LEFT JOIN LATERAL (
          SELECT t.*
            FROM (SELECT a.id, a.number, g.score, g.max_score,
                         CASE WHEN a.state = 'HANDED_IN' THEN a.handed_in_at
                              ELSE a.deadline_at END AS handed_at,
                         CASE WHEN a.number = max(a.number) OVER ()
                                   AND (g.pending_count IS NULL OR g.pending_count > 0) THEN 0
                              WHEN g.pending_count = 0 THEN 1
                              ELSE 2 END AS tier
                    FROM exam_attempt a
                    LEFT JOIN LATERAL (
                      SELECT eg.score, eg.max_score, eg.pending_count
                        FROM exam_grade eg
                       WHERE eg.attempt_id = a.id
                       ORDER BY eg.number DESC
                       LIMIT 1) g ON TRUE
                   WHERE a.round_id = x.round_id
                     AND (a.student_id = x.student_id OR a.guest_id = x.guest_id)
                     AND (a.state = 'HANDED_IN' OR a.deadline_at < :overdueBefore)) t
           ORDER BY t.tier,
                    CASE WHEN t.tier = 1 THEN t.score END DESC,
                    CASE WHEN t.tier = 1 THEN t.number END,
                    t.number DESC
           LIMIT 1) paper ON TRUE
        LEFT JOIN LATERAL (
          SELECT rg.score
            FROM exam_release rl
            JOIN exam_grade rg ON rg.id = rl.grade_id
           WHERE rl.attempt_id = paper.id
           ORDER BY rl.number DESC
           LIMIT 1) released ON paper.tier = 1
       WHERE p.restricted_at IS NULL AND p.invalidated_at IS NULL
         -- A guest was never asked to hand in, so one without a paper is nobody's missing work.
         AND (x.guest_id IS NULL OR paper.id IS NOT NULL) %s
      """;

  private static final String FOUND = "AND x.seat_key = ANY(CAST(:matched AS bigint[]))";

  private GradebookStatement() {}

  /** The rows before the filters on the paper, to be read as a subquery. */
  static String rows(final boolean oneRound, final boolean oneClass, final boolean searched) {
    return ROUNDS.formatted(IN_SCOPE, oneRound ? OF_ROUND : "")
        + ROSTER.formatted(oneClass ? OF_CLASS : "", oneClass ? IN_CLASS : "")
        + ROWS.formatted(searched ? FOUND : "");
  }
}
