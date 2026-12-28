\set ON_ERROR_STOP on
-- What a teacher still has running.
UPDATE exam_round SET state = 'SCHEDULED', opens_at = now() + interval '1 day'
 WHERE id = :scheduled_round;
INSERT INTO exam_round_link (round_id, code, enabled, created_by, created_at)
VALUES (:open_round, 'ZZ' || upper(translate(substr(md5(CAST(:person AS text)), 1, 4), '01', 'GH')),
        TRUE, :person, now());
INSERT INTO live_challenge (class_id, owner_id, question_set_id, question_set_revision,
    seconds_per_question, speed_points, show_leaderboard, phase, position, question_count,
    skipped_count, epoch, paused, teacher_seen_at, created_at)
VALUES (:class, :person, 900000, 1, 30, TRUE, TRUE, 'LOBBY', 0, 1, 0, 1, FALSE, now(), now());
INSERT INTO video_assignment (owner_id, lesson_id, lesson_revision, opens_at, due_at, step_watch,
                              step_shadow, step_dictation, created_at)
VALUES (:person, 900000, 1, now(), now() + interval '1 day', TRUE, FALSE, FALSE, now())
RETURNING id AS assignment \gset
INSERT INTO video_assignment_class (assignment_id, class_id) VALUES (:assignment, :class);
