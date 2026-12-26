--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-021-mistake-notebook
--comment: What a student got wrong, from exams, own practice sets and video practice. An item is one thing to learn, an event one answer to it; entries are read from the events. mistake_paper keeps from when each part of a released exam paper may be shown, so a read only compares with the clock. No foreign keys (ADR 0004).
CREATE SEQUENCE mistake_item_id_seq INCREMENT BY 1;
CREATE TABLE mistake_item (
    id                   BIGINT        DEFAULT nextval('mistake_item_id_seq') PRIMARY KEY,
    learner_id           BIGINT        NOT NULL,
    source               VARCHAR(16)   NOT NULL,
    item_key             VARCHAR(100)  NOT NULL,
    kind                 VARCHAR(32)   NOT NULL,
    question_revision_id BIGINT,
    set_id               BIGINT,
    question_id          VARCHAR(20),
    snapshot             JSONB,
    search_text          TEXT          NOT NULL,
    created_at           TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_mistake_item_source CHECK (source IN ('EXAM', 'VIDEO', 'OWN_SET'))
);
ALTER SEQUENCE mistake_item_id_seq OWNED BY mistake_item.id;
CREATE UNIQUE INDEX ux_mistake_item_key ON mistake_item (learner_id, source, item_key);
CREATE INDEX ix_mistake_item_set ON mistake_item (set_id) WHERE set_id IS NOT NULL;

CREATE SEQUENCE mistake_event_id_seq INCREMENT BY 1;
CREATE TABLE mistake_event (
    id            BIGINT       DEFAULT nextval('mistake_event_id_seq') PRIMARY KEY,
    item_id       BIGINT       NOT NULL,
    learner_id    BIGINT       NOT NULL,
    event_key     VARCHAR(120) NOT NULL,
    correct       BOOLEAN      NOT NULL,
    answer        JSONB,
    occurred_at   TIMESTAMPTZ  NOT NULL,
    context_type  VARCHAR(16),
    context_id    VARCHAR(32),
    context_title VARCHAR(500),
    attempt_id    BIGINT,
    key_may_show  BOOLEAN      NOT NULL,
    CONSTRAINT ck_mistake_event_context CHECK (context_type IN ('EXAM', 'VIDEO', 'OWN_SET'))
);
ALTER SEQUENCE mistake_event_id_seq OWNED BY mistake_event.id;
CREATE UNIQUE INDEX ux_mistake_event_key ON mistake_event (item_id, event_key);
CREATE INDEX ix_mistake_event_learner ON mistake_event (learner_id, item_id);
-- An answer given from the notebook is stored once per learner, whatever item it names.
CREATE UNIQUE INDEX ux_mistake_event_retry ON mistake_event (learner_id, event_key)
    WHERE event_key LIKE 'retry:%';
CREATE INDEX ix_mistake_event_attempt ON mistake_event (attempt_id) WHERE attempt_id IS NOT NULL;

CREATE SEQUENCE mistake_paper_id_seq INCREMENT BY 1;
CREATE TABLE mistake_paper (
    id                BIGINT      DEFAULT nextval('mistake_paper_id_seq') PRIMARY KEY,
    attempt_id        BIGINT      NOT NULL,
    round_id          BIGINT      NOT NULL,
    learner_id        BIGINT      NOT NULL,
    partial           BOOLEAN     NOT NULL,
    key_from          TIMESTAMPTZ,
    responses_from    TIMESTAMPTZ,
    explanations_from TIMESTAMPTZ
);
ALTER SEQUENCE mistake_paper_id_seq OWNED BY mistake_paper.id;
CREATE UNIQUE INDEX ux_mistake_paper_attempt ON mistake_paper (attempt_id);
CREATE INDEX ix_mistake_paper_round ON mistake_paper (round_id);
--rollback DROP TABLE mistake_paper;
--rollback DROP TABLE mistake_event;
--rollback DROP TABLE mistake_item;
