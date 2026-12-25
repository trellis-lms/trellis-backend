--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-021-lesson-reminders-deck
--comment: Reminders a teacher sends for a video assignment, and the review deck of a lesson's words
--comment: (docs/tasks/TL-197). lesson_title is copied onto the card so the deck keeps its name. No
--comment: foreign keys (ADR 0004).
CREATE SEQUENCE video_assignment_reminder_id_seq INCREMENT BY 1;
CREATE TABLE video_assignment_reminder (
    id            BIGINT       DEFAULT nextval('video_assignment_reminder_id_seq') PRIMARY KEY,
    assignment_id BIGINT       NOT NULL,
    text          VARCHAR(500) NOT NULL,
    sent_by       BIGINT       NOT NULL,
    sent_at       TIMESTAMPTZ  NOT NULL,
    recipient_ids JSONB        NOT NULL,
    CONSTRAINT ck_video_assignment_reminder_recipients
        CHECK (jsonb_typeof(recipient_ids) = 'array')
);
ALTER SEQUENCE video_assignment_reminder_id_seq OWNED BY video_assignment_reminder.id;
CREATE INDEX ix_video_assignment_reminder ON video_assignment_reminder (assignment_id, id);

ALTER TABLE review_card ADD COLUMN lesson_id BIGINT;
ALTER TABLE review_card ADD COLUMN lesson_title VARCHAR(160);
ALTER TABLE review_card DROP CONSTRAINT ck_review_card_deck;
ALTER TABLE review_card ADD CONSTRAINT ck_review_card_deck
    CHECK (deck_kind IN ('OWN', 'VIDEO', 'LESSON'));
ALTER TABLE review_card ADD CONSTRAINT ck_review_card_lesson
    CHECK ((deck_kind = 'LESSON') = (lesson_id IS NOT NULL));
--rollback UPDATE review_card SET deck_kind = 'OWN', lesson_id = NULL, lesson_title = NULL WHERE deck_kind = 'LESSON';
--rollback ALTER TABLE review_card DROP CONSTRAINT ck_review_card_lesson;
--rollback ALTER TABLE review_card DROP CONSTRAINT ck_review_card_deck;
--rollback ALTER TABLE review_card ADD CONSTRAINT ck_review_card_deck CHECK (deck_kind IN ('OWN', 'VIDEO'));
--rollback ALTER TABLE review_card DROP COLUMN lesson_title;
--rollback ALTER TABLE review_card DROP COLUMN lesson_id;
--rollback DROP TABLE video_assignment_reminder;
