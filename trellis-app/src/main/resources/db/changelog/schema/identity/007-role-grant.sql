--liquibase formatted sql

--changeset tam.nguyenthanh:identity-007-role-grant
--comment: Who holds which role over which scope; scope ('*', '*') is a global grant. user_id is the id of
--comment: a users row (no foreign key, ADR 0004; the application validates it, ADR 0013): a person is
--comment: users.type USER and a program SERVICE, so the grant stores neither. role_id is the id of a role
--comment: row (roles are never deleted). scope_id names a resource of any registered type, and granted_by
--comment: may hold values such as 'system' or 'liquibase:dev-seed', so it is not an id. No secondary
--comment: index: the unique constraint leads with user_id, which is how every permission check and
--comment: grant listing arrives, and it is also the upsert target of a re-grant.
CREATE TABLE role_grant (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    role_id    BIGINT       NOT NULL,
    scope_type VARCHAR(60)  NOT NULL,
    scope_id   VARCHAR(200) NOT NULL,
    granted_at TIMESTAMPTZ  NOT NULL,
    granted_by VARCHAR(200) NOT NULL,
    expires_at TIMESTAMPTZ,
    CONSTRAINT uq_role_grant UNIQUE (user_id, role_id, scope_type, scope_id)
);
--rollback DROP TABLE role_grant;
