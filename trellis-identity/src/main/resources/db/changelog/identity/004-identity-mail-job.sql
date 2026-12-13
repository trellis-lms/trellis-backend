--liquibase formatted sql

--changeset tam.nguyenthanh:identity-004-identity-mail-job
--comment: Durable queue of account mail (verify, reset), so an SMTP outage delays a mail instead of
--comment: failing the sign-up. A worker claims due rows with a lease (FOR UPDATE SKIP LOCKED) and only
--comment: while the token in action_hash is still live; every claim increments attempts, so the attempt
--comment: number is the fencing token that lets only the latest claim complete the job (no lease id); the payload is encrypted under key_version and
--comment: cleared once the job ends. The due index matches the claim order; the completed index serves
--comment: the cleanup delete.
CREATE SEQUENCE identity_mail_job_id_seq INCREMENT BY 1;
CREATE TABLE identity_mail_job (
    id              BIGINT      DEFAULT nextval('identity_mail_job_id_seq') PRIMARY KEY,
    status          VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    action_hash     VARCHAR(64) NOT NULL,
    key_version     VARCHAR(32) NOT NULL,
    payload         TEXT        NOT NULL,
    attempts        INTEGER     NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL,
    lease_until     TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_identity_mail_job_status CHECK (status IN ('PENDING', 'SENT', 'FAILED', 'CANCELLED')),
    CONSTRAINT ck_identity_mail_job_attempts CHECK (attempts >= 0)
);
ALTER SEQUENCE identity_mail_job_id_seq OWNED BY identity_mail_job.id;
CREATE INDEX ix_identity_mail_job_due ON identity_mail_job (next_attempt_at, id) WHERE completed_at IS NULL;
CREATE INDEX ix_identity_mail_job_completed ON identity_mail_job (completed_at) WHERE completed_at IS NOT NULL;
--rollback DROP TABLE identity_mail_job;
