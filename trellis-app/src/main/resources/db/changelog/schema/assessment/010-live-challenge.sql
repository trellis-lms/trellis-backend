--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-010-live-challenge
--comment: Live class challenges (ADR 0023): the room, its questions, players, answers and connection tickets. The partial unique index allows one unfinished room a class; the answer's unique key makes a resent answer count once. No foreign keys (ADR 0004).
CREATE SEQUENCE live_challenge_id_seq INCREMENT BY 1;
CREATE TABLE live_challenge (
    id                    BIGINT      DEFAULT nextval('live_challenge_id_seq') PRIMARY KEY,
    class_id              BIGINT      NOT NULL,
    owner_id              BIGINT      NOT NULL,
    question_set_id       BIGINT      NOT NULL,
    question_set_revision INTEGER     NOT NULL,
    seconds_per_question  INTEGER     NOT NULL,
    speed_points          BOOLEAN     NOT NULL,
    show_leaderboard      BOOLEAN     NOT NULL,
    phase                 VARCHAR(16) NOT NULL,
    position              INTEGER     NOT NULL,
    question_count        INTEGER     NOT NULL,
    skipped_count         INTEGER     NOT NULL,
    epoch                 BIGINT      NOT NULL,
    paused                BOOLEAN     NOT NULL,
    teacher_seen_at       TIMESTAMPTZ NOT NULL,
    created_at            TIMESTAMPTZ NOT NULL,
    started_at            TIMESTAMPTZ,
    finished_at           TIMESTAMPTZ,
    CONSTRAINT ck_live_challenge_phase CHECK (
        phase IN ('LOBBY', 'PREPARE', 'OPEN', 'CLOSING', 'REVEAL', 'FINISHED', 'CANCELLED')),
    CONSTRAINT ck_live_challenge_seconds CHECK (seconds_per_question BETWEEN 5 AND 120),
    CONSTRAINT ck_live_challenge_questions CHECK (
        question_count BETWEEN 1 AND 50 AND position BETWEEN 0 AND question_count),
    CONSTRAINT ck_live_challenge_finished CHECK (
        (phase IN ('FINISHED', 'CANCELLED')) = (finished_at IS NOT NULL))
);
ALTER SEQUENCE live_challenge_id_seq OWNED BY live_challenge.id;
CREATE UNIQUE INDEX ux_live_challenge_unfinished_class ON live_challenge (class_id)
    WHERE phase NOT IN ('FINISHED', 'CANCELLED');
CREATE INDEX ix_live_challenge_owner ON live_challenge (owner_id, created_at DESC, id DESC);
CREATE INDEX ix_live_challenge_class ON live_challenge (class_id, created_at DESC, id DESC);

CREATE SEQUENCE live_challenge_question_id_seq INCREMENT BY 1;
CREATE TABLE live_challenge_question (
    id                   BIGINT      DEFAULT nextval('live_challenge_question_id_seq') PRIMARY KEY,
    challenge_id         BIGINT      NOT NULL,
    position             INTEGER     NOT NULL,
    question_revision_id BIGINT      NOT NULL,
    opened_at            TIMESTAMPTZ,
    closes_at            TIMESTAMPTZ,
    closed_at            TIMESTAMPTZ,
    voided               BOOLEAN     NOT NULL,
    CONSTRAINT ck_live_challenge_question_position CHECK (position >= 1)
);
ALTER SEQUENCE live_challenge_question_id_seq OWNED BY live_challenge_question.id;
CREATE UNIQUE INDEX ux_live_challenge_question ON live_challenge_question (challenge_id, position);
CREATE INDEX ix_live_challenge_question_revision
    ON live_challenge_question (question_revision_id);

CREATE SEQUENCE live_challenge_player_id_seq INCREMENT BY 1;
CREATE TABLE live_challenge_player (
    id              BIGINT      DEFAULT nextval('live_challenge_player_id_seq') PRIMARY KEY,
    challenge_id    BIGINT      NOT NULL,
    student_id      BIGINT      NOT NULL,
    points          INTEGER     NOT NULL,
    correct_count   INTEGER     NOT NULL,
    joined_at       TIMESTAMPTZ NOT NULL,
    removed_at      TIMESTAMPTZ
);
ALTER SEQUENCE live_challenge_player_id_seq OWNED BY live_challenge_player.id;
CREATE UNIQUE INDEX ux_live_challenge_player
    ON live_challenge_player (challenge_id, student_id);
CREATE INDEX ix_live_challenge_player_student ON live_challenge_player (student_id);

CREATE SEQUENCE live_challenge_answer_id_seq INCREMENT BY 1;
CREATE TABLE live_challenge_answer (
    id           BIGINT      DEFAULT nextval('live_challenge_answer_id_seq') PRIMARY KEY,
    challenge_id BIGINT      NOT NULL,
    position     INTEGER     NOT NULL,
    student_id   BIGINT      NOT NULL,
    choices      JSONB       NOT NULL,
    time_ms      INTEGER     NOT NULL,
    correct      BOOLEAN     NOT NULL,
    points       INTEGER     NOT NULL,
    received_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_live_challenge_answer_points CHECK (points BETWEEN 0 AND 1000 AND time_ms >= 0)
);
ALTER SEQUENCE live_challenge_answer_id_seq OWNED BY live_challenge_answer.id;
CREATE UNIQUE INDEX ux_live_challenge_answer
    ON live_challenge_answer (challenge_id, position, student_id);

CREATE SEQUENCE live_challenge_ticket_id_seq INCREMENT BY 1;
CREATE TABLE live_challenge_ticket (
    id           BIGINT      DEFAULT nextval('live_challenge_ticket_id_seq') PRIMARY KEY,
    token_hash   VARCHAR(64) NOT NULL,
    challenge_id BIGINT      NOT NULL,
    person_id    BIGINT      NOT NULL,
    role         VARCHAR(8)  NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_live_challenge_ticket_role CHECK (role IN ('HOST', 'PLAYER'))
);
ALTER SEQUENCE live_challenge_ticket_id_seq OWNED BY live_challenge_ticket.id;
CREATE UNIQUE INDEX ux_live_challenge_ticket_hash ON live_challenge_ticket (token_hash);
CREATE INDEX ix_live_challenge_ticket_expiry ON live_challenge_ticket (expires_at);
--rollback DROP TABLE live_challenge_ticket;
--rollback DROP TABLE live_challenge_answer;
--rollback DROP TABLE live_challenge_player;
--rollback DROP TABLE live_challenge_question;
--rollback DROP TABLE live_challenge;
