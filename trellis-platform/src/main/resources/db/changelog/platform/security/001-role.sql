--liquibase formatted sql

--changeset tam.nguyenthanh:platform-security-001-role
--comment: A role is a row, not a string: it has an owner (tenant_id NULL means a system role) and an
--comment: identity of its own, so two tenants can both define "Manager" with different permissions. Names
--comment: are matched against the identity provider's role claim, hence unique per tenant; NULLS NOT
--comment: DISTINCT makes two system roles with one name collide. role_permission is the one source of
--comment: truth for what a role may do, whether the role arrives in a token or through a stored grant;
--comment: its primary key leads with role_id, which is how every permission lookup joins.
CREATE TABLE role (
    id          UUID         PRIMARY KEY,
    tenant_id   VARCHAR(100),
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_role_name UNIQUE NULLS NOT DISTINCT (tenant_id, name)
);

CREATE TABLE role_permission (
    role_id    UUID         NOT NULL,
    permission VARCHAR(150) NOT NULL,
    PRIMARY KEY (role_id, permission)
);
--rollback DROP TABLE role_permission;
--rollback DROP TABLE role;
