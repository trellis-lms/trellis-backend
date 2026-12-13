--liquibase formatted sql

--changeset tam.nguyenthanh:notification-003-notification-roles
--comment: Permissions of the sample module (NotificationPermissions), attached to the system roles seeded
--comment: by platform-security-004. "Staff" is a permission, not a role check in code: whoever holds
--comment: notification:read-staff sees STAFF notifications. ON CONFLICT keeps the seed idempotent.
INSERT INTO role_permission (role_id, permission) VALUES
    ('0193a5c0-0001-7000-8000-000000000003', 'notification:read'),
    ('0193a5c0-0001-7000-8000-000000000004', 'notification:read'),
    ('0193a5c0-0001-7000-8000-000000000004', 'notification:read-staff'),
    ('0193a5c0-0001-7000-8000-000000000005', 'notification:read'),
    ('0193a5c0-0001-7000-8000-000000000005', 'notification:read-staff'),
    ('0193a5c0-0001-7000-8000-000000000005', 'notification:manage')
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'notification:%';
