--liquibase formatted sql

--changeset tam.nguyenthanh:identity-003-user-action-token
--comment: Single-use email verification and password reset tokens; only the hash is stored and
--comment: consumed_at makes a replay a no-op. Issuing a token retires the outstanding one of the same
--comment: kind under a user row lock; the partial unique index is the database backstop for that rule,
--comment: so a code path that skips the lock fails instead of leaving two live links. user_id is the
--comment: id of a users row (no foreign key, ADR 0004).
CREATE SEQUENCE user_action_token_id_seq INCREMENT BY 1;
CREATE TABLE user_action_token (
    id          BIGINT      DEFAULT nextval('user_action_token_id_seq') PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    token_type  VARCHAR(24) NOT NULL,
    token_hash  VARCHAR(64) NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    CONSTRAINT uq_user_action_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_user_action_token_type CHECK (token_type IN ('VERIFY_EMAIL', 'RESET_PASSWORD'))
);
ALTER SEQUENCE user_action_token_id_seq OWNED BY user_action_token.id;
CREATE UNIQUE INDEX uq_user_action_token_outstanding ON user_action_token (user_id, token_type)
    WHERE consumed_at IS NULL;
--rollback DROP TABLE user_action_token;
