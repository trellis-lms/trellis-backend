--liquibase formatted sql

--changeset tam.nguyenthanh:identity-022-oauth-link-request
--comment: A verified external identity waiting for the password of the account that has its email (ADR
--comment: 0025). Only the hash of the single-use link token is stored; attempts bounds password guesses
--comment: per token and consumed_at makes a replay a no-op. Expired rows are purged. user_id is the id
--comment: of a users row (no foreign key, ADR 0004).
CREATE SEQUENCE oauth_link_request_id_seq INCREMENT BY 1;
CREATE TABLE oauth_link_request (
    id          BIGINT       DEFAULT nextval('oauth_link_request_id_seq') PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    issuer      VARCHAR(512) NOT NULL,
    external_id VARCHAR(255) NOT NULL,
    email       VARCHAR(320) NOT NULL,
    token_hash  VARCHAR(64)  NOT NULL,
    attempts    INTEGER      NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    consumed_at TIMESTAMPTZ,
    CONSTRAINT uq_oauth_link_request_token UNIQUE (token_hash)
);
ALTER SEQUENCE oauth_link_request_id_seq OWNED BY oauth_link_request.id;
CREATE INDEX ix_oauth_link_request_outstanding ON oauth_link_request (user_id)
    WHERE consumed_at IS NULL;
CREATE INDEX ix_oauth_link_request_expires ON oauth_link_request (expires_at);
--rollback DROP TABLE oauth_link_request;
