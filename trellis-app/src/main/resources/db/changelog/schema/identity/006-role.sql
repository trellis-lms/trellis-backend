--liquibase formatted sql

--changeset tam.nguyenthanh:identity-006-role
--comment: A role is a row, not a string: it has an owner (tenant_id NULL means a system role) and an
--comment: identity of its own, so two tenants can both define "Manager" with different permissions. Names
--comment: are matched against the identity provider's role claim, hence unique per tenant; NULLS NOT
--comment: DISTINCT makes two system roles with one name collide. role_permission is the one source of
--comment: truth for what a role may do, whether the role arrives in a token or through a stored grant;
--comment: its primary key leads with role_id, which is how every permission lookup joins. Ids come from a
--comment: sequence owned by the column, increment 1 (ADR 0004); seeds find a role by name, never by id.
--comment: role_permission.role_id is a foreign key to role (ADR 0013) and is covered by the primary key.
--comment: role.tenant_id deliberately has no foreign key: tenants are not modelled yet (no tenant table).
CREATE SEQUENCE role_id_seq INCREMENT BY 1;
CREATE TABLE role (
    id          BIGINT       DEFAULT nextval('role_id_seq') PRIMARY KEY,
    tenant_id   VARCHAR(100),
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_role_name UNIQUE NULLS NOT DISTINCT (tenant_id, name)
);
ALTER SEQUENCE role_id_seq OWNED BY role.id;

CREATE TABLE role_permission (
    role_id    BIGINT       NOT NULL,
    permission VARCHAR(150) NOT NULL,
    PRIMARY KEY (role_id, permission),
    CONSTRAINT fk_role_permission_role_id FOREIGN KEY (role_id) REFERENCES role (id)
);
--rollback DROP TABLE role_permission;
--rollback DROP TABLE role;
