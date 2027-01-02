-- Prints one JSON document with the person's own data. Procedure: docs/guide/personal-data.md.
--
--   psql "$DB_URL" -v user_id=<id> -f export-account.sql > account-<id>.json
--
-- Left out on purpose: password and token hashes, device hashes, other people's names and work,
-- answer keys, explanations, administrators' notes, and results the teacher has not released.
\set ON_ERROR_STOP on
\set QUIET on
\pset format unaligned
\pset tuples_only on

BEGIN TRANSACTION ISOLATION LEVEL REPEATABLE READ READ ONLY;
SELECT set_config('export.user_id', :'user_id', true) \gset ignored_

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM users
                  WHERE id = CAST(current_setting('export.user_id') AS bigint) AND type = 'USER') THEN
    RAISE EXCEPTION 'REFUSED: unknown account %', current_setting('export.user_id');
  END IF;
END $$;

WITH me AS (SELECT CAST(current_setting('export.user_id') AS bigint) AS uid),
learner AS (SELECT l.id FROM video_learner l, me WHERE l.user_id = me.uid),
-- A released paper's parts, by the rule of ResultDisclosure.
paper AS (
  SELECT a.id, r.name AS exam, a.number, a.started_at, a.handed_in_at, a.state,
         g.id AS grade_id, g.score, g.max_score,
         x.id IS NOT NULL
           AND r.state <> 'CANCELLED' AND p.restricted_at IS NULL AND p.invalidated_at IS NULL
           AS released,
         x.score_release, x.answers_release, x.threshold,
         r.mode, r.state AS round_state, r.closed_at, r.closes_at
    FROM exam_attempt a
    JOIN me ON a.student_id = me.uid
    JOIN exam_round r ON r.id = a.round_id
    LEFT JOIN exam_round_participant p ON p.round_id = a.round_id AND p.student_id = a.student_id
    LEFT JOIN LATERAL (SELECT * FROM exam_release e WHERE e.attempt_id = a.id
                        ORDER BY e.number DESC LIMIT 1) x ON TRUE
    LEFT JOIN exam_grade g ON g.id = x.grade_id),
judged AS (
  SELECT paper.*,
         CASE WHEN round_state IN ('CLOSED', 'ARCHIVED') THEN TRUE
              WHEN round_state IN ('SCHEDULED', 'OPEN') THEN coalesce(closes_at <= now(), FALSE)
              ELSE FALSE END AS closed
    FROM paper),
open_parts AS (
  SELECT judged.*,
         released AND (score_release = 'FINAL' OR score_release = 'CLOSED' AND closed
                       OR score_release = 'THRESHOLD' AND score >= threshold) AS score_open,
         released AND (mode <> 'EXAM' OR closed)
           AND (answers_release = 'FINAL' OR answers_release = 'CLOSED' AND closed
                OR answers_release = 'THRESHOLD' AND score >= threshold) AS answers_open
    FROM judged)
SELECT jsonb_pretty(jsonb_build_object(
  'generatedAt', now(),
  'account', (SELECT to_jsonb(t) FROM (
      SELECT u.id, u.display_name, u.email, u.status, u.email_verified_at, u.created_at
        FROM users u, me WHERE u.id = me.uid) t),
  'signInProviders', (SELECT jsonb_agg(to_jsonb(t)) FROM (
      SELECT i.issuer, i.external_id, i.email, i.created_at
        FROM user_identity i, me WHERE i.user_id = me.uid) t),
  'signIns', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.created_at) FROM (
      SELECT h.created_at, h.ended_at, h.end_reason, host(h.client_ip) AS client_ip, h.user_agent
        FROM user_session_history h, me WHERE h.user_id = me.uid) t),
  'roles', (SELECT jsonb_agg(to_jsonb(t)) FROM (
      SELECT r.name, g.scope_type, g.granted_at FROM role_grant g
        JOIN role r ON r.id = g.role_id, me WHERE g.user_id = me.uid) t),
  'rolesRemoved', (SELECT jsonb_agg(to_jsonb(t)) FROM (
      SELECT r.name, x.removed_at FROM role_grant_removal x
        JOIN role r ON r.id = x.role_id, me WHERE x.user_id = me.uid) t),
  'guidePreferences', (SELECT jsonb_agg(to_jsonb(t)) FROM (
      SELECT p.role, p.guide_key, p.enabled FROM user_guide_preference p, me
       WHERE p.user_id = me.uid) t),
  'feedback', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.created_at) FROM (
      SELECT f.kind, f.message, f.page_path, f.ui_language, f.state, f.created_at
        FROM user_feedback f, me WHERE f.user_id = me.uid) t),
  'classesJoined', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.joined_at) FROM (
      SELECT c.name, m.joined_at, m.removed_at FROM teaching_class_member m
        JOIN teaching_class c ON c.id = m.class_id, me WHERE m.student_id = me.uid) t),
  'examPapers', (SELECT jsonb_agg(jsonb_build_object(
        'exam', o.exam, 'attempt', o.number, 'startedAt', o.started_at,
        'handedInAt', o.handed_in_at, 'state', o.state,
        'score', CASE WHEN o.score_open THEN o.score END,
        'maxScore', CASE WHEN o.score_open THEN o.max_score END,
        'feedback', CASE WHEN o.score_open AND o.answers_open THEN
            (SELECT jsonb_agg(i.feedback) FROM exam_grade_item i
              WHERE i.grade_id = o.grade_id AND i.feedback IS NOT NULL) END,
        'myAnswers', (SELECT jsonb_agg(n.response ORDER BY n.id) FROM exam_attempt_answer n
                       WHERE n.attempt_id = o.id),
        'activity', (SELECT jsonb_agg(jsonb_build_object(
              'kind', e.kind, 'at', e.created_at, 'clientAddress', host(e.client_address),
              'userAgent', e.user_agent) ORDER BY e.id)
            FROM exam_attempt_event e WHERE e.attempt_id = o.id))
      ORDER BY o.id) FROM open_parts o),
  'liveChallenges', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.joined_at) FROM (
      SELECT p.joined_at, p.points, p.correct_count FROM live_challenge_player p, me
       WHERE p.student_id = me.uid) t),
  'reviewGameBest', (SELECT jsonb_agg(to_jsonb(t)) FROM (
      SELECT b.best_score, b.updated_at FROM review_game_best b, me WHERE b.learner_id = me.uid) t),
  'reviewGameRuns', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.played_at) FROM (
      SELECT g.score, g.played_at FROM review_game_run g, me WHERE g.learner_id = me.uid) t),
  'practiceSets', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.id) FROM (
      SELECT s.id, s.title, s.subject, s.exam_text, s.questions, s.created_at, s.best_score
        FROM self_study_set s, me WHERE s.learner_id = me.uid) t),
  'practiceRuns', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.practised_at) FROM (
      SELECT r.id AS run_id, r.set_id, r.score, r.practised_at FROM self_study_run r, me
       WHERE r.learner_id = me.uid) t),
  'practiceRunAnswers', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.run_id, t.position) FROM (
      SELECT a.run_id, a.position, a.question_id, a.statement_id, a.typed, a.mark, a.is_known,
             (SELECT jsonb_agg(c.choice_id ORDER BY c.id) FROM self_study_run_choice c
               WHERE c.run_id = a.run_id AND c.position = a.position) AS choice_ids
        FROM self_study_run_answer a JOIN self_study_run r ON r.id = a.run_id, me
       WHERE r.learner_id = me.uid) t),
  'mockExams', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.started_at) FROM (
      SELECT m.set_id, m.questions, m.answers, m.score, m.started_at, m.submitted_at
        FROM self_study_mock m, me WHERE m.learner_id = me.uid) t),
  -- Exam mistakes are left out: which answer was wrong can give the key away.
  'mistakesOutsideExams', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.occurred_at) FROM (
      SELECT i.source, i.kind, e.correct, e.answer, e.context_title, e.occurred_at
        FROM mistake_event e JOIN mistake_item i ON i.id = e.item_id, me
       WHERE e.learner_id = me.uid AND i.source <> 'EXAM') t),
  'studySettings', (SELECT jsonb_agg(to_jsonb(t)) FROM (
      SELECT v.time_zone, v.daily_goal_minutes, v.sentence_cards_automatic,
             v.sentence_cards_per_day, v.created_at
        FROM video_learner v, me WHERE v.user_id = me.uid) t),
  'cards', (SELECT jsonb_agg(to_jsonb(c) - 'learner_id' - 'search_text' ORDER BY c.id)
      FROM review_card c WHERE c.learner_id IN (SELECT id FROM learner)),
  'cardSentences', (SELECT jsonb_agg(to_jsonb(c) - 'learner_id' ORDER BY c.id)
      FROM review_card_source c WHERE c.learner_id IN (SELECT id FROM learner)),
  'reviews', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.reviewed_at) FROM (
      SELECT g.card_id, g.word, g.rating, g.reviewed_at, g.duration_ms FROM review_log g
       WHERE g.learner_id IN (SELECT id FROM learner)) t),
  'videoLibrary', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.last_opened_at) FROM (
      SELECT v.youtube_video_id, v.title, v.resume_position_ms, v.last_opened_at
        FROM video_library_entry v WHERE v.learner_id IN (SELECT id FROM learner)) t),
  'videoNotes', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.created_at) FROM (
      SELECT v.youtube_video_id, v.at_ms, v.body, v.created_at FROM video_note v
       WHERE v.learner_id IN (SELECT id FROM learner)) t),
  'videoPractice', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.answered_at) FROM (
      SELECT v.youtube_video_id, v.exercise_kind, v.sentence, v.typed_text, v.score, v.self_rating,
             v.answered_at,
             (SELECT jsonb_agg(jsonb_build_object('expected', b.expected, 'typed', b.typed,
                     'correct', b.is_correct) ORDER BY b.position)
                FROM video_practice_blank b WHERE b.answer_id = v.id) AS blanks
        FROM video_practice_answer v
       WHERE v.learner_id IN (SELECT id FROM learner)) t),
  'watchedTime', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.study_date) FROM (
      SELECT d.study_date, d.watched_ms FROM video_study_day d
       WHERE d.learner_id IN (SELECT id FROM learner)) t),
  'lessonProgress', (SELECT jsonb_agg(to_jsonb(t)) FROM (
      SELECT p.assignment_id, p.created_at, p.completed_at FROM video_assignment_progress p, me
       WHERE p.student_id = me.uid) t),
  'lessonSentences', (SELECT jsonb_agg(to_jsonb(s) - 'student_id' - 'id' ORDER BY s.id)
      FROM video_assignment_sentence s, me WHERE s.student_id = me.uid),
  -- A teacher's notices name students, so their subject is left out.
  'notifications', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.occurred_at) FROM (
      SELECT n.kind,
             CASE WHEN n.kind NOT IN ('STUDENT_JOINED', 'HAND_IN') THEN n.subject END AS subject,
             n.context, n.note, n.occurred_at, n.read_at
        FROM inbox_item n, me WHERE n.recipient_id = me.uid) t),
  'pictures', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.created_at) FROM (
      SELECT m.object_key, m.content_type, m.size_bytes, m.created_at FROM media m, me
       WHERE m.owner_id = me.uid AND m.status = 'READY') t),
  'classesTaught', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.created_at) FROM (
      SELECT c.name, c.description, c.created_at, c.archived_at FROM teaching_class c, me
       WHERE c.owner_id = me.uid) t),
  'classPostsWritten', (SELECT jsonb_agg(to_jsonb(t) ORDER BY t.created_at) FROM (
      SELECT p.title, p.body, p.state, p.created_at FROM class_post p, me
       WHERE p.author_id = me.uid) t),
  'authoredContent', (SELECT jsonb_build_object(
      'questionBanks', (SELECT jsonb_agg(b.name ORDER BY b.id) FROM question_bank b
                         WHERE b.owner_id = me.uid),
      'exams', (SELECT jsonb_agg(v.title ORDER BY s.id) FROM question_set s
                  JOIN question_set_revision v
                    ON v.question_set_id = s.id AND v.number = s.latest_revision
                 WHERE s.owner_id = me.uid),
      'videoLessons', (SELECT jsonb_agg(l.title ORDER BY l.id) FROM video_lesson l
                        WHERE l.owner_id = me.uid),
      'examRounds', (SELECT jsonb_agg(r.name ORDER BY r.id) FROM exam_round r
                      WHERE r.owner_id = me.uid),
      'courses', (SELECT jsonb_agg(c.name ORDER BY c.id) FROM course c WHERE c.owner_id = me.uid))
    FROM me)
));
COMMIT;
