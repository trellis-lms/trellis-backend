--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-007-exam-attempt-permissions
--comment: Students take the exams given to them. The application keeps each student to their own attempts.
INSERT INTO permission (code, module) VALUES
  ('attempt:take', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('learner', 'attempt:take')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'attempt:take';
--rollback DELETE FROM permission WHERE code = 'attempt:take';
