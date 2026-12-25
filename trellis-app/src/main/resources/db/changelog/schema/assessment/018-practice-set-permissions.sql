--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-018-practice-set-permissions
--comment: Students write and practise their own question sets. The application keeps each to their own; no teacher permission reaches them.
INSERT INTO permission (code, module) VALUES
  ('practice-set:use', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('learner', 'practice-set:use')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'practice-set:use';
--rollback DELETE FROM permission WHERE code = 'practice-set:use';
