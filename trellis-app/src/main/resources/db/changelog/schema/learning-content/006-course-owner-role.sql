--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-006-course-owner-role
--comment: Creation is global; management and preview come from an exact course-owner grant.
--comment: Backfill existing owners as well, so upgrading a local or deployed database keeps them editable.
INSERT INTO role (tenant_id, name, description, created_at) VALUES
    (NULL, 'course-owner', 'Manages and previews an owned course', TIMESTAMPTZ '2026-12-14 00:00:00+00')
ON CONFLICT (tenant_id, name) DO NOTHING;

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES
        ('instructor', 'course:create'),
        ('course-owner', 'course:read'),
        ('course-owner', 'course:manage'),
        ('course-owner', 'course:preview'),
        ('platform-admin', 'course:create'),
        ('platform-admin', 'course:preview')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;

INSERT INTO role_grant (subject_type, subject_id, role_id, scope_type, scope_id, granted_at, granted_by)
SELECT CASE WHEN c.owner_id ~ '^oidc-service:[0-9a-f]{64}$' THEN 'SERVICE' ELSE 'USER' END,
       c.owner_id, r.id, 'course', c.id::text, CURRENT_TIMESTAMP, 'system'
  FROM course c
  JOIN role r ON r.tenant_id IS NULL AND r.name = 'course-owner'
ON CONFLICT (subject_type, subject_id, role_id, scope_type, scope_id) DO NOTHING;
--rollback DELETE FROM role_grant WHERE role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'course-owner');
--rollback DELETE FROM role_permission WHERE role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'course-owner') OR (permission = 'course:create' AND role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name IN ('instructor', 'platform-admin'))) OR (permission = 'course:preview' AND role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'));
--rollback DELETE FROM role WHERE tenant_id IS NULL AND name = 'course-owner';
