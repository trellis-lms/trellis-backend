\set ON_ERROR_STOP on
-- A guest who sat an exam through its link, with a copy of another person's paper.
INSERT INTO exam_round_link (round_id, code, enabled, created_by, created_at)
VALUES (:round, 'YY' || upper(translate(substr(md5(CAST(:round AS text)), 1, 4), '01', 'GH')),
        TRUE, :teacher, now())
RETURNING id AS link \gset
INSERT INTO exam_round_guest (round_id, link_id, created_at, last_seen_at, name, email, token_hash)
VALUES (:round, :link, now(), now(), :'name', :'email', md5(:'email') || md5(:'name'))
RETURNING id AS guest \gset
INSERT INTO exam_round_participant (round_id, guest_id, entry, alias, created_at)
VALUES (:round, :guest, 'LINK', :'name', now());
INSERT INTO exam_attempt (round_id, guest_id, number, state, question_set_revision, started_at,
    handed_in_at, hand_in_kind, leave_count, version, created_at, updated_at)
SELECT :round, :guest, 1, state, question_set_revision, started_at, handed_in_at, hand_in_kind, 0,
       1, created_at, updated_at
  FROM exam_attempt WHERE id = :model_attempt
RETURNING id AS attempt \gset
INSERT INTO exam_attempt_answer (attempt_id, question_revision_id, response, version, saved_at)
VALUES (:attempt, 900000, jsonb_build_object('text', 'I am ' || :'name'), 1, now());
INSERT INTO exam_grade (attempt_id, number, score, max_score, pending_count, reason, created_at)
VALUES (:attempt, 1, 1, 2, 0, 'for ' || :'name', now())
RETURNING id AS grade \gset
INSERT INTO exam_grade_item (grade_id, question_revision_id, points, max_points, feedback)
VALUES (:grade, 900000, 1, 2, 'Well done ' || :'name');
INSERT INTO exam_attempt_event (attempt_id, kind, client_address, user_agent, created_at)
VALUES (:attempt, 'START', :'ip', :'agent', now());
INSERT INTO exam_attempt_binding (attempt_id, device_hash, created_at, updated_at)
VALUES (:attempt, :'device', now(), now());
INSERT INTO exam_device_lock (device_hash, guest_id, acquired_at, expires_at)
VALUES (:'device', :guest, now(), now() + interval '1 hour');
INSERT INTO exam_device_event (attempt_id, round_id, guest_id, kind, device_hash, reason, created_at)
VALUES (:attempt, :round, :guest, 'RECOVERY', :'device', 'asked by ' || :'name', now());
INSERT INTO exam_round_event (round_id, actor_id, action, guest_id, reason, created_at)
VALUES (:round, :teacher, 'REOPEN', :guest, 'for ' || :'name', now());
INSERT INTO inbox_item (recipient_id, kind, subject, target_type, target_id, dedupe_key,
                        occurred_at, created_at)
VALUES (:teacher, 'HAND_IN', :'name', 'EXAM_ATTEMPT', :attempt, CAST(:attempt AS text), now(), now());
INSERT INTO outbox_event (event_id, event_type, aggregate_type, aggregate_id, partition_key, shard,
                          topic, payload, status, published_at)
VALUES (gen_random_uuid(), 'notification.inbox-delivery.requested', 'ExamAttempt', '1', '1', 0, 'x',
        jsonb_build_object('kind', 'HAND_IN', 'targetId', CAST(:attempt AS text), 'subject', CAST(:'name' AS text)),
        'PUBLISHED', now());
INSERT INTO idempotency_record (scope, idem_key, status, response, created_at, updated_at, expires_at)
VALUES ('fixture', 'guest/' || :guest, 'COMPLETED', '{"email":"' || :'email' || '"}', now(), now(),
        now() + interval '1 day');
