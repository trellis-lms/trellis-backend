--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-016-guest-retention-index runInTransaction:false
--comment: The daily sweep and clearing of guest details read the guests not yet cleared, oldest first (docs/tasks/TL-213). Built concurrently; dropped first, so a run that failed part way can be run again.
DROP INDEX CONCURRENTLY IF EXISTS ix_exam_round_guest_uncleared;
CREATE INDEX CONCURRENTLY ix_exam_round_guest_uncleared
    ON exam_round_guest (created_at) WHERE cleared_at IS NULL;
--rollback DROP INDEX CONCURRENTLY IF EXISTS ix_exam_round_guest_uncleared;
