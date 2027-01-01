--liquibase formatted sql

--changeset tam.nguyenthanh:identity-031-user-delete-and-email-change
--comment: An administrator can delete an account (user:delete, platform-admin only) and change its
--comment: address: a verification link then carries the new address, and the account moves to it only
--comment: when the link is opened.
ALTER TABLE user_action_token ADD COLUMN new_email VARCHAR(320);
INSERT INTO permission (code, module) VALUES ('user:delete', 'identity')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role_id, permission)
SELECT id, 'user:delete' FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'user:delete';
--rollback DELETE FROM permission WHERE code = 'user:delete';
--rollback ALTER TABLE user_action_token DROP COLUMN new_email;
