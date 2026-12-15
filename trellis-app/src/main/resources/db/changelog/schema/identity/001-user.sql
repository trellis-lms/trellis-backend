--liquibase formatted sql

--changeset tam.nguyenthanh:identity-001-user
--comment: One row per principal that can own data or hold a grant (ADR 0013): a native account, an
--comment: external (OIDC) user, or a service. type tells people from machines. email is the native login
--comment: id and the target of every sign-in lookup, hence unique; it is NULL for a principal that has no
--comment: native login (an external account keeps its provider email on user_identity only, so an equal
--comment: email never collides with or links to a native account). status gates sign-in. The table is plural because "user" is reserved in
--comment: PostgreSQL. The local sign-in credential (the password hash today; lockout and MFA data later)
--comment: shares the user's primary key in its own table, user_credential, so reading a user never
--comment: carries it (ADR 0004: shared PK with explicit new-state tracking). The credential's primary key
--comment: is also a foreign key to users (ADR 0013); parent rows are never deleted, accounts are disabled.
--comment: Sequence increment stays 1 because native defaults and Hibernate share it (ADR 0004).
CREATE SEQUENCE users_id_seq INCREMENT BY 1;
CREATE TABLE users (
    id                BIGINT       DEFAULT nextval('users_id_seq') PRIMARY KEY,
    type              VARCHAR(16)  NOT NULL,
    email             VARCHAR(320),
    display_name      VARCHAR(200) NOT NULL,
    status            VARCHAR(24)  NOT NULL,
    email_verified_at TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL,
    updated_at        TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_type CHECK (type IN ('HUMAN', 'SERVICE')),
    CONSTRAINT ck_users_status CHECK (status IN ('PENDING_VERIFICATION', 'ACTIVE', 'DISABLED'))
);
ALTER SEQUENCE users_id_seq OWNED BY users.id;

-- How an external principal signs in. (issuer, kind, external_id) is the lookup of every token request, so
-- the unique constraint is its index; user_id is covered by the second index for the reverse read.
-- Sizes bound what a token can make us store: an oversized claim is rejected, never truncated, because
-- truncation could merge two principals. external_id is the token subject, or the client id of a service.
CREATE SEQUENCE user_identity_id_seq INCREMENT BY 1;
CREATE TABLE user_identity (
    id          BIGINT       DEFAULT nextval('user_identity_id_seq') PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    kind        VARCHAR(16)  NOT NULL,
    issuer      VARCHAR(512) NOT NULL,
    external_id VARCHAR(255) NOT NULL,
    email       VARCHAR(320),
    created_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_user_identity_user_id FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uq_user_identity_external UNIQUE (issuer, kind, external_id),
    CONSTRAINT ck_user_identity_kind CHECK (kind IN ('USER', 'SERVICE'))
);
ALTER SEQUENCE user_identity_id_seq OWNED BY user_identity.id;
-- Looks an account's identity up (used by the delegated-user and grant checks), and backs the foreign key.
CREATE INDEX ix_user_identity_user ON user_identity (user_id);

CREATE TABLE user_credential (
    user_id             BIGINT       PRIMARY KEY,
    password_hash       VARCHAR(100) NOT NULL,
    password_changed_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_user_credential_user_id FOREIGN KEY (user_id) REFERENCES users (id)
);
--rollback DROP TABLE user_identity;
--rollback DROP TABLE user_credential;
--rollback DROP TABLE users;
