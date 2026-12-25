--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-013-guest-seat
--comment: A seat of a round is a student's or a guest's, exactly one (docs/tasks/TL-213). Constraints are added unchecked so this transaction locks the tables only briefly; 014 checks the old rows. The rollback refuses while a guest holds a seat, because it cannot keep their paper.
ALTER TABLE exam_round_participant
    ALTER COLUMN student_id DROP NOT NULL,
    ADD COLUMN guest_id BIGINT,
    ADD COLUMN entry VARCHAR(16) NOT NULL DEFAULT 'AUDIENCE',
    ADD CONSTRAINT ck_exam_round_participant_seat
        CHECK (num_nonnulls(student_id, guest_id) = 1) NOT VALID,
    ADD CONSTRAINT ck_exam_round_participant_entry
        CHECK (entry IN ('AUDIENCE', 'LINK')) NOT VALID,
    ADD CONSTRAINT ck_exam_round_participant_guest_entry
        CHECK (guest_id IS NULL OR entry = 'LINK') NOT VALID;
ALTER TABLE exam_attempt
    ALTER COLUMN student_id DROP NOT NULL,
    ADD COLUMN guest_id BIGINT,
    ADD CONSTRAINT ck_exam_attempt_seat
        CHECK (num_nonnulls(student_id, guest_id) = 1) NOT VALID;
ALTER TABLE exam_round_event
    ADD COLUMN guest_id BIGINT,
    ADD CONSTRAINT ck_exam_round_event_seat
        CHECK (num_nonnulls(student_id, guest_id) <= 1) NOT VALID;
--rollback ALTER TABLE exam_round_event DROP CONSTRAINT ck_exam_round_event_seat, DROP COLUMN guest_id;
--rollback ALTER TABLE exam_attempt ALTER COLUMN student_id SET NOT NULL, DROP CONSTRAINT ck_exam_attempt_seat, DROP COLUMN guest_id;
--rollback ALTER TABLE exam_round_participant ALTER COLUMN student_id SET NOT NULL, DROP CONSTRAINT ck_exam_round_participant_seat, DROP CONSTRAINT ck_exam_round_participant_entry, DROP CONSTRAINT ck_exam_round_participant_guest_entry, DROP COLUMN entry, DROP COLUMN guest_id;
