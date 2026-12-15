--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-006-course-owner-role
--comment: Creation is global; management and preview come from an exact course-owner grant.
--comment: No backfill of owner grants: this runs on a fresh baseline (ADR 0010), where the course table is
--comment: empty, and a course owner is a numeric users id now, so no earlier owner string could be mapped.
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
--rollback DELETE FROM role_grant WHERE role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'course-owner');
--rollback DELETE FROM role_permission WHERE role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'course-owner') OR (permission = 'course:create' AND role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name IN ('instructor', 'platform-admin'))) OR (permission = 'course:preview' AND role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'));
--rollback DELETE FROM role WHERE tenant_id IS NULL AND name = 'course-owner';
