--liquibase formatted sql

--changeset tam.nguyenthanh:identity-009-identity-roles
--comment: Permissions of the identity module (IdentityPermissions), attached to the platform-admin system
--comment: role seeded by identity-008. Role to permission is data, never configuration;
--comment: ON CONFLICT keeps the seed idempotent.
INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES
        ('platform-admin', 'settings:read'),
        ('platform-admin', 'settings:write')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission IN ('settings:read', 'settings:write');
