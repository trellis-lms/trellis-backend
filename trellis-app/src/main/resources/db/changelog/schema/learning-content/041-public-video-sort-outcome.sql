--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-041-public-video-sort-outcome
--comment: How the sorting worker's last attempt ended, and who set the topic and the kind.
--comment: Every row that has a topic here has no recorded outcome: those topics were set before
--comment: outcomes were kept, by hand in production, so they count as an admin's choice and automatic
--comment: sorting leaves them alone.
ALTER TABLE video_source
    ADD COLUMN topic_choice VARCHAR(16) NOT NULL DEFAULT 'AUTOMATIC',
    ADD COLUMN kind_choice VARCHAR(16) NOT NULL DEFAULT 'AUTOMATIC',
    ADD COLUMN sort_outcome VARCHAR(20),
    ADD COLUMN sort_detail JSONB,
    ADD COLUMN sorted_at TIMESTAMPTZ,
    ADD COLUMN sort_queued_at TIMESTAMPTZ;
ALTER TABLE video_source
    ADD CONSTRAINT ck_video_source_topic_choice CHECK (topic_choice IN ('AUTOMATIC', 'ADMIN')),
    ADD CONSTRAINT ck_video_source_kind_choice CHECK (kind_choice IN ('AUTOMATIC', 'ADMIN')),
    ADD CONSTRAINT ck_video_source_sort_outcome CHECK (sort_outcome IS NULL OR sort_outcome IN
        ('SORTED', 'GUESSED', 'NOT_SORTABLE', 'FAILED'));
UPDATE video_source SET topic_choice = 'ADMIN', kind_choice = 'ADMIN' WHERE topic IS NOT NULL;
--rollback ALTER TABLE video_source DROP COLUMN topic_choice, DROP COLUMN kind_choice, DROP COLUMN sort_outcome, DROP COLUMN sort_detail, DROP COLUMN sorted_at, DROP COLUMN sort_queued_at;
