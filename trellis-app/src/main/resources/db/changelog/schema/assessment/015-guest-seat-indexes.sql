--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-015-guest-seat-indexes runInTransaction:false
--comment: A guest's seat is unique like a student's. Built concurrently so attempts are not blocked; each index is dropped first, so a run that failed part way can be run again.
DROP INDEX CONCURRENTLY IF EXISTS ux_exam_round_participant_guest;
CREATE UNIQUE INDEX CONCURRENTLY ux_exam_round_participant_guest
    ON exam_round_participant (round_id, guest_id) WHERE guest_id IS NOT NULL;
DROP INDEX CONCURRENTLY IF EXISTS ux_exam_attempt_guest_number;
CREATE UNIQUE INDEX CONCURRENTLY ux_exam_attempt_guest_number
    ON exam_attempt (round_id, guest_id, number) WHERE guest_id IS NOT NULL;
DROP INDEX CONCURRENTLY IF EXISTS ux_exam_attempt_guest_running;
CREATE UNIQUE INDEX CONCURRENTLY ux_exam_attempt_guest_running
    ON exam_attempt (round_id, guest_id) WHERE guest_id IS NOT NULL AND state = 'RUNNING';
DROP INDEX CONCURRENTLY IF EXISTS ix_exam_attempt_guest;
CREATE INDEX CONCURRENTLY ix_exam_attempt_guest
    ON exam_attempt (guest_id, round_id) WHERE guest_id IS NOT NULL;
--rollback DROP INDEX CONCURRENTLY IF EXISTS ix_exam_attempt_guest;
--rollback DROP INDEX CONCURRENTLY IF EXISTS ux_exam_attempt_guest_running;
--rollback DROP INDEX CONCURRENTLY IF EXISTS ux_exam_attempt_guest_number;
--rollback DROP INDEX CONCURRENTLY IF EXISTS ux_exam_round_participant_guest;
