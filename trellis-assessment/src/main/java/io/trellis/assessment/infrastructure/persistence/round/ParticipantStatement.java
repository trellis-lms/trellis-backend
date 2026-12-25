package io.trellis.assessment.infrastructure.persistence.round;

/**
 * The seats of one round as one SELECT, the SQL form of a participant's status and of where the
 * newest handed-in paper stands. Who holds a seat and the sort names come in as arrays, because
 * classroom and identity own them. An overdue paper counts as handed in before anything stores
 * that.
 */
final class ParticipantStatement {
  static final String SEATS =
      """
      SELECT s.seat_key, s.sort_name COLLATE "C" AS sort_name,
             COALESCE(p.entry, 'AUDIENCE') AS entry,
             p.invalidated_at IS NOT NULL AS voided,
             CASE WHEN p.restricted_at IS NOT NULL THEN 'RESTRICTED'
                  WHEN EXISTS (SELECT 1 FROM exam_attempt a
                                WHERE a.round_id = :roundId
                                  AND (a.student_id = s.seat_key OR a.guest_id = -s.seat_key)
                                  AND a.state = 'RUNNING'
                                  AND (a.deadline_at IS NULL OR a.deadline_at >= :overdueBefore))
                       THEN 'IN_PROGRESS'
                  WHEN EXISTS (SELECT 1 FROM exam_attempt a
                                WHERE a.round_id = :roundId
                                  AND (a.student_id = s.seat_key OR a.guest_id = -s.seat_key))
                       THEN 'HANDED_IN'
                  ELSE CAST(:idle AS text) END AS status,
             CASE WHEN p.invalidated_at IS NOT NULL OR grade.pending_count IS NULL THEN NULL
                  WHEN released.score = grade.score THEN 'RELEASED'
                  WHEN released.score IS NOT NULL THEN 'CHANGED'
                  WHEN grade.pending_count > 0 THEN 'TO_MARK'
                  ELSE 'READY' END AS paper_status
        FROM unnest(CAST(:seatKeys AS bigint[]), CAST(:sortNames AS text[]))
               AS s(seat_key, sort_name)
        LEFT JOIN exam_round_participant p
          ON p.round_id = :roundId
         AND (p.student_id = s.seat_key OR p.guest_id = -s.seat_key)
        LEFT JOIN LATERAL (
          SELECT a.id FROM exam_attempt a
           WHERE a.round_id = :roundId
             AND (a.student_id = s.seat_key OR a.guest_id = -s.seat_key)
             AND (a.state = 'HANDED_IN' OR a.deadline_at < :overdueBefore)
           ORDER BY a.number DESC
           LIMIT 1) paper ON TRUE
        LEFT JOIN LATERAL (
          SELECT eg.score, eg.pending_count FROM exam_grade eg
           WHERE eg.attempt_id = paper.id
           ORDER BY eg.number DESC
           LIMIT 1) grade ON TRUE
        LEFT JOIN LATERAL (
          SELECT rg.score
            FROM exam_release rl
            JOIN exam_grade rg ON rg.id = rl.grade_id
           WHERE rl.attempt_id = paper.id
           ORDER BY rl.number DESC
           LIMIT 1) released ON TRUE
      """;

  private ParticipantStatement() {}
}
