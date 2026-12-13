--liquibase formatted sql

--changeset tam.nguyenthanh:platform-events-001-outbox-event
--comment: Transactional outbox: business code appends here in its own transaction and the relay
--comment: publishes later, so an event is sent if and only if the change committed. Column names stay
--comment: Debezium-outbox friendly so a CDC relay can replace polling.
CREATE TABLE outbox_event (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id        UUID          NOT NULL,
    event_type      VARCHAR(150)  NOT NULL,
    event_version   SMALLINT      NOT NULL DEFAULT 1,
    aggregate_type  VARCHAR(100)  NOT NULL,
    aggregate_id    VARCHAR(200)  NOT NULL,
    partition_key   VARCHAR(200)  NOT NULL,
    shard           SMALLINT      NOT NULL,
    topic           VARCHAR(200)  NOT NULL,
    payload         JSONB         NOT NULL,
    headers         JSONB         NOT NULL DEFAULT '{}'::jsonb,
    status          VARCHAR(16)   NOT NULL DEFAULT 'NEW',
    attempts        INT           NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    last_error      VARCHAR(2000),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,
    CONSTRAINT uq_outbox_event_event_id UNIQUE (event_id),
    CONSTRAINT ck_outbox_event_status CHECK (status IN ('NEW', 'PUBLISHED', 'FAILED'))
);
-- Relay hot path: due rows of one shard in insertion order.
CREATE INDEX ix_outbox_event_due ON outbox_event (shard, next_attempt_at, id) WHERE status = 'NEW';
-- Head-of-key probe: is there an older unpublished row for this partition key?
CREATE INDEX ix_outbox_event_key_pending ON outbox_event (partition_key, id) WHERE status IN ('NEW', 'FAILED');
-- Retention sweep and the age of the oldest NEW row.
CREATE INDEX ix_outbox_event_created ON outbox_event (created_at);
--rollback DROP TABLE outbox_event;
