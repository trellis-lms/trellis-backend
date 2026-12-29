--liquibase formatted sql

--changeset tam.nguyenthanh:identity-025-account-exists-notice
--comment: The notice mailed when someone registers an address that has an account is queued like the
--comment: other account mails, and lives by a user_action_token row of its own kind.
ALTER TABLE user_action_token DROP CONSTRAINT ck_user_action_token_type;
ALTER TABLE user_action_token ADD CONSTRAINT ck_user_action_token_type
    CHECK (token_type IN ('VERIFY_EMAIL', 'RESET_PASSWORD', 'ACCOUNT_EXISTS_NOTICE'));
--rollback DELETE FROM user_action_token WHERE token_type = 'ACCOUNT_EXISTS_NOTICE';
--rollback ALTER TABLE user_action_token DROP CONSTRAINT ck_user_action_token_type;
--rollback ALTER TABLE user_action_token ADD CONSTRAINT ck_user_action_token_type CHECK (token_type IN ('VERIFY_EMAIL', 'RESET_PASSWORD'));
