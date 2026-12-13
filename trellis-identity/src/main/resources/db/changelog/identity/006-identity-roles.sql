--liquibase formatted sql

--changeset tam.nguyenthanh:identity-006-identity-roles
--comment: Permissions of the identity module (IdentityPermissions), attached to the platform-admin system
--comment: role seeded by platform-security-004. Role to permission is data, never configuration;
--comment: ON CONFLICT keeps the seed idempotent.
INSERT INTO role_permission (role_id, permission) VALUES
    ('0193a5c0-0001-7000-8000-000000000001', 'settings:read'),
    ('0193a5c0-0001-7000-8000-000000000001', 'settings:write')
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission IN ('settings:read', 'settings:write');
