--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-012-exam-round-link
--comment: Public exam links and the people who sit a round without an account (docs/tasks/TL-213). A code is never deleted or reused; a round has one code that is not retired. A guest keeps a name and a key hash until their details are cleared. No foreign keys (ADR 0004).
CREATE SEQUENCE exam_round_link_id_seq INCREMENT BY 1;
CREATE TABLE exam_round_link (
    id         BIGINT      DEFAULT nextval('exam_round_link_id_seq') PRIMARY KEY,
    round_id   BIGINT      NOT NULL,
    code       VARCHAR(6)  NOT NULL,
    enabled    BOOLEAN     NOT NULL,
    created_by BIGINT      NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    retired_at TIMESTAMPTZ,
    CONSTRAINT ck_exam_round_link_retired CHECK (NOT (enabled AND retired_at IS NOT NULL)),
    CONSTRAINT ck_exam_round_link_code CHECK (code ~ '^[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{6}$')
);
ALTER SEQUENCE exam_round_link_id_seq OWNED BY exam_round_link.id;
CREATE UNIQUE INDEX ux_exam_round_link_code ON exam_round_link (code);
CREATE UNIQUE INDEX ux_exam_round_link_current ON exam_round_link (round_id) WHERE retired_at IS NULL;

CREATE SEQUENCE exam_round_guest_id_seq INCREMENT BY 1;
CREATE TABLE exam_round_guest (
    id           BIGINT       DEFAULT nextval('exam_round_guest_id_seq') PRIMARY KEY,
    round_id     BIGINT       NOT NULL,
    link_id      BIGINT       NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    last_seen_at TIMESTAMPTZ  NOT NULL,
    name         VARCHAR(80),
    email        VARCHAR(254),
    token_hash   CHAR(64),
    cleared_at   TIMESTAMPTZ,
    CONSTRAINT ck_exam_round_guest_name CHECK ((cleared_at IS NULL) = (name IS NOT NULL)),
    CONSTRAINT ck_exam_round_guest_token CHECK ((cleared_at IS NULL) = (token_hash IS NOT NULL)),
    CONSTRAINT ck_exam_round_guest_cleared CHECK (cleared_at IS NULL OR email IS NULL)
);
ALTER SEQUENCE exam_round_guest_id_seq OWNED BY exam_round_guest.id;
CREATE UNIQUE INDEX ux_exam_round_guest_token ON exam_round_guest (token_hash);
CREATE INDEX ix_exam_round_guest_round ON exam_round_guest (round_id, id);
--rollback DROP TABLE exam_round_guest;
--rollback DROP TABLE exam_round_link;
