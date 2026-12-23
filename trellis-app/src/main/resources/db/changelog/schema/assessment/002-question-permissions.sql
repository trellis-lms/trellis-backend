--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-002-question-permissions
--comment: Authoring permissions of the module (AssessmentPermissions), for teachers only: a real student is not an instructor, and a student's own practice sets get their own owner-scoped permission later. The owner check in the application keeps one teacher out of another's content.
INSERT INTO permission (code, module) VALUES
  ('question-set:read', 'assessment'),
  ('question-set:manage', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('instructor', 'question-set:read'),
               ('instructor', 'question-set:manage')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'question-set:%';
--rollback DELETE FROM permission WHERE module = 'assessment';
