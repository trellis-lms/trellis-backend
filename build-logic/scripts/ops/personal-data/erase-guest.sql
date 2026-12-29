-- Erases what a guest of exam links left, for everyone who sat under one address.
-- Procedure: docs/guide/personal-data.md.
--
--   psql "$DB_URL" -v email=<address> -v operator_id=<your id> -v request_ref=<reference> \
--        [-v apply=1] -f erase-guest.sql
\set ON_ERROR_STOP on
\if :{?apply}
\else
  \set apply 0
\endif

BEGIN;
SET LOCAL lock_timeout = '10s';

CREATE TEMP TABLE subject ON COMMIT DROP AS
SELECT lower(btrim(:'email')) AS email,
       CAST(:'operator_id' AS bigint) AS operator_id,
       btrim(:'request_ref') AS request_ref;

DO $$
DECLARE
  s record;
BEGIN
  SELECT * INTO s FROM subject;
  IF NOT EXISTS (
       SELECT 1 FROM role_grant g
         JOIN role r ON r.id = g.role_id
         JOIN users u ON u.id = g.user_id
        WHERE g.user_id = s.operator_id AND u.status = 'ACTIVE'
          AND (g.expires_at IS NULL OR g.expires_at > now())
          AND (r.name = 'platform-admin' OR EXISTS (SELECT 1 FROM role_permission p
                 WHERE p.role_id = r.id AND p.permission = 'user:manage'))) THEN
    RAISE EXCEPTION 'REFUSED: operator_id must be an administrator';
  END IF;
  IF s.request_ref = '' OR length(s.request_ref) > 100 OR s.email = '' THEN
    RAISE EXCEPTION 'REFUSED: email and request_ref (up to 100 characters) are needed';
  END IF;
END $$;

CREATE TEMP TABLE guests ON COMMIT DROP AS
SELECT id FROM exam_round_guest WHERE lower(email) = (SELECT email FROM subject) FOR UPDATE;
CREATE TEMP TABLE attempts ON COMMIT DROP AS
SELECT id FROM exam_attempt WHERE guest_id IN (SELECT id FROM guests);
CREATE TEMP TABLE changed (step text, rows bigint) ON COMMIT DROP;

SELECT id AS guest_id, round_id, name, created_at FROM exam_round_guest
 WHERE id IN (SELECT id FROM guests) ORDER BY id;

WITH x AS (DELETE FROM outbox_event
    WHERE payload->>'kind' = 'HAND_IN'
      AND payload->>'targetId' IN (SELECT CAST(id AS text) FROM attempts) RETURNING 1)
INSERT INTO changed SELECT 'outbox_event deleted', count(*) FROM x;
WITH x AS (DELETE FROM idempotency_record r USING subject s
    WHERE strpos(lower(r.response), s.email) > 0 RETURNING 1)
INSERT INTO changed SELECT 'idempotency_record deleted', count(*) FROM x;
WITH x AS (UPDATE inbox_item SET subject = 'Deleted account'
    WHERE kind = 'HAND_IN' AND target_type = 'EXAM_ATTEMPT' AND subject <> 'Deleted account'
      AND target_id IN (SELECT id FROM attempts) RETURNING 1)
INSERT INTO changed SELECT 'inbox_item of others renamed', count(*) FROM x;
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
WITH x AS (DELETE FROM exam_device_lock WHERE guest_id IN (SELECT id FROM guests) RETURNING 1)
INSERT INTO changed SELECT 'exam_device_lock deleted', count(*) FROM x;
WITH x AS (UPDATE exam_device_event
      SET device_hash = NULL, session_id = NULL,
          reason = CASE WHEN reason IS NULL THEN NULL ELSE '[erased]' END
    WHERE guest_id IN (SELECT id FROM guests)
      AND (device_hash IS NOT NULL OR session_id IS NOT NULL OR reason <> '[erased]') RETURNING 1)
INSERT INTO changed SELECT 'exam_device_event device and reason cleared', count(*) FROM x;
WITH x AS (UPDATE exam_round_participant SET alias = NULL
    WHERE guest_id IN (SELECT id FROM guests) AND alias IS NOT NULL RETURNING 1)
INSERT INTO changed SELECT 'exam_round_participant alias cleared', count(*) FROM x;
WITH x AS (UPDATE exam_round_event SET reason = '[erased]'
    WHERE guest_id IN (SELECT id FROM guests) AND reason <> '[erased]' RETURNING 1)
INSERT INTO changed SELECT 'exam_round_event reason erased', count(*) FROM x;
WITH x AS (UPDATE exam_round_guest
      SET name = NULL, email = NULL, token_hash = NULL, cleared_at = now()
    WHERE id IN (SELECT id FROM guests) RETURNING 1)
INSERT INTO changed SELECT 'exam_round_guest cleared', count(*) FROM x;

INSERT INTO audit_event (occurred_at, actor_type, actor_id, action, aggregate_type, aggregate_id,
                         correlation_id)
SELECT now(), 'USER', CAST(s.operator_id AS text), 'guest.personal-data-erased', 'ExamGuest',
       CAST(g.id AS text), s.request_ref
  FROM subject s CROSS JOIN guests g;

SELECT step, rows FROM changed WHERE rows > 0 ORDER BY step;

\if :apply
  COMMIT;
  \echo APPLIED
\else
  ROLLBACK;
  \echo DRY RUN: nothing was changed. Add -v apply=1 to apply.
\endif
