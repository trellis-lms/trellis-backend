--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-028-exam-device-read-permission
--comment: An administrator may see the device conflicts and open exam locks of every round; a teacher sees those of their own rounds under exam-round:manage.
INSERT INTO permission (code, module) VALUES
  ('exam-device:read', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, 'exam-device:read'
  FROM role r
 WHERE r.tenant_id IS NULL AND r.name = 'platform-admin'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'exam-device:read';
--rollback DELETE FROM permission WHERE code = 'exam-device:read';
