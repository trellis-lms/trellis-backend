--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-027-exam-recovery-permission
--comment: An administrator may move any running exam attempt to another device; a teacher does so only for their own rounds, under exam-round:manage.
INSERT INTO permission (code, module) VALUES
  ('exam-attempt:recover', 'assessment');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, 'exam-attempt:recover'
  FROM role r
 WHERE r.tenant_id IS NULL AND r.name = 'platform-admin'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'exam-attempt:recover';
--rollback DELETE FROM permission WHERE code = 'exam-attempt:recover';
