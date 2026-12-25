--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-030-public-video-permissions
--comment: Moderating the public list is the platform admin's. video-sort-worker is a service role
--comment: holding exactly one permission: record the groups a video was sorted into.
INSERT INTO permission (code, module) VALUES
    ('public-video:moderate', 'learning-content'),
    ('public-video:classify', 'learning-content');

INSERT INTO role (tenant_id, name, description, created_at) VALUES
    (NULL, 'video-sort-worker', 'Records the groups of public videos sorted by the worker',
     TIMESTAMPTZ '2026-12-25 00:00:00+00');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('platform-admin', 'public-video:moderate'),
               ('video-sort-worker', 'public-video:classify')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name;
--rollback DELETE FROM role_permission WHERE permission IN ('public-video:moderate', 'public-video:classify');
--rollback DELETE FROM role WHERE tenant_id IS NULL AND name = 'video-sort-worker';
--rollback DELETE FROM permission WHERE code IN ('public-video:moderate', 'public-video:classify');
