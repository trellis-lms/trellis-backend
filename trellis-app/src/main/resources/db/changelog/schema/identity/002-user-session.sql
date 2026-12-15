--liquibase formatted sql

--changeset tam.nguyenthanh:identity-002-user-session
--comment: Native sessions in two tables (ADR 0009). user_session is the live state, read on every
--comment: native request and purged once no token can reach a row, so it stays narrow. Only token
--comment: hashes are stored; VARCHAR, not CHAR, because bpchar blank-pads and ignores trailing spaces,
--comment: the wrong semantics for a digest. end_reason says why a session ended (error mapping) and
--comment: previous_refresh_token_hash is the token it rotated away from (refresh grace).
--comment: user_session_history is the permanent, never-deleted record: written in the transaction that
--comment: opens the session, closed once when it ends (EXPIRED when the purge removes a row that never
--comment: ended explicitly). The replacement chain and the client IP and user agent live only there.
--comment: No foreign keys (ADR 0004): user_id is the id of a users row, and the live session row is purged
--comment: while its history stays, so session_id and replaced_by_session_id name rows that may be gone.
--comment: Accounts are disabled, never deleted, so history keeps its user.
CREATE SEQUENCE user_session_id_seq INCREMENT BY 1;
CREATE TABLE user_session (
    id                          BIGINT      DEFAULT nextval('user_session_id_seq') PRIMARY KEY,
    user_id                     BIGINT      NOT NULL,
    access_token_hash           VARCHAR(64) NOT NULL,
    refresh_token_hash          VARCHAR(64) NOT NULL,
    previous_refresh_token_hash VARCHAR(64),
    access_expires_at           TIMESTAMPTZ NOT NULL,
    refresh_expires_at          TIMESTAMPTZ NOT NULL,
    created_at                  TIMESTAMPTZ NOT NULL,
    rotated_at                  TIMESTAMPTZ,
    revoked_at                  TIMESTAMPTZ,
    end_reason                  VARCHAR(24),
    CONSTRAINT uq_user_session_access_token UNIQUE (access_token_hash),
    CONSTRAINT uq_user_session_refresh_token UNIQUE (refresh_token_hash),
    CONSTRAINT ck_user_session_end_reason
        CHECK (end_reason IN ('LOGOUT', 'REPLACED', 'PASSWORD_RESET', 'REPLAY')),
    CONSTRAINT ck_user_session_end_reason_revoked
        CHECK ((end_reason IS NULL) = (revoked_at IS NULL)),
    CONSTRAINT ck_user_session_previous_refresh_rotated
        CHECK (previous_refresh_token_hash IS NULL OR rotated_at IS NOT NULL)
);
ALTER SEQUENCE user_session_id_seq OWNED BY user_session.id;
-- Sign-in replacement and password reset end the account's active sessions; ended rows never qualify.
CREATE INDEX ix_user_session_active_user ON user_session (user_id) WHERE revoked_at IS NULL;
-- Refresh grace looks a session up by the token it rotated away from.
CREATE INDEX ix_user_session_previous_refresh_token ON user_session (previous_refresh_token_hash)
    WHERE previous_refresh_token_hash IS NOT NULL;
-- The purge job scans by refresh expiry.
CREATE INDEX ix_user_session_refresh_expires ON user_session (refresh_expires_at);

CREATE TABLE user_session_history (
    session_id             BIGINT       PRIMARY KEY,
    user_id                BIGINT       NOT NULL,
    created_at             TIMESTAMPTZ  NOT NULL,
    ended_at               TIMESTAMPTZ,
    end_reason             VARCHAR(24),
    replaced_by_session_id BIGINT,
    client_ip              INET,
    user_agent             VARCHAR(512),
    CONSTRAINT ck_user_session_history_end_reason
        CHECK (end_reason IN ('LOGOUT', 'REPLACED', 'PASSWORD_RESET', 'REPLAY', 'EXPIRED')),
    CONSTRAINT ck_user_session_history_ended
        CHECK ((end_reason IS NULL) = (ended_at IS NULL)),
    CONSTRAINT ck_user_session_history_replacement
        CHECK ((replaced_by_session_id IS NOT NULL) = (end_reason IS NOT DISTINCT FROM 'REPLACED'))
);
-- Per-account chronological reads for sign-in investigations.
CREATE INDEX ix_user_session_history_user_created ON user_session_history (user_id, created_at);
--rollback DROP TABLE user_session_history;
--rollback DROP TABLE user_session;
