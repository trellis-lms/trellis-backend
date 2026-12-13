--liquibase formatted sql

--changeset tam.nguyenthanh:platform-security-004-platform-roles
--comment: The system roles (tenant_id NULL) every environment needs, with fixed ids so each module's
--comment: roles changeset can attach its permissions without a lookup, and the platform-admin
--comment: permissions the platform itself checks. Seeding them here means an empty role_permission -
--comment: which answers 403 to everything - cannot happen by forgetting a deployment step. Role to
--comment: permission is data, never configuration (AGENTS.md); ON CONFLICT keeps the seed idempotent.
INSERT INTO role (id, tenant_id, name, description, created_at) VALUES
    ('0193a5c0-0001-7000-8000-000000000001', NULL, 'platform-admin', 'Operates the platform: replay, rebuild, audit, access', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ('0193a5c0-0001-7000-8000-000000000002', NULL, 'learner', 'Reads published learning content', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ('0193a5c0-0001-7000-8000-000000000003', NULL, 'notification-reader', 'Reads notifications addressed to everyone', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ('0193a5c0-0001-7000-8000-000000000004', NULL, 'staff', 'Also reads notifications addressed to staff', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ('0193a5c0-0001-7000-8000-000000000005', NULL, 'notification-admin', 'Manages notifications', TIMESTAMPTZ '2026-01-01 00:00:00+00')
ON CONFLICT (tenant_id, name) DO NOTHING;

INSERT INTO role_permission (role_id, permission) VALUES
    ('0193a5c0-0001-7000-8000-000000000001', 'platform.events:replay'),
    ('0193a5c0-0001-7000-8000-000000000001', 'platform.read-models:rebuild'),
    ('0193a5c0-0001-7000-8000-000000000001', 'platform.audit:read'),
    ('0193a5c0-0001-7000-8000-000000000001', 'platform.role-grants:manage')
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'platform.%';
--rollback DELETE FROM role WHERE id IN ('0193a5c0-0001-7000-8000-000000000001', '0193a5c0-0001-7000-8000-000000000002', '0193a5c0-0001-7000-8000-000000000003', '0193a5c0-0001-7000-8000-000000000004', '0193a5c0-0001-7000-8000-000000000005');
