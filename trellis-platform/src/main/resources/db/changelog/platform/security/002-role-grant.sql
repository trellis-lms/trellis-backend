--liquibase formatted sql

--changeset tam.nguyenthanh:platform-security-002-role-grant
--comment: Who holds which role over which scope; scope ('*', '*') is a global grant. No secondary
--comment: index: the unique constraint leads with (subject_type, subject_id), which is how every
--comment: permission check and grant listing arrives, and it is also the upsert target of a re-grant.
CREATE TABLE role_grant (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject_type VARCHAR(16)  NOT NULL,
    subject_id   VARCHAR(200) NOT NULL,
    role_id      UUID         NOT NULL,
    scope_type   VARCHAR(60)  NOT NULL,
    scope_id     VARCHAR(200) NOT NULL,
    granted_at   TIMESTAMPTZ  NOT NULL,
    granted_by   VARCHAR(200) NOT NULL,
    expires_at   TIMESTAMPTZ,
    CONSTRAINT uq_role_grant UNIQUE (subject_type, subject_id, role_id, scope_type, scope_id),
    CONSTRAINT ck_role_grant_subject_type CHECK (subject_type IN ('USER', 'SERVICE'))
);
--rollback DROP TABLE role_grant;
