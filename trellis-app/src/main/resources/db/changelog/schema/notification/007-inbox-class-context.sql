--liquibase formatted sql

--changeset tam.nguyenthanh:notification-007-inbox-class-context
--comment: The second line of a student's inbox item about a video lesson or an exam round was the channel of
--comment: the video or the title of the exam; it is now the class the item came from. Rewrites the items already
--comment: delivered. Of the classes the work was given to (for chosen students, the teacher's) it takes the one
--comment: the student was in when the item was made, then one they are in now, then one not archived, then the
--comment: order the producer uses; a student in none gets no line. HAND_IN is the teacher's and stays. Running
--comment: it again changes nothing. Reads other modules' tables once, without foreign keys (ADR 0004).
WITH given AS (
    SELECT i.id AS item_id, i.recipient_id, i.occurred_at, c.class_id, c.id AS position
      FROM inbox_item i
      JOIN video_assignment a ON a.id = i.target_id
      LEFT JOIN video_assignment_class c ON c.assignment_id = a.id
     WHERE i.target_type = 'VIDEO_ASSIGNMENT'
     UNION ALL
    SELECT i.id, i.recipient_id, i.occurred_at, COALESCE(c.class_id, t.id), COALESCE(c.class_id, t.id)
      FROM inbox_item i
      LEFT JOIN exam_attempt p
        ON i.target_type = 'EXAM_ATTEMPT' AND i.kind = 'RESULT_RELEASED' AND p.id = i.target_id
      JOIN exam_round r
        ON r.id = CASE WHEN i.target_type = 'EXAM_ROUND' THEN i.target_id ELSE p.round_id END
      LEFT JOIN exam_round_class c ON r.audience = 'CLASSES' AND c.round_id = r.id
      LEFT JOIN teaching_class t ON r.audience = 'STUDENTS' AND t.owner_id = r.owner_id
     WHERE i.target_type = 'EXAM_ROUND'
        OR (i.target_type = 'EXAM_ATTEMPT' AND i.kind = 'RESULT_RELEASED')
),
chosen AS (
    SELECT DISTINCT ON (g.item_id) g.item_id, k.name
      FROM given g
      LEFT JOIN teaching_class_member m ON m.class_id = g.class_id AND m.student_id = g.recipient_id
      LEFT JOIN teaching_class k ON k.id = m.class_id
     ORDER BY g.item_id,
              (k.id IS NOT NULL) DESC,
              (m.joined_at <= g.occurred_at
                  AND (m.removed_at IS NULL OR m.removed_at > g.occurred_at)) DESC NULLS LAST,
              (m.removed_at IS NULL) DESC,
              (k.archived_at IS NULL) DESC,
              g.position
)
UPDATE inbox_item i
   SET context = chosen.name
  FROM chosen
 WHERE i.id = chosen.item_id
   AND i.context IS DISTINCT FROM chosen.name;
-- The replaced text is not kept, so a rollback leaves the class names, which older code shows as they are.
--rollback SELECT 1;
