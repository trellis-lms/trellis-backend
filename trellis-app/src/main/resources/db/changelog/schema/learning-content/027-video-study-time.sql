--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-027-video-study-time
--comment: A daily minutes goal on the learner, and the milliseconds of video watched on each study day.
--comment: The player's position saves add to the day's row in one upsert, served by the unique
--comment: constraint, which is also how a day is read. No foreign keys (ADR 0004).
ALTER TABLE video_learner ADD COLUMN daily_goal_minutes INTEGER NOT NULL DEFAULT 15;
ALTER TABLE video_learner ADD CONSTRAINT ck_video_learner_daily_goal
    CHECK (daily_goal_minutes BETWEEN 5 AND 240);

CREATE SEQUENCE video_study_day_id_seq INCREMENT BY 1;
CREATE TABLE video_study_day (
    id         BIGINT      DEFAULT nextval('video_study_day_id_seq') PRIMARY KEY,
    learner_id BIGINT      NOT NULL,
    study_date DATE        NOT NULL,
    watched_ms BIGINT      NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_video_study_day_learner_date UNIQUE (learner_id, study_date),
    CONSTRAINT ck_video_study_day_watched CHECK (watched_ms >= 0)
);
ALTER SEQUENCE video_study_day_id_seq OWNED BY video_study_day.id;

--rollback DROP TABLE video_study_day;
--rollback ALTER TABLE video_learner DROP CONSTRAINT ck_video_learner_daily_goal;
--rollback ALTER TABLE video_learner DROP COLUMN daily_goal_minutes;
