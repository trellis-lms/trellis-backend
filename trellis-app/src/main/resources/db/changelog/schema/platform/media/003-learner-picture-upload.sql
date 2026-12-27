--liquibase formatted sql

--changeset tam.nguyenthanh:platform-media-003-learner-picture-upload
--comment: Learners upload the pictures of their own practice sets. A picture still opens only to its owner unless a module's access policy says more, and one no content takes is removed by the clean-up.
INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('learner', 'media:upload')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'media:upload' AND role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'learner');
