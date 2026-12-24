--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-004-exam-round
--comment: Exam rounds (ADR 0015): an exam given to classes or chosen students. A round pins a saved exam revision. Nobody is copied in when it opens: a class round reads the roster, plus whoever has a participant row. The stored state may lag the clock by one run of the job, so every read and write also derives it from opens_at and closes_at. The partial indexes serve that job. No foreign keys (ADR 0004).
CREATE SEQUENCE exam_round_id_seq INCREMENT BY 1;
CREATE TABLE exam_round (
    id                     BIGINT        DEFAULT nextval('exam_round_id_seq') PRIMARY KEY,
    owner_id               BIGINT        NOT NULL,
    question_set_id        BIGINT        NOT NULL,
    question_set_revision  INTEGER       NOT NULL,
    name                   VARCHAR(160)  NOT NULL,
    mode                   VARCHAR(16)   NOT NULL,
    state                  VARCHAR(16)   NOT NULL,
    audience               VARCHAR(16)   NOT NULL,
    opens_at               TIMESTAMPTZ,
    closes_at              TIMESTAMPTZ,
    due_at                 TIMESTAMPTZ,
    late_policy            VARCHAR(16)   NOT NULL,
    duration_minutes       INTEGER,
    max_attempts           INTEGER,
    shuffle_questions      BOOLEAN       NOT NULL,
    shuffle_options        BOOLEAN       NOT NULL,
    require_full_screen    BOOLEAN       NOT NULL,
    leave_limit            INTEGER,
    score_release          VARCHAR(16)   NOT NULL,
    responses_release      VARCHAR(16)   NOT NULL,
    answers_release        VARCHAR(16)   NOT NULL,
    explanations_release   VARCHAR(16)   NOT NULL,
    threshold              NUMERIC(8, 2) NOT NULL,
    hide_incorrect_answers BOOLEAN       NOT NULL,
    instructions           JSONB         NOT NULL,
    notice                 JSONB         NOT NULL,
    paper_header           VARCHAR(200),
    published_at           TIMESTAMPTZ,
    closed_at              TIMESTAMPTZ,
    version                BIGINT        NOT NULL,
    created_at             TIMESTAMPTZ   NOT NULL,
    updated_at             TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_exam_round_window CHECK (closes_at IS NULL OR closes_at > opens_at),
    CONSTRAINT ck_exam_round_due CHECK (
        due_at IS NULL OR (closes_at IS NOT NULL AND due_at > opens_at AND due_at <= closes_at)),
    CONSTRAINT ck_exam_round_duration CHECK (duration_minutes BETWEEN 1 AND 480),
    CONSTRAINT ck_exam_round_attempts CHECK (max_attempts BETWEEN 1 AND 20),
    CONSTRAINT ck_exam_round_leaves CHECK (leave_limit BETWEEN 1 AND 10)
);
ALTER SEQUENCE exam_round_id_seq OWNED BY exam_round.id;
CREATE INDEX ix_exam_round_owner ON exam_round (owner_id, id DESC);
CREATE INDEX ix_exam_round_opening ON exam_round (opens_at) WHERE state = 'SCHEDULED';
CREATE INDEX ix_exam_round_closing ON exam_round (closes_at) WHERE state = 'OPEN';

CREATE SEQUENCE exam_round_class_id_seq INCREMENT BY 1;
CREATE TABLE exam_round_class (
    id       BIGINT DEFAULT nextval('exam_round_class_id_seq') PRIMARY KEY,
    round_id BIGINT NOT NULL,
    class_id BIGINT NOT NULL
);
ALTER SEQUENCE exam_round_class_id_seq OWNED BY exam_round_class.id;
CREATE UNIQUE INDEX ux_exam_round_class ON exam_round_class (round_id, class_id);
CREATE INDEX ix_exam_round_class_class ON exam_round_class (class_id, round_id);

CREATE SEQUENCE exam_round_student_id_seq INCREMENT BY 1;
CREATE TABLE exam_round_student (
    id         BIGINT DEFAULT nextval('exam_round_student_id_seq') PRIMARY KEY,
    round_id   BIGINT NOT NULL,
    student_id BIGINT NOT NULL
);
ALTER SEQUENCE exam_round_student_id_seq OWNED BY exam_round_student.id;
CREATE UNIQUE INDEX ux_exam_round_student ON exam_round_student (round_id, student_id);
CREATE INDEX ix_exam_round_student_student ON exam_round_student (student_id, round_id);

CREATE SEQUENCE exam_round_participant_id_seq INCREMENT BY 1;
CREATE TABLE exam_round_participant (
    id             BIGINT      DEFAULT nextval('exam_round_participant_id_seq') PRIMARY KEY,
    round_id       BIGINT      NOT NULL,
    student_id     BIGINT      NOT NULL,
    alias          VARCHAR(40),
    restricted_at  TIMESTAMPTZ,
    invalidated_at TIMESTAMPTZ,
    started_at     TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL
);
ALTER SEQUENCE exam_round_participant_id_seq OWNED BY exam_round_participant.id;
CREATE UNIQUE INDEX ux_exam_round_participant ON exam_round_participant (round_id, student_id);
CREATE INDEX ix_exam_round_participant_student ON exam_round_participant (student_id, round_id);
CREATE UNIQUE INDEX ux_exam_round_participant_alias
    ON exam_round_participant (round_id, lower(alias)) WHERE alias IS NOT NULL;

CREATE SEQUENCE exam_round_event_id_seq INCREMENT BY 1;
CREATE TABLE exam_round_event (
    id         BIGINT       DEFAULT nextval('exam_round_event_id_seq') PRIMARY KEY,
    round_id   BIGINT       NOT NULL,
    actor_id   BIGINT,
    action     VARCHAR(32)  NOT NULL,
    student_id BIGINT,
    reason     VARCHAR(500),
    created_at TIMESTAMPTZ  NOT NULL
);
ALTER SEQUENCE exam_round_event_id_seq OWNED BY exam_round_event.id;
CREATE INDEX ix_exam_round_event_round ON exam_round_event (round_id, id);

CREATE SEQUENCE exam_round_reminder_id_seq INCREMENT BY 1;
CREATE TABLE exam_round_reminder (
    id            BIGINT       DEFAULT nextval('exam_round_reminder_id_seq') PRIMARY KEY,
    round_id      BIGINT       NOT NULL,
    text          VARCHAR(500) NOT NULL,
    sent_by       BIGINT       NOT NULL,
    sent_at       TIMESTAMPTZ  NOT NULL,
    recipient_ids JSONB        NOT NULL
);
ALTER SEQUENCE exam_round_reminder_id_seq OWNED BY exam_round_reminder.id;
CREATE INDEX ix_exam_round_reminder_round ON exam_round_reminder (round_id, id);
--rollback DROP TABLE exam_round_reminder;
--rollback DROP TABLE exam_round_event;
--rollback DROP TABLE exam_round_participant;
--rollback DROP TABLE exam_round_student;
--rollback DROP TABLE exam_round_class;
--rollback DROP TABLE exam_round;
