--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-020-question-set-view-permissions
--comment: Read an exam another teacher shared. Holding it opens nothing by itself; the application decides per exam.
INSERT INTO permission (code, module) VALUES
  ('question-set:view', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('instructor', 'question-set:view')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'question-set:view';
--rollback DELETE FROM permission WHERE code = 'question-set:view';
