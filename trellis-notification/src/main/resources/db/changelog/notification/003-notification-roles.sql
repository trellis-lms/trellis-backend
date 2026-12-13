--liquibase formatted sql

--changeset tam.nguyenthanh:notification-003-notification-roles
--comment: Permissions of the sample module (NotificationPermissions), attached to the system roles seeded
--comment: by identity-008. "Staff" is a permission, not a role check in code: whoever holds
--comment: notification:read-staff sees STAFF notifications. ON CONFLICT keeps the seed idempotent.
INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES
        ('notification-reader', 'notification:read'),
        ('staff', 'notification:read'),
        ('staff', 'notification:read-staff'),
        ('notification-admin', 'notification:read'),
        ('notification-admin', 'notification:read-staff'),
        ('notification-admin', 'notification:manage')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'notification:%';
