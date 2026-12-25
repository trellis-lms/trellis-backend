--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-026-practice-study-day
--comment: Practising an own question set keeps the study streak. The run lives in assessment; this module keeps only the day it counted, learner_id being video_learner.id like the other study-day tables. A day stays when the set is deleted.
CREATE SEQUENCE practice_study_day_id_seq INCREMENT BY 1;
CREATE TABLE practice_study_day (
    id         BIGINT DEFAULT nextval('practice_study_day_id_seq') PRIMARY KEY,
    learner_id BIGINT NOT NULL,
    study_date DATE   NOT NULL
);
ALTER SEQUENCE practice_study_day_id_seq OWNED BY practice_study_day.id;
CREATE UNIQUE INDEX ux_practice_study_day ON practice_study_day (learner_id, study_date);
--rollback DROP TABLE practice_study_day;
