--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-004-video-practice-answer
--comment: Every answered practice exercise of the video feature, append-only, kept for progress, review
--comment: scheduling and lesson building (docs/tasks/TL-7). Only answered exercises are written.
--comment: learner_id is video_learner.id; study_date is the learner's local day at answer time, stored
--comment: because the time zone can change later. The two indexes are the planned read paths of the
--comment: progress screens: a learner's history newest first, and per video (latest answer per segment).
--comment: learner_id and transcript_id are foreign keys (ADR 0013). learner_id is the leading column of
--comment: both indexes; transcript_id (nullable) has no read path, so it gets no index.
CREATE SEQUENCE video_practice_answer_id_seq INCREMENT BY 1;
CREATE TABLE video_practice_answer (
    id               BIGINT        DEFAULT nextval('video_practice_answer_id_seq') PRIMARY KEY,
    learner_id       BIGINT        NOT NULL,
    youtube_video_id VARCHAR(11)   NOT NULL,
    transcript_id    BIGINT,
    language         VARCHAR(35)   NOT NULL,
    exercise_kind    VARCHAR(32)   NOT NULL,
    segment_start_ms BIGINT        NOT NULL,
    segment_end_ms   BIGINT        NOT NULL,
    sentence         VARCHAR(1000) NOT NULL,
    answers          JSONB         NOT NULL,
    correct_count    INTEGER       NOT NULL,
    total_count      INTEGER       NOT NULL,
    score            INTEGER       NOT NULL,
    answered_at      TIMESTAMPTZ   NOT NULL,
    study_date       DATE          NOT NULL,
    CONSTRAINT fk_video_practice_answer_learner_id FOREIGN KEY (learner_id) REFERENCES video_learner (id),
    CONSTRAINT fk_video_practice_answer_transcript_id
        FOREIGN KEY (transcript_id) REFERENCES video_transcript (id),
    CONSTRAINT ck_video_practice_answer_kind CHECK (
        exercise_kind IN ('FILL_BLANK', 'DICTATION', 'SHADOWING')),
    CONSTRAINT ck_video_practice_answer_segment CHECK (
        segment_start_ms >= 0 AND segment_end_ms > segment_start_ms),
    CONSTRAINT ck_video_practice_answer_counts CHECK (
        correct_count >= 0 AND total_count >= correct_count AND score BETWEEN 0 AND 100),
    CONSTRAINT ck_video_practice_answer_answers CHECK (jsonb_typeof(answers) = 'array')
);
ALTER SEQUENCE video_practice_answer_id_seq OWNED BY video_practice_answer.id;
CREATE INDEX ix_video_practice_answer_learner
    ON video_practice_answer (learner_id, answered_at DESC, id DESC);
CREATE INDEX ix_video_practice_answer_learner_video
    ON video_practice_answer (learner_id, youtube_video_id, answered_at DESC);
--rollback DROP TABLE video_practice_answer;
