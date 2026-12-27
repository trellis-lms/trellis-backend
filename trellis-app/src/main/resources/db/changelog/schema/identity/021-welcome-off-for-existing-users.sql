--liquibase formatted sql
--changeset tam.nguyenthanh:identity-021-welcome-off-for-existing-users
--comment: The welcome dialog is for someone new. People who already have an account know their way around,
--comment: so it is recorded as closed for them in both roles; they can still replay it from their account.
INSERT INTO user_guide_preference (user_id, role, guide_key, enabled, updated_at)
SELECT u.id, r.role, 'welcome', FALSE, now()
  FROM users u
 CROSS JOIN (VALUES ('TEACHER'), ('STUDENT')) AS r (role)
 WHERE u.type = 'USER'
ON CONFLICT (user_id, role, guide_key) DO NOTHING;
--rollback DELETE FROM user_guide_preference WHERE guide_key = 'welcome' AND enabled = FALSE;
