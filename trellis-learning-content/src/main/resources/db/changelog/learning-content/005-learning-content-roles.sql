--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-005-learning-content-roles
--comment: Roles and permissions of the module (CoursePermissions, VideoPermissions). 'learner' is the
--comment: role every native account gets from trellis.identity.default-role, so it must stay the
--comment: least-privileged entry. transcript-worker is a service role holding exactly one permission, so
--comment: a leaked worker credential can record transcript results and nothing else. Every role is found by
--comment: name, never by id; the system roles are seeded by identity-008. ON CONFLICT keeps the seed
--comment: idempotent.
INSERT INTO role (tenant_id, name, description, created_at) VALUES
    (NULL, 'transcript-worker', 'Records video transcript results fetched by the worker', TIMESTAMPTZ '2026-12-09 00:00:00+00')
ON CONFLICT (tenant_id, name) DO NOTHING;

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES
        ('learner', 'course:read'),
        ('platform-admin', 'course:read'),
        ('platform-admin', 'course:manage'),
        ('transcript-worker', 'video-transcript:record'),
        ('learner', 'video-study:use'),
        ('platform-admin', 'video-study:use')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'course:%' OR permission IN ('video-transcript:record', 'video-study:use');
--rollback DELETE FROM role WHERE tenant_id IS NULL AND name = 'transcript-worker';
