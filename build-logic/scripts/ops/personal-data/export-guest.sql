-- Prints what is held about guests who sat under one address, as JSON, without scores or answer
-- keys (the teacher releases those). Procedure: docs/guide/personal-data.md.
--
--   psql "$DB_URL" -v email=<address> -f export-guest.sql > guest.json
\set ON_ERROR_STOP on
\set QUIET on
\pset format unaligned
\pset tuples_only on

BEGIN TRANSACTION ISOLATION LEVEL REPEATABLE READ READ ONLY;
SELECT coalesce(jsonb_pretty(jsonb_agg(jsonb_build_object(
    'name', g.name, 'email', g.email, 'exam', r.name, 'registeredAt', g.created_at,
    'lastSeenAt', g.last_seen_at,
    'papers', (SELECT jsonb_agg(jsonb_build_object(
          'startedAt', a.started_at, 'handedInAt', a.handed_in_at,
          'myAnswers', (SELECT jsonb_agg(n.response ORDER BY n.id) FROM exam_attempt_answer n
                         WHERE n.attempt_id = a.id),
          'activity', (SELECT jsonb_agg(jsonb_build_object(
                'kind', e.kind, 'at', e.created_at, 'clientAddress', host(e.client_address),
                'userAgent', e.user_agent) ORDER BY e.id)
              FROM exam_attempt_event e WHERE e.attempt_id = a.id)) ORDER BY a.id)
        FROM exam_attempt a WHERE a.guest_id = g.id)) ORDER BY g.id)), '[]')
  FROM exam_round_guest g JOIN exam_round r ON r.id = g.round_id
 WHERE lower(g.email) = lower(btrim(:'email'));
COMMIT;
