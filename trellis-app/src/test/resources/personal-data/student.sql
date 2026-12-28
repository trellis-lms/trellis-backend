\set ON_ERROR_STOP on
-- What a student leaves in other people's records, beyond what the exam flow itself wrote.
INSERT INTO exam_attempt_event (attempt_id, kind, client_address, user_agent, created_at)
VALUES (:attempt, 'START', :'ip', :'agent', now());
INSERT INTO exam_attempt_binding (attempt_id, session_id, device_hash, created_at, updated_at)
VALUES (:attempt, 900000, :'device', now(), now())
ON CONFLICT (attempt_id) DO UPDATE SET device_hash = excluded.device_hash;
INSERT INTO exam_device_lock (device_hash, student_id, acquired_at, expires_at)
VALUES (:'device', :person, now(), now() + interval '1 hour');
INSERT INTO exam_device_event (attempt_id, round_id, student_id, kind, session_id, device_hash,
                               reason, created_at)
VALUES (:attempt, :round, :person, 'RECOVERY', 900000, :'device',
        'asked by ' || :'name', now());
UPDATE exam_round_participant SET alias = :'name' WHERE round_id = :round AND student_id = :person;
INSERT INTO exam_round_event (round_id, actor_id, action, student_id, reason, created_at)
VALUES (:round, :other_teacher, 'REOPEN', :person, 'for ' || :'name', now());
INSERT INTO exam_round_student (round_id, student_id) VALUES (:open_round, :person);
INSERT INTO inbox_item (recipient_id, kind, subject, target_type, target_id, dedupe_key,
                        occurred_at, created_at)
VALUES (:other_teacher, 'STUDENT_JOINED', :'name', 'CLASS', 1, :'invite', now(), now()),
       (:other_teacher, 'HAND_IN', :'name', 'EXAM_ATTEMPT', :attempt, CAST(:attempt AS text), now(),
        now())
ON CONFLICT (recipient_id, kind, dedupe_key) DO UPDATE SET subject = excluded.subject;
