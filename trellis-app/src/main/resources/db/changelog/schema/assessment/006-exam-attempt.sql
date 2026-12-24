--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-006-exam-attempt
--comment: Exam attempts: a student's paper of a round, its answers and what happened while it was open. An attempt pins the round's exam revision and keeps the order chosen at start. The partial unique index allows one running attempt per student and round; the partial index on deadline_at serves the job that hands in abandoned papers. No foreign keys (ADR 0004).
CREATE SEQUENCE exam_attempt_id_seq INCREMENT BY 1;
CREATE TABLE exam_attempt (
    id                    BIGINT      DEFAULT nextval('exam_attempt_id_seq') PRIMARY KEY,
    round_id              BIGINT      NOT NULL,
    student_id            BIGINT      NOT NULL,
    number                INTEGER     NOT NULL,
    state                 VARCHAR(16) NOT NULL,
    question_set_revision INTEGER     NOT NULL,
    started_at            TIMESTAMPTZ NOT NULL,
    deadline_at           TIMESTAMPTZ,
    handed_in_at          TIMESTAMPTZ,
    hand_in_kind          VARCHAR(16),
    question_order        JSONB,
    option_order          JSONB,
    leave_count           INTEGER     NOT NULL,
    version               BIGINT      NOT NULL,
    created_at            TIMESTAMPTZ NOT NULL,
    updated_at            TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_exam_attempt_number CHECK (number >= 1),
    CONSTRAINT ck_exam_attempt_hand_in CHECK (
        (state = 'HANDED_IN') = (handed_in_at IS NOT NULL AND hand_in_kind IS NOT NULL))
);
ALTER SEQUENCE exam_attempt_id_seq OWNED BY exam_attempt.id;
CREATE UNIQUE INDEX ux_exam_attempt_number ON exam_attempt (round_id, student_id, number);
CREATE UNIQUE INDEX ux_exam_attempt_running ON exam_attempt (round_id, student_id)
    WHERE state = 'RUNNING';
CREATE INDEX ix_exam_attempt_student ON exam_attempt (student_id, round_id);
CREATE INDEX ix_exam_attempt_deadline ON exam_attempt (deadline_at)
    WHERE state = 'RUNNING' AND deadline_at IS NOT NULL;

CREATE SEQUENCE exam_attempt_answer_id_seq INCREMENT BY 1;
CREATE TABLE exam_attempt_answer (
    id                   BIGINT      DEFAULT nextval('exam_attempt_answer_id_seq') PRIMARY KEY,
    attempt_id           BIGINT      NOT NULL,
    question_revision_id BIGINT      NOT NULL,
    response             JSONB       NOT NULL,
    version              BIGINT      NOT NULL,
    saved_at             TIMESTAMPTZ NOT NULL
);
ALTER SEQUENCE exam_attempt_answer_id_seq OWNED BY exam_attempt_answer.id;
CREATE UNIQUE INDEX ux_exam_attempt_answer ON exam_attempt_answer (attempt_id, question_revision_id);

CREATE SEQUENCE exam_attempt_event_id_seq INCREMENT BY 1;
CREATE TABLE exam_attempt_event (
    id              BIGINT      DEFAULT nextval('exam_attempt_event_id_seq') PRIMARY KEY,
    attempt_id      BIGINT      NOT NULL,
    kind            VARCHAR(24) NOT NULL,
    client_event_id VARCHAR(64),
    left_at         TIMESTAMPTZ,
    returned_at     TIMESTAMPTZ,
    client_address  INET,
    user_agent      VARCHAR(512),
    created_at      TIMESTAMPTZ NOT NULL
);
ALTER SEQUENCE exam_attempt_event_id_seq OWNED BY exam_attempt_event.id;
CREATE INDEX ix_exam_attempt_event_attempt ON exam_attempt_event (attempt_id, id);
CREATE UNIQUE INDEX ux_exam_attempt_event_client ON exam_attempt_event (attempt_id, client_event_id)
    WHERE client_event_id IS NOT NULL;
--rollback DROP TABLE exam_attempt_event;
--rollback DROP TABLE exam_attempt_answer;
--rollback DROP TABLE exam_attempt;
