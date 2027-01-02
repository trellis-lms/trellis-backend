-- Erases the personal data of one account. Procedure and table map: docs/guide/personal-data.md.
--
--   psql "$DB_URL" -v user_id=<id> -v operator_id=<your id> -v request_ref=<reference> \
--        [-v apply=1] [-v close_teaching=1] -f erase-account.sql
--
-- Without apply=1 it is a dry run: every statement runs, the counts are printed, then all of it is
-- rolled back. Running it again for the same account changes nothing.
\set ON_ERROR_STOP on
\if :{?apply}
\else
  \set apply 0
\endif
\if :{?close_teaching}
\else
  \set close_teaching 0
\endif

BEGIN;
SET LOCAL lock_timeout = '10s';

CREATE TEMP TABLE subject ON COMMIT DROP AS
SELECT CAST(:'user_id' AS bigint) AS uid,
       CAST(:'operator_id' AS bigint) AS operator_id,
       btrim(:'request_ref') AS request_ref,
       CAST(:'apply' AS boolean) AS apply,
       CAST(:'close_teaching' AS boolean) AS close_teaching;

SELECT id AS account_id, type, status, display_name, email, created_at
  FROM users WHERE id = (SELECT uid FROM subject) FOR UPDATE;

CREATE TEMP TABLE admins ON COMMIT DROP AS
SELECT g.user_id, g.expires_at
  FROM role_grant g
  JOIN role r ON r.id = g.role_id
 WHERE r.name = 'platform-admin'
    OR EXISTS (SELECT 1 FROM role_permission p
                WHERE p.role_id = r.id AND p.permission = 'user:manage');

-- What the account still runs for other people.
CREATE TEMP TABLE teaching ON COMMIT DROP AS
SELECT 'classes with students' AS what, count(*) AS rows FROM teaching_class c
 WHERE c.owner_id = (SELECT uid FROM subject) AND c.archived_at IS NULL
   AND EXISTS (SELECT 1 FROM teaching_class_member m
                WHERE m.class_id = c.id AND m.removed_at IS NULL)
UNION ALL SELECT 'scheduled or open exam rounds', count(*) FROM exam_round
 WHERE owner_id = (SELECT uid FROM subject)
   AND (state = 'SCHEDULED'
        OR state = 'OPEN' AND (closes_at IS NULL OR closes_at > now()))
UNION ALL SELECT 'unfinished live challenges', count(*) FROM live_challenge
 WHERE owner_id = (SELECT uid FROM subject) AND phase NOT IN ('FINISHED', 'CANCELLED')
UNION ALL SELECT 'video assignments not yet due', count(*) FROM video_assignment
 WHERE owner_id = (SELECT uid FROM subject) AND cancelled_at IS NULL AND due_at > now();

SELECT * FROM teaching WHERE rows > 0;

DO $$
DECLARE
  s record;
  account users%ROWTYPE;
BEGIN
  SELECT * INTO s FROM subject;
  SELECT * INTO account FROM users WHERE id = s.uid;
  IF NOT FOUND THEN
    RAISE EXCEPTION 'REFUSED: unknown account %', s.uid;
  END IF;
  IF account.type <> 'USER' THEN
    RAISE EXCEPTION 'REFUSED: account % is a service account', s.uid;
  END IF;
  IF EXISTS (SELECT 1 FROM admins WHERE user_id = s.uid) THEN
    RAISE EXCEPTION 'REFUSED: account % is an administrator; remove that role first', s.uid;
  END IF;
  IF s.operator_id = s.uid OR NOT EXISTS (
       SELECT 1 FROM admins a JOIN users u ON u.id = a.user_id
        WHERE a.user_id = s.operator_id AND u.status = 'ACTIVE'
          AND (a.expires_at IS NULL OR a.expires_at > now())) THEN
    RAISE EXCEPTION 'REFUSED: operator_id must be another account that is an administrator';
  END IF;
  IF s.request_ref = '' OR length(s.request_ref) > 100 THEN
    RAISE EXCEPTION 'REFUSED: request_ref must have 1 to 100 characters';
  END IF;
  IF s.apply AND account.status <> 'DISABLED' THEN
    RAISE EXCEPTION 'REFUSED: suspend account % in the administration screen first', s.uid;
  END IF;
  IF s.apply AND NOT s.close_teaching AND EXISTS (SELECT 1 FROM teaching WHERE rows > 0) THEN
    RAISE EXCEPTION 'REFUSED: account % still teaches; see the runbook, then use close_teaching=1', s.uid;
  END IF;
END $$;

CREATE TEMP TABLE markers ON COMMIT DROP AS
SELECT email AS marker FROM users WHERE id = (SELECT uid FROM subject) AND email IS NOT NULL
UNION SELECT email FROM user_identity
 WHERE user_id = (SELECT uid FROM subject) AND email IS NOT NULL;
CREATE TEMP TABLE names ON COMMIT DROP AS
SELECT display_name AS marker FROM users
 WHERE id = (SELECT uid FROM subject) AND display_name <> 'Deleted account'
   AND length(display_name) >= 4;
CREATE TEMP TABLE learners ON COMMIT DROP AS
SELECT id FROM video_learner WHERE user_id = (SELECT uid FROM subject);
CREATE TEMP TABLE attempts ON COMMIT DROP AS
SELECT id FROM exam_attempt WHERE student_id = (SELECT uid FROM subject);
CREATE TEMP TABLE accepted_invites ON COMMIT DROP AS
SELECT CAST(id AS text) AS id FROM teaching_class_invite
 WHERE accepted_by = (SELECT uid FROM subject);
CREATE TEMP TABLE changed (step text, rows bigint) ON COMMIT DROP;

-- Sign-in and sessions.
WITH x AS (DELETE FROM identity_mail_job WHERE action_hash IN
    (SELECT token_hash FROM user_action_token WHERE user_id = (SELECT uid FROM subject)) RETURNING 1)
INSERT INTO changed SELECT 'identity_mail_job deleted', count(*) FROM x;
WITH x AS (DELETE FROM user_action_token WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'user_action_token deleted', count(*) FROM x;
WITH x AS (DELETE FROM oauth_link_request WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'oauth_link_request deleted', count(*) FROM x;
WITH x AS (DELETE FROM user_identity WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'user_identity deleted (Google and other providers unlinked)', count(*) FROM x;
WITH x AS (DELETE FROM user_credential WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'user_credential deleted', count(*) FROM x;
WITH x AS (UPDATE user_session_history
      SET ended_at = coalesce(ended_at, now()), end_reason = coalesce(end_reason, 'ACCOUNT_DISABLED'),
          client_ip = NULL, user_agent = NULL
    WHERE user_id = (SELECT uid FROM subject)
      AND (ended_at IS NULL OR client_ip IS NOT NULL OR user_agent IS NOT NULL) RETURNING 1)
INSERT INTO changed SELECT 'user_session_history address and browser cleared', count(*) FROM x;
WITH x AS (DELETE FROM preview_session WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'preview_session deleted', count(*) FROM x;
WITH x AS (DELETE FROM user_session WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'user_session revoked and deleted', count(*) FROM x;
WITH x AS (DELETE FROM role_grant WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'role_grant deleted', count(*) FROM x;
WITH x AS (DELETE FROM role_grant_removal WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'role_grant_removal deleted', count(*) FROM x;
WITH x AS (DELETE FROM user_guide_preference WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'user_guide_preference deleted', count(*) FROM x;
WITH x AS (DELETE FROM user_feedback WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'user_feedback deleted', count(*) FROM x;
WITH x AS (UPDATE user_admin_action SET reason = '[erased]'
    WHERE user_id = (SELECT uid FROM subject) AND reason <> '[erased]' RETURNING 1)
INSERT INTO changed SELECT 'user_admin_action reason erased', count(*) FROM x;

-- Queued events and stored replies that carry the person's words, name or address.
WITH x AS (DELETE FROM outbox_event
    WHERE payload->>'learnerId' = (SELECT CAST(uid AS text) FROM subject)
       OR payload->>'principalId' = (SELECT CAST(uid AS text) FROM subject)
       OR payload->'recipientIds' = (SELECT jsonb_build_array(CAST(uid AS text)) FROM subject)
       OR payload->>'kind' = 'STUDENT_JOINED' AND payload->>'dedupeKey' IN (SELECT id FROM accepted_invites)
       OR payload->>'kind' = 'HAND_IN'
          AND payload->>'targetId' IN (SELECT CAST(id AS text) FROM attempts)
       OR event_type = 'review.word-saved' AND payload->>'cardId' IN
          (SELECT CAST(id AS text) FROM review_card WHERE learner_id IN (SELECT id FROM learners))
    RETURNING 1)
INSERT INTO changed SELECT 'outbox_event deleted', count(*) FROM x;
WITH x AS (DELETE FROM idempotency_record r USING subject s
    WHERE starts_with(r.idem_key, s.uid || '/') OR starts_with(r.idem_key, s.uid || ':')
       OR EXISTS (SELECT 1 FROM markers m WHERE strpos(lower(r.response), lower(m.marker)) > 0)
    RETURNING 1)
INSERT INTO changed SELECT 'idempotency_record deleted', count(*) FROM x;

-- Notifications: their own, and other people's that name them.
WITH x AS (DELETE FROM inbox_item WHERE recipient_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'inbox_item deleted', count(*) FROM x;
WITH x AS (UPDATE inbox_item SET subject = 'Deleted account'
    WHERE subject <> 'Deleted account'
      AND (kind = 'STUDENT_JOINED' AND dedupe_key IN (SELECT id FROM accepted_invites)
           OR kind = 'HAND_IN' AND target_type = 'EXAM_ATTEMPT'
              AND target_id IN (SELECT id FROM attempts)) RETURNING 1)
INSERT INTO changed SELECT 'inbox_item of others renamed', count(*) FROM x;

-- Own study data.
WITH x AS (DELETE FROM review_log WHERE learner_id IN (SELECT id FROM learners) RETURNING 1)
INSERT INTO changed SELECT 'review_log deleted', count(*) FROM x;
WITH x AS (DELETE FROM review_card_source WHERE learner_id IN (SELECT id FROM learners) RETURNING 1)
INSERT INTO changed SELECT 'review_card_source deleted', count(*) FROM x;
WITH x AS (DELETE FROM review_card WHERE learner_id IN (SELECT id FROM learners) RETURNING 1)
INSERT INTO changed SELECT 'review_card deleted', count(*) FROM x;
WITH x AS (DELETE FROM video_practice_blank WHERE answer_id IN
    (SELECT id FROM video_practice_answer WHERE learner_id IN (SELECT id FROM learners)) RETURNING 1)
INSERT INTO changed SELECT 'video_practice_blank deleted', count(*) FROM x;
WITH x AS (DELETE FROM video_practice_answer WHERE learner_id IN (SELECT id FROM learners) RETURNING 1)
INSERT INTO changed SELECT 'video_practice_answer deleted', count(*) FROM x;
WITH x AS (DELETE FROM video_note WHERE learner_id IN (SELECT id FROM learners) RETURNING 1)
INSERT INTO changed SELECT 'video_note deleted', count(*) FROM x;
-- The public list counts learners per video, as removing an entry in the application does.
WITH x AS (DELETE FROM video_library_entry WHERE learner_id IN (SELECT id FROM learners)
    RETURNING youtube_video_id),
counted AS (UPDATE video_source v SET learner_count = greatest(v.learner_count - g.n, 0)
    FROM (SELECT youtube_video_id, count(*) AS n FROM x GROUP BY youtube_video_id) g
   WHERE v.youtube_video_id = g.youtube_video_id)
INSERT INTO changed SELECT 'video_library_entry deleted', count(*) FROM x;
WITH x AS (DELETE FROM video_study_day WHERE learner_id IN (SELECT id FROM learners) RETURNING 1)
INSERT INTO changed SELECT 'video_study_day deleted', count(*) FROM x;
WITH x AS (DELETE FROM practice_study_day WHERE learner_id IN (SELECT id FROM learners) RETURNING 1)
INSERT INTO changed SELECT 'practice_study_day deleted', count(*) FROM x;
WITH x AS (DELETE FROM video_transcript_request_usage
    WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'video_transcript_request_usage deleted', count(*) FROM x;
WITH x AS (DELETE FROM video_translation_request_usage
    WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'video_translation_request_usage deleted', count(*) FROM x;
WITH x AS (UPDATE video_transcript_translation SET contributed_by_learner_id = NULL
    WHERE contributed_by_learner_id IN (SELECT id FROM learners) RETURNING 1)
INSERT INTO changed SELECT 'video_transcript_translation contributor removed', count(*) FROM x;
WITH x AS (DELETE FROM video_learner WHERE id IN (SELECT id FROM learners) RETURNING 1)
INSERT INTO changed SELECT 'video_learner deleted', count(*) FROM x;
-- mistake_paper stays: it holds dates only, and without it the worker would rebuild the notebook.
WITH x AS (DELETE FROM mistake_event WHERE learner_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'mistake_event deleted', count(*) FROM x;
WITH x AS (DELETE FROM mistake_item WHERE learner_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'mistake_item deleted', count(*) FROM x;
WITH x AS (DELETE FROM review_game_best WHERE learner_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'review_game_best deleted', count(*) FROM x;
WITH x AS (DELETE FROM review_game_run WHERE learner_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'review_game_run deleted', count(*) FROM x;
-- Without their references the pictures are removed by the application's picture clean-up.
WITH x AS (DELETE FROM media_ref
    WHERE owner_module = 'assessment' AND owner_type = 'PRACTICE_SET' AND owner_id IN
          (SELECT id FROM self_study_set WHERE learner_id = (SELECT uid FROM subject)) RETURNING 1)
INSERT INTO changed SELECT 'media_ref of own practice sets deleted', count(*) FROM x;
WITH x AS (DELETE FROM self_study_mock WHERE learner_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'self_study_mock deleted', count(*) FROM x;
WITH x AS (DELETE FROM self_study_run_choice WHERE run_id IN
    (SELECT id FROM self_study_run WHERE learner_id = (SELECT uid FROM subject)) RETURNING 1)
INSERT INTO changed SELECT 'self_study_run_choice deleted', count(*) FROM x;
WITH x AS (DELETE FROM self_study_run_answer WHERE run_id IN
    (SELECT id FROM self_study_run WHERE learner_id = (SELECT uid FROM subject)) RETURNING 1)
INSERT INTO changed SELECT 'self_study_run_answer deleted', count(*) FROM x;
WITH x AS (DELETE FROM self_study_run WHERE learner_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'self_study_run deleted', count(*) FROM x;
WITH x AS (DELETE FROM self_study_set WHERE learner_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'self_study_set deleted', count(*) FROM x;
WITH x AS (DELETE FROM question_set_share WHERE user_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'question_set_share received deleted', count(*) FROM x;
WITH x AS (DELETE FROM live_challenge_ticket WHERE person_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'live_challenge_ticket deleted', count(*) FROM x;

-- Exam papers and classes: scores stay in the teacher's records; typed words and devices do not.
WITH x AS (UPDATE exam_attempt_answer SET response = jsonb_set(response, '{text}', '"[erased]"')
    WHERE attempt_id IN (SELECT id FROM attempts)
      AND response->>'text' <> '' AND response->>'text' <> '[erased]' RETURNING 1)
INSERT INTO changed SELECT 'exam_attempt_answer typed text erased', count(*) FROM x;
WITH x AS (UPDATE exam_grade_item SET feedback = NULL
    WHERE feedback IS NOT NULL AND grade_id IN
          (SELECT id FROM exam_grade WHERE attempt_id IN (SELECT id FROM attempts)) RETURNING 1)
INSERT INTO changed SELECT 'exam_grade_item feedback erased', count(*) FROM x;
WITH x AS (UPDATE exam_grade SET reason = '[erased]'
    WHERE attempt_id IN (SELECT id FROM attempts) AND reason <> '[erased]' RETURNING 1)
INSERT INTO changed SELECT 'exam_grade reason erased', count(*) FROM x;
WITH x AS (UPDATE exam_attempt_event SET client_address = NULL, user_agent = NULL
    WHERE attempt_id IN (SELECT id FROM attempts)
      AND (client_address IS NOT NULL OR user_agent IS NOT NULL) RETURNING 1)
INSERT INTO changed SELECT 'exam_attempt_event address and browser cleared', count(*) FROM x;
WITH x AS (UPDATE exam_attempt_binding SET device_hash = NULL, session_id = NULL, updated_at = now()
    WHERE attempt_id IN (SELECT id FROM attempts)
      AND (device_hash IS NOT NULL OR session_id IS NOT NULL) RETURNING 1)
INSERT INTO changed SELECT 'exam_attempt_binding device cleared', count(*) FROM x;
WITH x AS (DELETE FROM exam_device_lock WHERE student_id = (SELECT uid FROM subject) RETURNING 1)
INSERT INTO changed SELECT 'exam_device_lock deleted', count(*) FROM x;
WITH x AS (UPDATE exam_device_event
      SET device_hash = NULL, session_id = NULL,
          reason = CASE WHEN reason IS NULL THEN NULL ELSE '[erased]' END
    WHERE student_id = (SELECT uid FROM subject)
      AND (device_hash IS NOT NULL OR session_id IS NOT NULL OR reason <> '[erased]') RETURNING 1)
INSERT INTO changed SELECT 'exam_device_event device and reason cleared', count(*) FROM x;
WITH x AS (UPDATE exam_round_participant SET alias = NULL
    WHERE student_id = (SELECT uid FROM subject) AND alias IS NOT NULL RETURNING 1)
INSERT INTO changed SELECT 'exam_round_participant alias cleared', count(*) FROM x;
WITH x AS (UPDATE exam_round_event SET reason = '[erased]'
    WHERE student_id = (SELECT uid FROM subject) AND reason <> '[erased]' RETURNING 1)
INSERT INTO changed SELECT 'exam_round_event reason erased', count(*) FROM x;
WITH x AS (DELETE FROM exam_round_student t
    WHERE t.student_id = (SELECT uid FROM subject)
      AND EXISTS (SELECT 1 FROM exam_round r WHERE r.id = t.round_id
                     AND r.state IN ('DRAFT', 'SCHEDULED', 'OPEN'))
      AND NOT EXISTS (SELECT 1 FROM exam_round_participant p
                       WHERE p.round_id = t.round_id AND p.student_id = t.student_id) RETURNING 1)
INSERT INTO changed SELECT 'exam_round_student not started removed', count(*) FROM x;
WITH x AS (UPDATE teaching_class_member SET removed_at = now()
    WHERE student_id = (SELECT uid FROM subject) AND removed_at IS NULL RETURNING 1)
INSERT INTO changed SELECT 'teaching_class_member left their classes', count(*) FROM x;

-- A teacher's content stays, because students' work hangs on it. Only what is still running stops.
\if :close_teaching
WITH x AS (UPDATE exam_round
      SET closes_at = now(), due_at = least(due_at, now()), version = version + 1, updated_at = now()
    WHERE owner_id = (SELECT uid FROM subject) AND state = 'OPEN'
      AND (closes_at IS NULL OR closes_at > now()) RETURNING 1)
INSERT INTO changed SELECT 'exam_round open: closing now', count(*) FROM x;
WITH x AS (UPDATE exam_round SET state = 'CANCELLED', version = version + 1, updated_at = now()
    WHERE owner_id = (SELECT uid FROM subject) AND state = 'SCHEDULED' RETURNING 1)
INSERT INTO changed SELECT 'exam_round scheduled: cancelled', count(*) FROM x;
WITH x AS (UPDATE exam_round_link SET enabled = FALSE, retired_at = now()
    WHERE retired_at IS NULL AND round_id IN
          (SELECT id FROM exam_round WHERE owner_id = (SELECT uid FROM subject)) RETURNING 1)
INSERT INTO changed SELECT 'exam_round_link retired', count(*) FROM x;
WITH x AS (UPDATE live_challenge
      SET phase = 'CANCELLED', finished_at = now(), epoch = epoch + 1, paused = FALSE
    WHERE owner_id = (SELECT uid FROM subject) AND phase NOT IN ('FINISHED', 'CANCELLED') RETURNING 1)
INSERT INTO changed SELECT 'live_challenge cancelled', count(*) FROM x;
WITH x AS (UPDATE video_assignment SET cancelled_at = now(), version = version + 1
    WHERE owner_id = (SELECT uid FROM subject) AND cancelled_at IS NULL AND due_at > now() RETURNING 1)
INSERT INTO changed SELECT 'video_assignment cancelled', count(*) FROM x;
WITH x AS (UPDATE teaching_class_invite
      SET state = 'REVOKED', revoked_at = now(), version = version + 1
    WHERE state = 'PENDING' AND class_id IN
          (SELECT id FROM teaching_class WHERE owner_id = (SELECT uid FROM subject)) RETURNING 1)
INSERT INTO changed SELECT 'teaching_class_invite revoked', count(*) FROM x;
WITH x AS (UPDATE teaching_class SET archived_at = now(), version = version + 1, updated_at = now()
    WHERE owner_id = (SELECT uid FROM subject) AND archived_at IS NULL RETURNING 1)
INSERT INTO changed SELECT 'teaching_class archived', count(*) FROM x;
\endif

WITH x AS (UPDATE users
      SET email = NULL, display_name = 'Deleted account', status = 'DISABLED',
          email_verified_at = NULL, updated_at = now()
    WHERE id = (SELECT uid FROM subject)
      AND (email IS NOT NULL OR display_name <> 'Deleted account' OR status <> 'DISABLED'
           OR email_verified_at IS NOT NULL) RETURNING 1)
INSERT INTO changed SELECT 'users anonymised', count(*) FROM x;

INSERT INTO audit_event (occurred_at, actor_type, actor_id, action, aggregate_type, aggregate_id,
                         correlation_id)
SELECT now(), 'USER', CAST(operator_id AS text), 'user.personal-data-erased', 'User',
       CAST(uid AS text), request_ref
  FROM subject WHERE EXISTS (SELECT 1 FROM changed WHERE rows > 0);

SELECT step, rows FROM changed WHERE rows > 0 ORDER BY step;

-- A safety net: free text written by others may still name the person. Read these by hand.
CREATE TEMP TABLE mentions (found text, place text, rows bigint) ON COMMIT DROP;
DO $$
DECLARE
  c record;
BEGIN
  FOR c IN SELECT table_name, column_name FROM information_schema.columns
            WHERE table_schema = current_schema() AND table_name NOT LIKE 'databasechangelog%'
              AND data_type IN ('text', 'character varying', 'character', 'jsonb', 'ARRAY')
  LOOP
    EXECUTE format(
      'INSERT INTO mentions
         SELECT m.kind, %L, count(*) FROM %I t
           JOIN (SELECT ''email'' AS kind, marker FROM markers
                 UNION ALL SELECT ''name'', marker FROM names) m
             ON strpos(lower(CAST(t.%I AS text)), lower(m.marker)) > 0
          GROUP BY m.kind',
      c.table_name || '.' || c.column_name, c.table_name, c.column_name);
  END LOOP;
END $$;
SELECT found AS still_mentions, place, rows FROM mentions ORDER BY found, place;

\if :apply
  COMMIT;
  \echo APPLIED
\else
  ROLLBACK;
  \echo DRY RUN: nothing was changed. Add -v apply=1 to apply.
\endif
