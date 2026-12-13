--liquibase formatted sql

--changeset tam.nguyenthanh:platform-events-002-processed-event
--comment: Consumer inbox: one row per (consumer, event), inserted in the consumer's transaction, so a
--comment: redelivered event is recognised and skipped. processed_at is indexed for the retention sweep.
--comment: The Python workers create the same table and index (IF NOT EXISTS) in dev; keep names in step.
CREATE TABLE processed_event (
    consumer_name  VARCHAR(100) NOT NULL,
    event_id       UUID         NOT NULL,
    correlation_id VARCHAR(100),
    processed_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (consumer_name, event_id)
);
CREATE INDEX ix_processed_event_at ON processed_event (processed_at);
--rollback DROP TABLE processed_event;
