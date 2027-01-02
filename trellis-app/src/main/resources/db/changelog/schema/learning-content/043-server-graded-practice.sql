--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-043-server-graded-practice
--comment: The server grades every typed practice answer against its own copy of the sentence. typed_text is
--comment: a dictation as typed; grader_version names the comparer's rules, so a later change can tell old
--comment: grades apart; review_card_id is the card a review exercise was done for, read back when the card
--comment: is rated. Each blank of a fill-in answer is a row of video_practice_blank: where it lies in the
--comment: sentence (UTF-16 offsets), the words there, what was typed and whether it was right. No
--comment: foreign keys (ADR 0004).
ALTER TABLE video_practice_answer ADD COLUMN typed_text VARCHAR(1000);
ALTER TABLE video_practice_answer ADD COLUMN grader_version VARCHAR(32);
ALTER TABLE video_practice_answer ADD COLUMN review_card_id BIGINT;
ALTER TABLE video_practice_answer ADD CONSTRAINT ck_video_practice_answer_typed_text CHECK (
    typed_text IS NULL OR exercise_kind = 'DICTATION');
CREATE INDEX ix_video_practice_answer_review_card
    ON video_practice_answer (learner_id, review_card_id, answered_at DESC, id DESC)
    WHERE review_card_id IS NOT NULL;

CREATE SEQUENCE video_practice_blank_id_seq INCREMENT BY 1;
CREATE TABLE video_practice_blank (
    id           BIGINT        DEFAULT nextval('video_practice_blank_id_seq') PRIMARY KEY,
    answer_id    BIGINT        NOT NULL,
    position     INTEGER       NOT NULL,
    start_offset INTEGER       NOT NULL,
    end_offset   INTEGER       NOT NULL,
    expected     VARCHAR(1000) NOT NULL,
    typed        VARCHAR(1000) NOT NULL,
    is_correct   BOOLEAN       NOT NULL,
    CONSTRAINT ck_video_practice_blank_position CHECK (position >= 0),
    CONSTRAINT ck_video_practice_blank_offsets CHECK (start_offset >= 0 AND end_offset > start_offset)
);
ALTER SEQUENCE video_practice_blank_id_seq OWNED BY video_practice_blank.id;
CREATE UNIQUE INDEX ux_video_practice_blank ON video_practice_blank (answer_id, position);
--rollback DROP TABLE video_practice_blank;
--rollback DROP SEQUENCE IF EXISTS video_practice_blank_id_seq;
--rollback DROP INDEX ix_video_practice_answer_review_card;
--rollback ALTER TABLE video_practice_answer DROP CONSTRAINT ck_video_practice_answer_typed_text;
--rollback ALTER TABLE video_practice_answer DROP COLUMN review_card_id;
--rollback ALTER TABLE video_practice_answer DROP COLUMN grader_version;
--rollback ALTER TABLE video_practice_answer DROP COLUMN typed_text;
