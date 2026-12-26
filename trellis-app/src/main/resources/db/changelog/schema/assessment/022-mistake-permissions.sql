--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-022-mistake-permissions
--comment: Students read their own mistakes notebook and answer it again. The application keeps each to their own.
INSERT INTO permission (code, module) VALUES
  ('mistake:use', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('learner', 'mistake:use')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'mistake:use';
--rollback DELETE FROM permission WHERE code = 'mistake:use';
