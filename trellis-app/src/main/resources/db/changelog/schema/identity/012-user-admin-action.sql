--liquibase formatted sql

--changeset tam.nguyenthanh:identity-012-user-admin-action
--comment: Permanent record of what an administrator did to an account (suspend, restore, end one session or
--comment: all of them) and why. audit_event has no payload column, so the reason the action requires cannot
--comment: live there; every action also writes the usual audit_event row, which says who and when. user_id
--comment: is the id of a users row and session_id the id of a session that the purge may already have deleted
--comment: (no foreign keys, ADR 0004; accounts are disabled, never deleted). actor_type and actor_id echo the
--comment: audit row, because a person can lose an account while history stays. The index serves the
--comment: per-account history in id order.
CREATE SEQUENCE user_admin_action_id_seq INCREMENT BY 1;
CREATE TABLE user_admin_action (
    id          BIGINT       DEFAULT nextval('user_admin_action_id_seq') PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    action      VARCHAR(24)  NOT NULL,
    session_id  BIGINT,
    reason      VARCHAR(500) NOT NULL,
    actor_type  VARCHAR(16)  NOT NULL,
    actor_id    VARCHAR(200) NOT NULL,
    occurred_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_user_admin_action_action
        CHECK (action IN ('SUSPENDED', 'RESTORED', 'SESSION_REVOKED', 'SESSIONS_REVOKED')),
    CONSTRAINT ck_user_admin_action_session
        CHECK ((session_id IS NOT NULL) = (action = 'SESSION_REVOKED')),
    CONSTRAINT ck_user_admin_action_reason CHECK (length(btrim(reason)) > 0)
);
ALTER SEQUENCE user_admin_action_id_seq OWNED BY user_admin_action.id;
CREATE INDEX ix_user_admin_action_user ON user_admin_action (user_id, id);
--rollback DROP TABLE user_admin_action;
