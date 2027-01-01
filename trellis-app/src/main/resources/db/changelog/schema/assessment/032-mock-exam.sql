--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-032-mock-exam
--comment: Mock exams a student sits over their own set. Each keeps its questions with their keys as they were at the start, so a later edit changes neither the marking nor the history. Started once per client id. No foreign keys (ADR 0004): the application deletes a set's exams with it.
CREATE SEQUENCE self_study_mock_id_seq INCREMENT BY 1;
CREATE TABLE self_study_mock (
    id                BIGINT       DEFAULT nextval('self_study_mock_id_seq') PRIMARY KEY,
    set_id            BIGINT       NOT NULL,
    learner_id        BIGINT       NOT NULL,
    client_attempt_id VARCHAR(100) NOT NULL,
    settings          JSONB        NOT NULL,
    questions         JSONB        NOT NULL,
    answers           JSONB        NOT NULL,
    started_at        TIMESTAMPTZ  NOT NULL,
    deadline_at       TIMESTAMPTZ,
    submitted_at      TIMESTAMPTZ,
    score             NUMERIC(4, 2),
    right_count       INTEGER,
    marked_count      INTEGER
);
ALTER SEQUENCE self_study_mock_id_seq OWNED BY self_study_mock.id;
CREATE UNIQUE INDEX ux_self_study_mock_client ON self_study_mock (learner_id, client_attempt_id);
CREATE INDEX ix_self_study_mock_set ON self_study_mock (set_id, started_at DESC, id DESC);
--rollback DROP TABLE self_study_mock;
