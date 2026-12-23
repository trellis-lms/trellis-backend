--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-003-question-set
--comment: Exams (ADR 0015). Saving an exam appends an immutable revision; the head names the latest one, which is its version and ETag, and a round will pin a revision number. An item points at one question revision, so editing a question never changes a saved exam. The unique index over (revision_id, question_id) keeps a question from appearing twice. No foreign keys (ADR 0004).
CREATE SEQUENCE question_set_id_seq INCREMENT BY 1;
CREATE TABLE question_set (
    id              BIGINT       DEFAULT nextval('question_set_id_seq') PRIMARY KEY,
    owner_id        BIGINT       NOT NULL,
    bank_id         BIGINT       NOT NULL,
    latest_revision INTEGER      NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_question_set_revision_head CHECK (latest_revision >= 1)
);
ALTER SEQUENCE question_set_id_seq OWNED BY question_set.id;
CREATE INDEX ix_question_set_owner ON question_set (owner_id, id DESC);

CREATE SEQUENCE question_set_revision_id_seq INCREMENT BY 1;
CREATE TABLE question_set_revision (
    id                 BIGINT        DEFAULT nextval('question_set_revision_id_seq') PRIMARY KEY,
    question_set_id    BIGINT        NOT NULL,
    number             INTEGER       NOT NULL,
    title              VARCHAR(200)  NOT NULL,
    description        TEXT,
    subject            VARCHAR(120),
    essay_rubric_label VARCHAR(200),
    section_titles     JSONB         NOT NULL,
    question_count     INTEGER       NOT NULL,
    total_points       NUMERIC(8, 2) NOT NULL,
    created_at         TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_question_set_revision_number CHECK (number >= 1)
);
ALTER SEQUENCE question_set_revision_id_seq OWNED BY question_set_revision.id;
CREATE UNIQUE INDEX ux_question_set_revision_number ON question_set_revision (question_set_id, number);

CREATE SEQUENCE question_set_revision_item_id_seq INCREMENT BY 1;
CREATE TABLE question_set_revision_item (
    id                   BIGINT        DEFAULT nextval('question_set_revision_item_id_seq') PRIMARY KEY,
    revision_id          BIGINT        NOT NULL,
    section_position     INTEGER       NOT NULL,
    position             INTEGER       NOT NULL,
    question_id          BIGINT        NOT NULL,
    question_revision_id BIGINT        NOT NULL,
    points               NUMERIC(6, 2) NOT NULL,
    CONSTRAINT ck_question_set_revision_item_points CHECK (points > 0)
);
ALTER SEQUENCE question_set_revision_item_id_seq OWNED BY question_set_revision_item.id;
CREATE UNIQUE INDEX ux_question_set_revision_item_position
    ON question_set_revision_item (revision_id, section_position, position);
CREATE UNIQUE INDEX ux_question_set_revision_item_question
    ON question_set_revision_item (revision_id, question_id);
CREATE INDEX ix_question_set_revision_item_used ON question_set_revision_item (question_id);
--rollback DROP TABLE question_set_revision_item;
--rollback DROP TABLE question_set_revision;
--rollback DROP TABLE question_set;
