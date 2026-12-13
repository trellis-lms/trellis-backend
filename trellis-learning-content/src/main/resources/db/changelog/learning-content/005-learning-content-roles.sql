--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-005-learning-content-roles
--comment: Roles and permissions of the module (CoursePermissions, VideoPermissions). 'learner' is the
--comment: role every native account gets from trellis.identity.default-role, so it must stay the
--comment: least-privileged entry. transcript-worker is a service role holding exactly one permission, so
--comment: a leaked worker credential can record transcript results and nothing else; its id is fixed,
--comment: like the system roles of platform-security-004. ON CONFLICT keeps the seed idempotent.
INSERT INTO role (id, tenant_id, name, description, created_at) VALUES
    ('0193a5c0-0001-7000-8000-000000000006', NULL, 'transcript-worker', 'Records video transcript results fetched by the worker', TIMESTAMPTZ '2026-12-09 00:00:00+00')
ON CONFLICT (tenant_id, name) DO NOTHING;

INSERT INTO role_permission (role_id, permission) VALUES
    ('0193a5c0-0001-7000-8000-000000000002', 'course:read'),
    ('0193a5c0-0001-7000-8000-000000000001', 'course:read'),
    ('0193a5c0-0001-7000-8000-000000000001', 'course:manage'),
    ('0193a5c0-0001-7000-8000-000000000006', 'video-transcript:record'),
    ('0193a5c0-0001-7000-8000-000000000002', 'video-study:use'),
    ('0193a5c0-0001-7000-8000-000000000001', 'video-study:use')
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'course:%' OR permission IN ('video-transcript:record', 'video-study:use');
--rollback DELETE FROM role WHERE id = '0193a5c0-0001-7000-8000-000000000006';
