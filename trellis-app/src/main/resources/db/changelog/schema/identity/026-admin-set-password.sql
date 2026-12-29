--liquibase formatted sql

--changeset tam.nguyenthanh:identity-026-admin-set-password
--comment: An administrator can set a temporary password. must_change marks a password somebody else
--comment: chose: it opens no session until its owner replaces it. The action is kept with its reason
--comment: like the other account actions, the mail about it lives by a user_action_token row of its own
--comment: kind, and user:set-password goes to the platform-admin system role.
ALTER TABLE user_credential ADD COLUMN must_change BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE user_admin_action DROP CONSTRAINT ck_user_admin_action_action;
ALTER TABLE user_admin_action ADD CONSTRAINT ck_user_admin_action_action
    CHECK (action IN ('SUSPENDED', 'RESTORED', 'SESSION_REVOKED', 'SESSIONS_REVOKED', 'PASSWORD_SET'));
ALTER TABLE user_action_token DROP CONSTRAINT ck_user_action_token_type;
ALTER TABLE user_action_token ADD CONSTRAINT ck_user_action_token_type
    CHECK (token_type IN ('VERIFY_EMAIL', 'RESET_PASSWORD', 'ACCOUNT_EXISTS_NOTICE', 'PASSWORD_SET_NOTICE'));
INSERT INTO permission (code, module) VALUES ('user:set-password', 'identity')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role_id, permission)
SELECT id, 'user:set-password' FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'user:set-password';
--rollback DELETE FROM permission WHERE code = 'user:set-password';
--rollback DELETE FROM user_action_token WHERE token_type = 'PASSWORD_SET_NOTICE';
--rollback ALTER TABLE user_action_token DROP CONSTRAINT ck_user_action_token_type;
--rollback ALTER TABLE user_action_token ADD CONSTRAINT ck_user_action_token_type CHECK (token_type IN ('VERIFY_EMAIL', 'RESET_PASSWORD', 'ACCOUNT_EXISTS_NOTICE'));
--rollback DELETE FROM user_admin_action WHERE action = 'PASSWORD_SET';
--rollback ALTER TABLE user_admin_action DROP CONSTRAINT ck_user_admin_action_action;
--rollback ALTER TABLE user_admin_action ADD CONSTRAINT ck_user_admin_action_action CHECK (action IN ('SUSPENDED', 'RESTORED', 'SESSION_REVOKED', 'SESSIONS_REVOKED'));
--rollback ALTER TABLE user_credential DROP COLUMN must_change;
