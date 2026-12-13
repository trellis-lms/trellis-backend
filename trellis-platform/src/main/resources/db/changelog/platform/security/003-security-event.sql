--liquibase formatted sql

--changeset tam.nguyenthanh:platform-security-003-security-event
--comment: @SecurityAudited records every outcome of a sign-in or authorization-sensitive call,
--comment: rejections included, which audit_event cannot do because it commits with the business
--comment: transaction. The row key is the identity column (a sequence owned by the column, no UUIDs). Indexes serve
--comment: retention by time and per-account investigations (actor, newest first).
CREATE TABLE security_event (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    occurred_at    TIMESTAMPTZ  NOT NULL,
    actor_type     VARCHAR(16)  NOT NULL,
    actor_id       VARCHAR(200) NOT NULL,
    action         VARCHAR(60)  NOT NULL,
    outcome        VARCHAR(16)  NOT NULL,
    error_code     VARCHAR(150),
    correlation_id VARCHAR(100) NOT NULL
);
CREATE INDEX ix_security_event_occurred ON security_event (occurred_at);
CREATE INDEX ix_security_event_actor ON security_event (actor_type, actor_id, occurred_at);
--rollback DROP TABLE security_event;
