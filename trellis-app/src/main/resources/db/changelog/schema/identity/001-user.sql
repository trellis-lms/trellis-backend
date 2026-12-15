--liquibase formatted sql

--changeset tam.nguyenthanh:identity-001-user
--comment: One row per principal that can own data or hold a grant (ADR 0013): a native account, an
--comment: external (OIDC) user, or a service. type: USER is a person, SERVICE is an automated program
--comment: (the same two values as user_identity.kind). email is the native login id and the target of
--comment: every sign-in lookup, hence unique; it is NULL for a principal that has no native login (an
--comment: external account keeps its provider email on user_identity only, so an equal email never
--comment: collides with or links to a native account). status gates sign-in. The table is plural
--comment: because "user" is reserved in PostgreSQL. The local sign-in credential (the password hash
--comment: today; lockout and MFA data later) shares the user's primary key in its own table,
--comment: user_credential, so reading a user never carries it (ADR 0004: shared PK with explicit
--comment: new-state tracking). The credential's primary key is the user's id; no foreign keys, as
--comment: everywhere (ADR 0004): relations are named by id.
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
    CONSTRAINT ck_users_type CHECK (type IN ('USER', 'SERVICE')),
    CONSTRAINT ck_users_status CHECK (status IN ('PENDING_VERIFICATION', 'ACTIVE', 'DISABLED'))
);
ALTER SEQUENCE users_id_seq OWNED BY users.id;

-- How an external principal signs in. (issuer, kind, external_id) is the lookup of every token request, so
-- the unique constraint is its index; user_id (the id of a users row, no foreign key) has the second index.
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
    CONSTRAINT uq_user_identity_external UNIQUE (issuer, kind, external_id),
    CONSTRAINT ck_user_identity_kind CHECK (kind IN ('USER', 'SERVICE'))
);
ALTER SEQUENCE user_identity_id_seq OWNED BY user_identity.id;
-- Looks an account's identity up by user id (used by the delegated-user and grant checks).
CREATE INDEX ix_user_identity_user ON user_identity (user_id);

CREATE TABLE user_credential (
    user_id             BIGINT       PRIMARY KEY,
    password_hash       VARCHAR(100) NOT NULL,
    password_changed_at TIMESTAMPTZ  NOT NULL
);
--rollback DROP TABLE user_identity;
--rollback DROP TABLE user_credential;
--rollback DROP TABLE users;
