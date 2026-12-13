--liquibase formatted sql

--changeset tam.nguyenthanh:identity-007-user-session-single-active
--comment: Live session state for single-active-session enforcement (ADR 0009, docs/tasks/TL-163): why
--comment: a session ended (error mapping) and the refresh token it rotated away from (refresh grace).
--comment: user_session stays narrow because it is read on every native request and purged once no
--comment: token can reach a row; permanent provenance goes to user_session_history.
ALTER TABLE user_session
    ADD COLUMN end_reason                  VARCHAR(24),
    ADD COLUMN previous_refresh_token_hash VARCHAR(64),
    ADD CONSTRAINT ck_user_session_end_reason
        CHECK (end_reason IN ('LOGOUT', 'REPLACED', 'PASSWORD_RESET', 'REPLAY')),
    ADD CONSTRAINT ck_user_session_end_reason_revoked
        CHECK ((end_reason IS NULL) = (revoked_at IS NULL)),
    ADD CONSTRAINT ck_user_session_previous_refresh_rotated
        CHECK (previous_refresh_token_hash IS NULL OR rotated_at IS NOT NULL);

-- Sign-in replacement finds the account's active sessions; ended rows never qualify.
CREATE INDEX ix_user_session_active_user ON user_session (user_id) WHERE revoked_at IS NULL;
-- Refresh grace looks a session up by the token it rotated away from.
CREATE INDEX ix_user_session_previous_refresh_token ON user_session (previous_refresh_token_hash)
    WHERE previous_refresh_token_hash IS NOT NULL;
-- The purge job scans by refresh expiry.
CREATE INDEX ix_user_session_refresh_expires ON user_session (refresh_expires_at);
--rollback DROP INDEX ix_user_session_refresh_expires;
--rollback DROP INDEX ix_user_session_previous_refresh_token;
--rollback DROP INDEX ix_user_session_active_user;
--rollback ALTER TABLE user_session DROP CONSTRAINT ck_user_session_previous_refresh_rotated, DROP CONSTRAINT ck_user_session_end_reason_revoked, DROP CONSTRAINT ck_user_session_end_reason, DROP COLUMN previous_refresh_token_hash, DROP COLUMN end_reason;

--changeset tam.nguyenthanh:identity-008-user-session-history
--comment: Permanent, never-deleted record of every native session (ADR 0009): written in the same
--comment: transaction as the session opens, closed once when it ends (EXPIRED when the purge removes a
--comment: live row that never ended explicitly). The replacement chain (A -> B -> A) and the client IP
--comment: and user agent kept for proxy sign-in investigations live only here. No foreign keys: the
--comment: live row is purged while its history stays (ADR 0004 keeps aggregates unlinked).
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

-- Per-account chronological reads (investigations, TL-165).
CREATE INDEX ix_user_session_history_user_created ON user_session_history (user_id, created_at);
--rollback DROP TABLE user_session_history;
