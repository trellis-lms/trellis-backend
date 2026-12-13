--liquibase formatted sql

--changeset tam.nguyenthanh:platform-aop-001-audit-event
--comment: @Audited appends one row inside the business transaction, so a state change and its trail
--comment: commit or roll back together. event_id is unique because a retried transaction must not record
--comment: the change twice. The aggregate index serves the audit search (filter by aggregate, newest id
--comment: first); the occurred_at index serves its time-range filter.
CREATE TABLE audit_event (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id       UUID         NOT NULL,
    occurred_at    TIMESTAMPTZ  NOT NULL,
    actor_type     VARCHAR(16)  NOT NULL,
    actor_id       VARCHAR(200) NOT NULL,
    action         VARCHAR(100) NOT NULL,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id   VARCHAR(200),
    correlation_id VARCHAR(100) NOT NULL,
    trace_id       VARCHAR(32),
    CONSTRAINT uq_audit_event_event_id UNIQUE (event_id)
);
CREATE INDEX ix_audit_event_aggregate ON audit_event (aggregate_type, aggregate_id, id);
CREATE INDEX ix_audit_event_occurred ON audit_event (occurred_at);
--rollback DROP TABLE audit_event;
