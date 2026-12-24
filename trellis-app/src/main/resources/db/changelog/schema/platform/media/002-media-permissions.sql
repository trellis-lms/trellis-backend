--liquibase formatted sql

--changeset tam.nguyenthanh:platform-media-002-media-permissions
--comment: Permissions of stored pictures (MediaPermissions). Teachers upload and read; learners hold media:read for the exams they will sit (TL-189), but a picture opens only to its owner until a module's access policy says more. Included after identity, which owns the permission and role tables.
INSERT INTO permission (code, module) VALUES
  ('media:upload', 'media'),
  ('media:read', 'media');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('instructor', 'media:upload'),
               ('instructor', 'media:read'),
               ('learner', 'media:read')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'media:%';
--rollback DELETE FROM permission WHERE module = 'media';
