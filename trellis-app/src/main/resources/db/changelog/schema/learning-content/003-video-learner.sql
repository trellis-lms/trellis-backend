--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-003-video-learner
--comment: The learner of the video feature, one row per Actor.id() (subject: a native decimal id or
--comment: oidc-user:<sha256>), so native and external principals both own study data, time zone and
--comment: review limits without coupling learning-content to identity
--comment: (docs/tasks/TL-7/plan-video-learner-account-and-progress.md). subject is unique because the row
--comment: is created on first use with ON CONFLICT DO NOTHING; version is the optimistic lock.
--comment: subject stays a string until phase L3 replaces it with a foreign key to users (ADR 0013).
CREATE SEQUENCE video_learner_id_seq INCREMENT BY 1;
CREATE TABLE video_learner (
    id                 BIGINT       DEFAULT nextval('video_learner_id_seq') PRIMARY KEY,
    subject            VARCHAR(200) NOT NULL,
    time_zone          VARCHAR(64)  NOT NULL,
    daily_new_limit    INTEGER      NOT NULL DEFAULT 20,
    daily_review_limit INTEGER      NOT NULL DEFAULT 200,
    current_streak     INTEGER      NOT NULL DEFAULT 0,
    longest_streak     INTEGER      NOT NULL DEFAULT 0,
    last_study_date    DATE,
    created_at         TIMESTAMPTZ  NOT NULL,
    updated_at         TIMESTAMPTZ  NOT NULL,
    version            BIGINT       NOT NULL,
    CONSTRAINT uq_video_learner_subject UNIQUE (subject),
    CONSTRAINT ck_video_learner_limits CHECK (
        daily_new_limit BETWEEN 0 AND 500 AND daily_review_limit BETWEEN 0 AND 2000),
    CONSTRAINT ck_video_learner_streaks CHECK (
        current_streak >= 0 AND longest_streak >= current_streak)
);
ALTER SEQUENCE video_learner_id_seq OWNED BY video_learner.id;

-- video_transcript_translation is created before this table, so its key to the learner is added here.
-- No index: the column is only read back with the translation row, never searched by learner.
ALTER TABLE video_transcript_translation
    ADD CONSTRAINT fk_video_transcript_translation_contributed_by_learner_id
    FOREIGN KEY (contributed_by_learner_id) REFERENCES video_learner (id);
--rollback ALTER TABLE video_transcript_translation DROP CONSTRAINT fk_video_transcript_translation_contributed_by_learner_id;
--rollback DROP TABLE video_learner;
