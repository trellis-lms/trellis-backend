--liquibase formatted sql

--changeset tam.nguyenthanh:platform-aop-002-idempotency-record
--comment: @Idempotent claims (scope, key) with an insert before the method runs, so two concurrent
--comment: retries of one request cannot both execute it; the stored response answers later retries.
--comment: expires_at is indexed for the purge job and lets an expired claim be taken over in place.
CREATE TABLE idempotency_record (
    scope      VARCHAR(200) NOT NULL,
    idem_key   VARCHAR(200) NOT NULL,
    status     VARCHAR(16)  NOT NULL,
    response   TEXT,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    expires_at TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (scope, idem_key),
    CONSTRAINT ck_idempotency_record_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED'))
);
CREATE INDEX ix_idempotency_record_expires ON idempotency_record (expires_at);
--rollback DROP TABLE idempotency_record;
