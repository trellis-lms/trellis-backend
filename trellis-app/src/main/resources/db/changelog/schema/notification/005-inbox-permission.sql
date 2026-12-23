--liquibase formatted sql

--changeset tam.nguyenthanh:notification-005-inbox-permission
--comment: Every signed-in teacher and student has an inbox, so notification-inbox:use goes to the roles an
--comment: account holds (learner, instructor) as well as the notification and operator roles.
INSERT INTO permission (code, module) VALUES ('notification-inbox:use', 'notification');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, 'notification-inbox:use'
  FROM role r
 WHERE r.tenant_id IS NULL
   AND r.name IN ('learner', 'instructor', 'staff', 'notification-reader', 'notification-admin',
                  'platform-admin')
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'notification-inbox:use';
--rollback DELETE FROM permission WHERE code = 'notification-inbox:use';
