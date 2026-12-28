package io.trellis.assessment.infrastructure.persistence.round;

/**
 * The rounds one student sees as one SELECT, the SQL form of who sees a round and of the group its
 * line falls in. The classes of the student come in as arrays, because classroom owns them.
 */
final class StudentAssignmentStatement {
  /*
   * Java twin: StudentRounds.seenBy (and roundRepository.givenTo) decides who sees a round, and
   * ExamRound.stateAt its phase. Change them together; ExamListRulesTest compares the two.
   */
  private static final String VISIBLE =
      """
      WITH joined AS (
        SELECT j.class_id, j.joined_at
          FROM unnest(CAST(:classIds AS bigint[]),
                      CAST(CAST(:joinedAt AS text[]) AS timestamptz[])) AS j(class_id, joined_at)),
      -- Each way into a round is found by its own index. A link seat has no audience to match.
      given AS (
        SELECT c.round_id, 'CLASSES' AS audience FROM exam_round_class c
         WHERE c.class_id = ANY(CAST(:classIds AS bigint[]))
        UNION ALL
        SELECT s.round_id, 'STUDENTS' FROM exam_round_student s
         WHERE s.student_id = :studentId
        UNION ALL
        SELECT p.round_id, CAST(NULL AS text) FROM exam_round_participant p
         WHERE p.student_id = :studentId AND p.entry = 'LINK'),
      seen AS (
        SELECT r.*, p.id AS participant_id,
               COALESCE(p.entry = 'LINK', FALSE) AS linked,
               CASE WHEN r.state NOT IN ('SCHEDULED', 'OPEN') THEN r.state
                    WHEN r.closes_at <= :now THEN 'CLOSED'
                    WHEN r.state = 'OPEN' OR r.opens_at IS NULL OR r.opens_at <= :now THEN 'OPEN'
                    ELSE 'SCHEDULED' END AS phase,
               CASE WHEN r.audience = 'STUDENTS'
                    THEN r.owner_id = ANY(CAST(:teacherIds AS bigint[]))
                         AND EXISTS (SELECT 1 FROM exam_round_student s
                                      WHERE s.round_id = r.id AND s.student_id = :studentId)
                    ELSE EXISTS (SELECT 1 FROM exam_round_class c
                                   JOIN joined j ON j.class_id = c.class_id
                                  WHERE c.round_id = r.id) END AS invited
          FROM exam_round r
          LEFT JOIN exam_round_participant p
            ON p.round_id = r.id AND p.student_id = :studentId
         WHERE r.state NOT IN ('DRAFT', 'CANCELLED')
           AND EXISTS (SELECT 1 FROM given g
                        WHERE g.round_id = r.id
                          AND (g.audience IS NULL OR g.audience = r.audience))),
      visible AS (
        SELECT v.* FROM seen v
         WHERE v.linked
            OR (v.invited
                AND (v.audience = 'STUDENTS'
                     OR v.participant_id IS NOT NULL
                     -- Joined before the round closed, or it has not closed.
                     OR (v.closed_at IS NULL AND v.phase <> 'CLOSED')
                     OR EXISTS (SELECT 1 FROM exam_round_class c
                                  JOIN joined j ON j.class_id = c.class_id
                                 WHERE c.round_id = v.id
                                   AND j.joined_at <= COALESCE(v.closed_at, v.closes_at)))))
      """;

  /*
   * Java twin: AssignmentLines.statusOf with NewAttemptPolicy and ExamAttempt.active; "open again"
   * is a TO_DO line with a paper handed in. ExamListRulesTest compares the two.
   */
  static final String LINES =
      VISIBLE
          + """
            ,
      lines AS (
        SELECT v.id, 'EXAM' AS kind,
               COALESCE(v.due_at, v.closes_at, v.opens_at, CAST(:unplanned AS timestamptz))
                 AS planned_at,
               CASE WHEN tries.running THEN 'TO_DO'
                    WHEN tries.used > 0
                         AND NOT (v.phase IN ('SCHEDULED', 'OPEN')
                                  AND (v.max_attempts IS NULL OR tries.used < v.max_attempts)
                                  AND (v.closes_at IS NULL OR v.closes_at > :now)
                                  AND (v.late_policy <> 'REJECT'
                                       OR v.due_at IS NULL OR v.due_at > :now)
                                  -- A link seat outside the audience needs the link on.
                                  AND (NOT v.linked OR v.invited
                                       OR EXISTS (SELECT 1 FROM exam_round_link k
                                                   WHERE k.round_id = v.id
                                                     AND k.retired_at IS NULL AND k.enabled)))
                      THEN 'DONE'
                    WHEN v.phase = 'SCHEDULED' THEN 'UPCOMING'
                    WHEN v.phase = 'OPEN' AND tries.used > 0 THEN 'AGAIN'
                    WHEN v.phase = 'OPEN' THEN 'TO_DO'
                    ELSE 'DONE' END AS assignment_group
          FROM visible v
         CROSS JOIN LATERAL (
           SELECT count(*) AS used,
                  COALESCE(bool_or(a.state = 'RUNNING'
                                   AND (a.deadline_at IS NULL
                                        OR a.deadline_at >= :overdueBefore)), FALSE) AS running
             FROM exam_attempt a
            WHERE a.round_id = v.id AND a.student_id = :studentId) tries)
      """;

  /**
   * Each round the student handed a paper in to, with the last one: an overdue one was handed in by
   * the clock. Cancelled rounds are left out; having left the class since does not matter, so this
   * does not start from VISIBLE.
   *
   * <p>Java twin: StudentRounds.handedInItemsOf, ExamAttempt.asOf and the last handed-in paper in
   * AssignmentLines.lineOf. ExamListRulesTest compares the two.
   */
  static final String HAND_INS =
      """
      WITH hand_ins AS (
        SELECT r.id, paper.handed_in_at
          FROM exam_round r
         CROSS JOIN LATERAL (
           SELECT CASE WHEN a.state = 'RUNNING' THEN a.deadline_at
                       ELSE a.handed_in_at END AS handed_in_at
             FROM exam_attempt a
            WHERE a.round_id = r.id AND a.student_id = :studentId
              AND (a.state <> 'RUNNING' OR a.deadline_at < :overdueBefore)
            ORDER BY a.id DESC
            LIMIT 1) paper
         WHERE r.state NOT IN ('DRAFT', 'CANCELLED')
           AND r.id IN (SELECT t.round_id FROM exam_attempt t WHERE t.student_id = :studentId))
      """;

  private StudentAssignmentStatement() {}
}
