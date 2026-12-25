--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-014-guest-seat-validate
--comment: Checks the rows written before 013. Validation takes a lock that lets attempts be read and written while it scans.
ALTER TABLE exam_round_participant VALIDATE CONSTRAINT ck_exam_round_participant_seat;
ALTER TABLE exam_round_participant VALIDATE CONSTRAINT ck_exam_round_participant_entry;
ALTER TABLE exam_round_participant VALIDATE CONSTRAINT ck_exam_round_participant_guest_entry;
ALTER TABLE exam_attempt VALIDATE CONSTRAINT ck_exam_attempt_seat;
ALTER TABLE exam_round_event VALIDATE CONSTRAINT ck_exam_round_event_seat;
--rollback SELECT 1;
