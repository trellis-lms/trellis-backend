--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-009-caption-source-permissions
--comment: Only global operators manage the sources and type keys; only the worker reads a key back.
--comment: No role holds both, so a person can never read a saved key. A person who was granted the
--comment: reading role before it could read keys loses that grant.
INSERT INTO permission (code, module) VALUES
  ('caption-source:manage', 'learning-content'),
  ('caption-source-key:manage', 'learning-content'),
  ('caption-source-key:read', 'learning-content');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('platform-admin', 'caption-source:manage'),
               ('platform-admin', 'caption-source-key:manage'),
               ('transcript-worker', 'caption-source-key:read')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;

DELETE FROM role_grant
 WHERE role_id IN (SELECT role_id FROM role_permission WHERE permission = 'caption-source-key:read')
   AND user_id NOT IN (SELECT id FROM users WHERE type = 'SERVICE');
--rollback -- The grants deleted from people are not restored.
--rollback DELETE FROM role_permission WHERE permission LIKE 'caption-source%';
--rollback DELETE FROM permission WHERE code LIKE 'caption-source%';
