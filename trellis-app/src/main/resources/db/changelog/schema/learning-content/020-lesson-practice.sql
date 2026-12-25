--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-020-lesson-practice
--comment: Students work through an assigned video lesson (docs/tasks/TL-197): one row of figures per
--comment: key sentence and student, and the client's answer id on the practice answer, so an answer sent
--comment: again counts once. No column holds audio, a recording or the typed text of a lesson sentence.
--comment: No foreign keys (ADR 0004).
CREATE SEQUENCE video_assignment_sentence_id_seq INCREMENT BY 1;
CREATE TABLE video_assignment_sentence (
    id              BIGINT      DEFAULT nextval('video_assignment_sentence_id_seq') PRIMARY KEY,
    assignment_id   BIGINT      NOT NULL,
    student_id      BIGINT      NOT NULL,
    cue_index       INTEGER     NOT NULL,
    watched_at      TIMESTAMPTZ,
    self_rating     VARCHAR(8),
    shadow_tries    INTEGER     NOT NULL DEFAULT 0,
    dictation_best  INTEGER,
    dictation_tries INTEGER     NOT NULL DEFAULT 0,
    updated_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_video_assignment_sentence_cue CHECK (cue_index >= 0),
    CONSTRAINT ck_video_assignment_sentence_rating CHECK (self_rating IN ('HARD', 'OK', 'GOOD')),
    CONSTRAINT ck_video_assignment_sentence_score CHECK (dictation_best BETWEEN 0 AND 100),
    CONSTRAINT ck_video_assignment_sentence_shadow
        CHECK (shadow_tries >= 0 AND (self_rating IS NULL) = (shadow_tries = 0)),
    CONSTRAINT ck_video_assignment_sentence_dictation
        CHECK (dictation_tries >= 0 AND (dictation_best IS NULL) = (dictation_tries = 0))
);
ALTER SEQUENCE video_assignment_sentence_id_seq OWNED BY video_assignment_sentence.id;
CREATE UNIQUE INDEX ux_video_assignment_sentence
    ON video_assignment_sentence (assignment_id, student_id, cue_index);

ALTER TABLE video_practice_answer ADD COLUMN client_answer_id VARCHAR(64);
CREATE UNIQUE INDEX ux_video_practice_answer_client
    ON video_practice_answer (learner_id, client_answer_id) WHERE client_answer_id IS NOT NULL;
--rollback DROP INDEX ux_video_practice_answer_client;
--rollback ALTER TABLE video_practice_answer DROP COLUMN client_answer_id;
--rollback DROP TABLE video_assignment_sentence;
