--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-025-review-game-permissions
--comment: Students replay their own released papers as games. The application keeps each to their own.
INSERT INTO permission (code, module) VALUES
  ('review-game:use', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('learner', 'review-game:use')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'review-game:use';
--rollback DELETE FROM permission WHERE code = 'review-game:use';
