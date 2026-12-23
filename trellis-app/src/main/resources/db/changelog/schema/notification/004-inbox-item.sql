--liquibase formatted sql

--changeset tam.nguyenthanh:notification-004-inbox-item
--comment: One row per thing that happened to one person, written by the inbox delivery consumer. recipient_id is
--comment: a users id without a foreign key (ADR 0004). subject and context are a snapshot of the names at
--comment: occurred_at. The unique constraint stops the same fact being delivered twice to one person, whatever
--comment: event carried it. The time index matches the list's keyset order; the partial one serves the unread
--comment: count and mark-read, which only ever touch unread rows.
CREATE SEQUENCE inbox_item_id_seq INCREMENT BY 1;
CREATE TABLE inbox_item (
    id           BIGINT       DEFAULT nextval('inbox_item_id_seq') PRIMARY KEY,
    recipient_id BIGINT       NOT NULL,
    kind         VARCHAR(32)  NOT NULL,
    subject      VARCHAR(200) NOT NULL,
    context      VARCHAR(200),
    note         VARCHAR(500),
    target_type  VARCHAR(32)  NOT NULL,
    target_id    BIGINT       NOT NULL,
    dedupe_key   VARCHAR(100) NOT NULL,
    occurred_at  TIMESTAMPTZ  NOT NULL,
    read_at      TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_inbox_item_recipient_fact UNIQUE (recipient_id, kind, dedupe_key)
);
ALTER SEQUENCE inbox_item_id_seq OWNED BY inbox_item.id;
CREATE INDEX ix_inbox_item_recipient_time ON inbox_item (recipient_id, occurred_at DESC, id DESC);
CREATE INDEX ix_inbox_item_unread ON inbox_item (recipient_id) WHERE read_at IS NULL;
--rollback DROP TABLE inbox_item;
