--liquibase formatted sql

--changeset tam.nguyenthanh:identity-014-user-admin-roles
--comment: user:read (list and inspect accounts and their sessions) and user:manage (suspend, restore, end
--comment: sessions) from IdentityPermissions, attached to the platform-admin system role seeded by
--comment: identity-008. Role to permission is data, never configuration; ON CONFLICT keeps the seed
--comment: idempotent.
INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES
        ('platform-admin', 'user:read'),
        ('platform-admin', 'user:manage')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission IN ('user:read', 'user:manage');
