--liquibase formatted sql

--changeset tam.nguyenthanh:identity-013-session-end-reasons
--comment: An administrator can end a session (ADMIN_REVOKED) and suspending an account ends all of its
--comment: sessions (ACCOUNT_DISABLED). Both reasons are written to the live row and to the permanent history,
--comment: so both CHECK constraints grow by the same two values. The new constraints accept every old
--comment: value, so no existing row can violate them; the table rewrite lock is brief. The rollback fails
--comment: while a row with a new reason exists, which is the safe answer: it never rewrites history.
ALTER TABLE user_session DROP CONSTRAINT ck_user_session_end_reason;
ALTER TABLE user_session ADD CONSTRAINT ck_user_session_end_reason
    CHECK (end_reason IN ('LOGOUT', 'REPLACED', 'PASSWORD_RESET', 'REPLAY', 'ADMIN_REVOKED', 'ACCOUNT_DISABLED'));
ALTER TABLE user_session_history DROP CONSTRAINT ck_user_session_history_end_reason;
ALTER TABLE user_session_history ADD CONSTRAINT ck_user_session_history_end_reason
    CHECK (end_reason IN ('LOGOUT', 'REPLACED', 'PASSWORD_RESET', 'REPLAY', 'EXPIRED', 'ADMIN_REVOKED', 'ACCOUNT_DISABLED'));
--rollback ALTER TABLE user_session_history DROP CONSTRAINT ck_user_session_history_end_reason;
--rollback ALTER TABLE user_session_history ADD CONSTRAINT ck_user_session_history_end_reason CHECK (end_reason IN ('LOGOUT', 'REPLACED', 'PASSWORD_RESET', 'REPLAY', 'EXPIRED'));
--rollback ALTER TABLE user_session DROP CONSTRAINT ck_user_session_end_reason;
--rollback ALTER TABLE user_session ADD CONSTRAINT ck_user_session_end_reason CHECK (end_reason IN ('LOGOUT', 'REPLACED', 'PASSWORD_RESET', 'REPLAY'));
