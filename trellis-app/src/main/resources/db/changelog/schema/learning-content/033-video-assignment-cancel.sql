--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-033-video-assignment-cancel
--comment: A teacher moves the due date of an assignment or cancels it (docs/tasks/TL-227). A
--comment: cancelled row stays with its progress; version guards the two writes against each other.
ALTER TABLE video_assignment ADD COLUMN cancelled_at TIMESTAMPTZ;
ALTER TABLE video_assignment ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
DROP INDEX ix_video_assignment_unopened;
CREATE INDEX ix_video_assignment_unopened ON video_assignment (opens_at)
    WHERE opened_at IS NULL AND cancelled_at IS NULL;

--rollback DROP INDEX ix_video_assignment_unopened;
--rollback CREATE INDEX ix_video_assignment_unopened ON video_assignment (opens_at) WHERE opened_at IS NULL;
--rollback ALTER TABLE video_assignment DROP COLUMN version;
--rollback ALTER TABLE video_assignment DROP COLUMN cancelled_at;
