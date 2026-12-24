--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-005-exam-round-permissions
--comment: Teachers give exams to their classes; students read what was given to them. The owner or membership check in the application keeps each to their own.
INSERT INTO permission (code, module) VALUES
  ('exam-round:read', 'assessment'),
  ('exam-round:manage', 'assessment'),
  ('assignment:read', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('instructor', 'exam-round:read'),
               ('instructor', 'exam-round:manage'),
               ('learner', 'assignment:read')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'exam-round:%' OR permission = 'assignment:read';
--rollback DELETE FROM permission WHERE code IN ('exam-round:read', 'exam-round:manage', 'assignment:read');
