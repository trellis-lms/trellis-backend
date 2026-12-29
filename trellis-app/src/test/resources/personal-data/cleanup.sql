\set ON_ERROR_STOP on
-- The classes of this module share one database, and some run workers or count every row: take away
-- the hand-made rows that are only half a record, and the states no other test expects.
DELETE FROM identity_mail_job WHERE payload = 'sealed';
DELETE FROM video_assignment_class
 WHERE assignment_id IN (SELECT id FROM video_assignment WHERE lesson_id = 900000);
DELETE FROM video_assignment WHERE lesson_id = 900000;
DELETE FROM live_challenge WHERE question_set_id = 900000;
DELETE FROM live_challenge_ticket WHERE challenge_id = 900000;
DELETE FROM media_ref WHERE media_id IN (SELECT id FROM media WHERE object_key LIKE 'media/%/fixture');
DELETE FROM media WHERE object_key LIKE 'media/%/fixture';
DELETE FROM video_transcript_translation WHERE transcript_id >= 900000;
DELETE FROM video_library_entry WHERE youtube_video_id = 'markervideo';
DELETE FROM video_source WHERE youtube_video_id = 'markervideo';
DELETE FROM outbox_event WHERE topic = 'x';
DELETE FROM idempotency_record WHERE scope = 'fixture';
DELETE FROM role_grant WHERE user_id = :operator;
-- An erased account has no address and no sign-in identity, which sign-in tests count as a fault.
UPDATE users SET email = 'erased.' || id || '@example.test'
 WHERE email IS NULL AND id IN (:student, :teacher);
