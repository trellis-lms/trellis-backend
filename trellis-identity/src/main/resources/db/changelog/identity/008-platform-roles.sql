--liquibase formatted sql

--changeset tam.nguyenthanh:identity-008-platform-roles
--comment: The system roles (tenant_id NULL) every environment needs, which each module's roles changeset
--comment: finds by name to attach its permissions, and the platform-admin permissions the platform
--comment: itself checks. Seeding them here means an empty role_permission -
--comment: which answers 403 to everything - cannot happen by forgetting a deployment step. Role to
--comment: permission is data, never configuration (AGENTS.md); ON CONFLICT keeps the seed idempotent.
INSERT INTO role (tenant_id, name, description, created_at) VALUES
    (NULL, 'platform-admin', 'Operates the platform: replay, rebuild, audit, access', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    (NULL, 'learner', 'Reads published learning content', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    (NULL, 'notification-reader', 'Reads notifications addressed to everyone', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    (NULL, 'staff', 'Also reads notifications addressed to staff', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    (NULL, 'notification-admin', 'Manages notifications', TIMESTAMPTZ '2026-01-01 00:00:00+00')
ON CONFLICT (tenant_id, name) DO NOTHING;

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES
        ('platform-admin', 'platform.events:replay'),
        ('platform-admin', 'platform.read-models:rebuild'),
        ('platform-admin', 'platform.audit:read'),
        ('platform-admin', 'platform.role-grants:manage')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'platform.%';
--rollback DELETE FROM role WHERE tenant_id IS NULL AND name IN ('platform-admin', 'learner', 'notification-reader', 'staff', 'notification-admin');
