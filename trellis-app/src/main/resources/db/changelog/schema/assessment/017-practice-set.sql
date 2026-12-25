--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-017-practice-set
--comment: A student's own question sets and each practice of them. The questions of a set are kept with their ids, so an edited question starts over; activity_at orders the list by the later of the last save and the last practice. A run is stored once per client id. No foreign keys (ADR 0004): the application deletes a set's runs with it.
CREATE SEQUENCE self_study_set_id_seq INCREMENT BY 1;
CREATE TABLE self_study_set (
    id                   BIGINT       DEFAULT nextval('self_study_set_id_seq') PRIMARY KEY,
    learner_id           BIGINT       NOT NULL,
    title                VARCHAR(120) NOT NULL,
    subject              VARCHAR(60)  NOT NULL,
    exam_text            TEXT         NOT NULL,
    questions            JSONB        NOT NULL,
    next_question_number INTEGER      NOT NULL,
    version              BIGINT       NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL,
    activity_at          TIMESTAMPTZ  NOT NULL,
    last_practised_at    TIMESTAMPTZ,
    best_score           INTEGER
);
ALTER SEQUENCE self_study_set_id_seq OWNED BY self_study_set.id;
CREATE INDEX ix_self_study_set_learner ON self_study_set (learner_id, activity_at DESC, id DESC);

CREATE SEQUENCE self_study_run_id_seq INCREMENT BY 1;
CREATE TABLE self_study_run (
    id            BIGINT       DEFAULT nextval('self_study_run_id_seq') PRIMARY KEY,
    set_id        BIGINT       NOT NULL,
    learner_id    BIGINT       NOT NULL,
    client_run_id VARCHAR(100) NOT NULL,
    score         INTEGER,
    outcomes      JSONB        NOT NULL,
    practised_at  TIMESTAMPTZ  NOT NULL,
    recorded_at   TIMESTAMPTZ  NOT NULL
);
ALTER SEQUENCE self_study_run_id_seq OWNED BY self_study_run.id;
CREATE UNIQUE INDEX ux_self_study_run_client ON self_study_run (learner_id, client_run_id);
CREATE INDEX ix_self_study_run_set ON self_study_run (set_id, practised_at DESC, id DESC);
--rollback DROP TABLE self_study_run;
--rollback DROP TABLE self_study_set;
