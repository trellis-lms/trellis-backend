--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-028-public-video
--comment: The public video list lives on video_source, already one row per video: availability on
--comment: YouTube (null is unknown and is never listed), the transcript the list opens, the groups the
--comment: worker sorts it into, the admin's hide, and how many learners keep it. learner_count is a
--comment: counter the library's add and remove statements maintain, because the default order would
--comment: otherwise aggregate every library row on every page. The partial indexes serve that order,
--comment: the admin's hidden list and the videos still waiting to ask for sorting.
ALTER TABLE video_source
    ADD COLUMN duration_seconds      INTEGER,
    ADD COLUMN privacy               VARCHAR(16),
    ADD COLUMN embeddable            BOOLEAN,
    ADD COLUMN age_restricted        BOOLEAN,
    ADD COLUMN public_transcript_id  BIGINT,
    ADD COLUMN listed_at             TIMESTAMPTZ,
    ADD COLUMN sort_requested_at     TIMESTAMPTZ,
    ADD COLUMN kind                  VARCHAR(16),
    ADD COLUMN topic                 VARCHAR(32),
    ADD COLUMN level                 VARCHAR(2),
    ADD COLUMN learner_count         INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN hidden                BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN visibility_reason     VARCHAR(500),
    ADD COLUMN visibility_changed_at TIMESTAMPTZ;
CREATE INDEX ix_video_source_public
    ON video_source (learner_count DESC, listed_at DESC, id DESC)
 WHERE public_transcript_id IS NOT NULL AND privacy = 'PUBLIC' AND embeddable
   AND NOT age_restricted AND title IS NOT NULL AND NOT hidden;
CREATE INDEX ix_video_source_hidden
    ON video_source (visibility_changed_at DESC, id DESC) WHERE hidden;
CREATE INDEX ix_video_source_unsorted
    ON video_source (id) WHERE sort_requested_at IS NULL AND public_transcript_id IS NOT NULL;
--rollback DROP INDEX ix_video_source_unsorted;
--rollback DROP INDEX ix_video_source_hidden;
--rollback DROP INDEX ix_video_source_public;
--rollback ALTER TABLE video_source DROP COLUMN duration_seconds, DROP COLUMN privacy, DROP COLUMN embeddable, DROP COLUMN age_restricted, DROP COLUMN public_transcript_id, DROP COLUMN listed_at, DROP COLUMN sort_requested_at, DROP COLUMN kind, DROP COLUMN topic, DROP COLUMN level, DROP COLUMN learner_count, DROP COLUMN hidden, DROP COLUMN visibility_reason, DROP COLUMN visibility_changed_at;
