--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-034-practice-run-answer
--comment: The server marks every answer of a practice run; each answer and each chosen option is a row.
--comment: No foreign keys (ADR 0004): the application deletes them with their set or learner.
CREATE SEQUENCE self_study_run_answer_id_seq INCREMENT BY 1;
CREATE TABLE self_study_run_answer (
    id          BIGINT         DEFAULT nextval('self_study_run_answer_id_seq') PRIMARY KEY,
    run_id      BIGINT         NOT NULL,
    position    INTEGER        NOT NULL,
    question_id VARCHAR(10)    NOT NULL,
    typed       VARCHAR(10000),
    mark        VARCHAR(10)    NOT NULL,
    is_known    BOOLEAN        NOT NULL,
    CONSTRAINT ck_self_study_run_answer_position CHECK (position >= 0),
    CONSTRAINT ck_self_study_run_answer_mark CHECK (mark IN ('CORRECT','PARTIAL','WRONG','SELF_CHECK'))
);
ALTER SEQUENCE self_study_run_answer_id_seq OWNED BY self_study_run_answer.id;
CREATE UNIQUE INDEX ux_self_study_run_answer ON self_study_run_answer (run_id, position);

CREATE SEQUENCE self_study_run_choice_id_seq INCREMENT BY 1;
CREATE TABLE self_study_run_choice (
    id        BIGINT      DEFAULT nextval('self_study_run_choice_id_seq') PRIMARY KEY,
    run_id    BIGINT      NOT NULL,
    position  INTEGER     NOT NULL,
    choice_id VARCHAR(10) NOT NULL
);
ALTER SEQUENCE self_study_run_choice_id_seq OWNED BY self_study_run_choice.id;
CREATE UNIQUE INDEX ux_self_study_run_choice ON self_study_run_choice (run_id, position, choice_id);
--rollback DROP TABLE self_study_run_choice;
--rollback DROP TABLE self_study_run_answer;
