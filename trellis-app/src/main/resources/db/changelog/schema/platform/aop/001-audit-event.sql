--liquibase formatted sql

--changeset tam.nguyenthanh:platform-aop-001-audit-event
--comment: @Audited appends one row inside the business transaction, so a state change and its trail
--comment: commit or roll back together. The identity column is the event's id: a database sequence, not a
--comment: client-generated key (no UUIDs, TL-11). The aggregate index serves the audit search (filter by
--comment: aggregate, newest id first); the occurred_at index serves its time-range filter.
CREATE TABLE audit_event (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    occurred_at    TIMESTAMPTZ  NOT NULL,
    actor_type     VARCHAR(16)  NOT NULL,
    actor_id       VARCHAR(200) NOT NULL,
    action         VARCHAR(100) NOT NULL,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id   VARCHAR(200),
    correlation_id VARCHAR(100) NOT NULL,
    trace_id       VARCHAR(32)
);
CREATE INDEX ix_audit_event_aggregate ON audit_event (aggregate_type, aggregate_id, id);
CREATE INDEX ix_audit_event_occurred ON audit_event (occurred_at);
--rollback DROP TABLE audit_event;
