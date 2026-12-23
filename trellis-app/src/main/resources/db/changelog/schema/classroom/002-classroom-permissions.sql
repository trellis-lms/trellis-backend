--liquibase formatted sql

--changeset tam.nguyenthanh:classroom-002-classroom-permissions
--comment: Permissions of the module (ClassroomPermissions). Teachers read and manage their own classes (the owner check in the application keeps one teacher out of another's); learners join with a code and read the classes they are in.
INSERT INTO permission (code, module) VALUES
  ('class:read', 'classroom'),
  ('class:manage', 'classroom'),
  ('class:join', 'classroom');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('instructor', 'class:read'),
               ('instructor', 'class:manage'),
               ('learner', 'class:join')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'class:%';
--rollback DELETE FROM permission WHERE module = 'classroom';
