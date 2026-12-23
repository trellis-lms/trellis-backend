--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-001-question-bank
--comment: Question banks and questions (ADR 0015). A bank is a folder of its owner; a question head points at its current revision and every revision is immutable, so an exam that pinned one keeps its content and key. answer_key is apart from content so a learner read can leave it out, and is AES-GCM ciphertext so the database never holds an answer in plain text (ADR 0018). The partial unique index keeps one default bank per owner under concurrent first saves. No foreign keys (ADR 0004).
CREATE SEQUENCE question_bank_id_seq INCREMENT BY 1;
CREATE TABLE question_bank (
    id          BIGINT       DEFAULT nextval('question_bank_id_seq') PRIMARY KEY,
    owner_id    BIGINT       NOT NULL,
    name        VARCHAR(120) NOT NULL,
    subject     VARCHAR(120),
    is_default  BOOLEAN      NOT NULL,
    archived_at TIMESTAMPTZ,
    version     BIGINT       NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_question_bank_version CHECK (version >= 1)
);
ALTER SEQUENCE question_bank_id_seq OWNED BY question_bank.id;
CREATE INDEX ix_question_bank_owner ON question_bank (owner_id, id);
CREATE UNIQUE INDEX ux_question_bank_default ON question_bank (owner_id)
    WHERE is_default AND archived_at IS NULL;

CREATE SEQUENCE question_id_seq INCREMENT BY 1;
CREATE TABLE question (
    id               BIGINT      DEFAULT nextval('question_id_seq') PRIMARY KEY,
    owner_id         BIGINT      NOT NULL,
    bank_id          BIGINT      NOT NULL,
    current_revision INTEGER     NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL,
    updated_at       TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_question_revision_head CHECK (current_revision >= 1)
);
ALTER SEQUENCE question_id_seq OWNED BY question.id;
CREATE INDEX ix_question_owner ON question (owner_id, id DESC);
CREATE INDEX ix_question_bank ON question (bank_id);

CREATE SEQUENCE question_revision_id_seq INCREMENT BY 1;
CREATE TABLE question_revision (
    id            BIGINT      DEFAULT nextval('question_revision_id_seq') PRIMARY KEY,
    question_id   BIGINT      NOT NULL,
    number        INTEGER     NOT NULL,
    question_type VARCHAR(24) NOT NULL,
    prompt        TEXT        NOT NULL,
    content       JSONB       NOT NULL,
    answer_key_id    VARCHAR(40) NOT NULL,
    answer_key_nonce BYTEA       NOT NULL,
    answer_key       BYTEA       NOT NULL,
    explanation   TEXT,
    subject       VARCHAR(120),
    topic         VARCHAR(120),
    difficulty    VARCHAR(8),
    language      VARCHAR(16),
    created_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_question_revision_type CHECK (question_type IN
        ('SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'TRUE_FALSE', 'TRUE_FALSE_GROUP', 'SHORT_ANSWER', 'PAIR', 'ORDERING', 'ESSAY')),
    CONSTRAINT ck_question_revision_difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT ck_question_revision_number CHECK (number >= 1)
);
ALTER SEQUENCE question_revision_id_seq OWNED BY question_revision.id;
CREATE UNIQUE INDEX ux_question_revision_number ON question_revision (question_id, number);
--rollback DROP TABLE question_revision;
--rollback DROP TABLE question;
--rollback DROP TABLE question_bank;
