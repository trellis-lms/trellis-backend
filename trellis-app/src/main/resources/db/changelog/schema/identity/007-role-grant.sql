--liquibase formatted sql

--changeset tam.nguyenthanh:identity-007-role-grant
--comment: Who holds which role over which scope; scope ('*', '*') is a global grant. No secondary
--comment: index: the unique constraint leads with (subject_type, subject_id), which is how every
--comment: permission check and grant listing arrives, and it is also the upsert target of a re-grant.
--comment: role_id is the id of a role row (no foreign key, ADR 0004; roles are never deleted).
--comment: subject_id stays plain text until phase L3 makes it the id of a users row, and scope_id names a
--comment: resource of any registered type. granted_by may hold values such as 'system' or
--comment: 'liquibase:dev-seed', so it is not an id.
CREATE TABLE role_grant (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject_type VARCHAR(16)  NOT NULL,
    subject_id   VARCHAR(200) NOT NULL,
    role_id      BIGINT       NOT NULL,
    scope_type   VARCHAR(60)  NOT NULL,
    scope_id     VARCHAR(200) NOT NULL,
    granted_at   TIMESTAMPTZ  NOT NULL,
    granted_by   VARCHAR(200) NOT NULL,
    expires_at   TIMESTAMPTZ,
    CONSTRAINT uq_role_grant UNIQUE (subject_type, subject_id, role_id, scope_type, scope_id),
    CONSTRAINT ck_role_grant_subject_type CHECK (subject_type IN ('USER', 'SERVICE'))
);
--rollback DROP TABLE role_grant;
