--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-011-live-challenge-permissions
--comment: Teachers run live challenges for their classes; students play those of the classes they are in. The application keeps each to their own.
INSERT INTO permission (code, module) VALUES
  ('live-challenge:read', 'assessment'),
  ('live-challenge:manage', 'assessment'),
  ('live-challenge:play', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('instructor', 'live-challenge:read'),
               ('instructor', 'live-challenge:manage'),
               ('learner', 'live-challenge:play')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'live-challenge:%';
--rollback DELETE FROM permission WHERE code LIKE 'live-challenge:%';
