--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-035-transcript-request-limit
--comment: How many new transcripts one person may have queued per UTC day, and the count of each. The
--comment: history gets an entry that names neither a source nor an account.
ALTER TABLE caption_source_policy ADD COLUMN daily_requests_per_user INTEGER NOT NULL DEFAULT 30;
ALTER TABLE caption_source_policy ADD CONSTRAINT ck_caption_source_policy_requests
    CHECK (daily_requests_per_user >= 0);

CREATE SEQUENCE video_transcript_request_usage_id_seq INCREMENT BY 1;
CREATE TABLE video_transcript_request_usage (
    id        BIGINT  DEFAULT nextval('video_transcript_request_usage_id_seq') PRIMARY KEY,
    user_id   BIGINT  NOT NULL,
    usage_day DATE    NOT NULL,
    requests  INTEGER NOT NULL,
    CONSTRAINT uq_video_transcript_request_usage UNIQUE (user_id, usage_day)
);
ALTER SEQUENCE video_transcript_request_usage_id_seq OWNED BY video_transcript_request_usage.id;

ALTER TABLE caption_source_change DROP CONSTRAINT ck_caption_source_change_subject;
ALTER TABLE caption_source_change ADD CONSTRAINT ck_caption_source_change_subject CHECK (
    CASE WHEN kind = 'REQUEST_LIMIT' THEN source IS NULL AND provider IS NULL
         ELSE (source IS NULL) <> (provider IS NULL) END);
--rollback DELETE FROM caption_source_change WHERE kind = 'REQUEST_LIMIT';
--rollback ALTER TABLE caption_source_change DROP CONSTRAINT ck_caption_source_change_subject;
--rollback ALTER TABLE caption_source_change ADD CONSTRAINT ck_caption_source_change_subject CHECK ((source IS NULL) <> (provider IS NULL));
--rollback DROP TABLE video_transcript_request_usage;
--rollback ALTER TABLE caption_source_policy DROP COLUMN daily_requests_per_user;

--changeset tam.nguyenthanh:learning-content-035-availability-source
--comment: The video availability check is a paid call too, so it takes the same caps: $0.05 a day.
INSERT INTO caption_source_setting (source, position, enabled, daily_cost_cap_micros)
SELECT 'AVAILABILITY', COALESCE(MAX(position), 0) + 1, TRUE, 50000 FROM caption_source_setting;
--rollback DELETE FROM caption_source_change WHERE source = 'AVAILABILITY';
--rollback DELETE FROM caption_source_reservation WHERE source = 'AVAILABILITY';
--rollback DELETE FROM caption_source_usage WHERE source = 'AVAILABILITY';
--rollback DELETE FROM caption_source_setting WHERE source = 'AVAILABILITY';

--changeset tam.nguyenthanh:learning-content-035-availability-due
--comment: A check the daily cap turned away is asked again from this instant, by the same sweep that
--comment: asks for sorting and rechecks.
ALTER TABLE video_source ADD COLUMN availability_due_at TIMESTAMPTZ;
--rollback ALTER TABLE video_source DROP COLUMN availability_due_at;

--changeset tam.nguyenthanh:learning-content-035-sort-worker-reads-keys
--comment: The availability check pays with the account an admin connected, so the sorting worker reads
--comment: it back too. The permission is service only, so no person gets it with the role.
INSERT INTO role_permission (role_id, permission)
SELECT r.id, 'caption-source-key:read' FROM role r
 WHERE r.tenant_id IS NULL AND r.name = 'video-sort-worker'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'caption-source-key:read' AND role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'video-sort-worker');
