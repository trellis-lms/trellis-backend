--liquibase formatted sql

--changeset tam.nguyenthanh:identity-001-user
--comment: Native user aggregate. email is the public login id and the target of every sign-in lookup,
--comment: hence unique; status gates sign-in. The table is plural because "user" is reserved in
--comment: PostgreSQL. The local sign-in credential (the password hash today; lockout and MFA data later)
--comment: shares the user's primary key in its own table, user_credential, so reading a user never
--comment: carries it (ADR 0004: shared PK with explicit new-state tracking). The credential's primary key
--comment: is also a foreign key to users (ADR 0013); parent rows are never deleted, accounts are disabled.
--comment: Sequence increment stays 1 because native defaults and Hibernate share it (ADR 0004).
CREATE SEQUENCE users_id_seq INCREMENT BY 1;
CREATE TABLE users (
    id                BIGINT       DEFAULT nextval('users_id_seq') PRIMARY KEY,
    email             VARCHAR(320) NOT NULL,
    display_name      VARCHAR(200) NOT NULL,
    status            VARCHAR(24)  NOT NULL,
    email_verified_at TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL,
    updated_at        TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_status CHECK (status IN ('PENDING_VERIFICATION', 'ACTIVE', 'DISABLED'))
);
ALTER SEQUENCE users_id_seq OWNED BY users.id;

CREATE TABLE user_credential (
    user_id             BIGINT       PRIMARY KEY,
    password_hash       VARCHAR(100) NOT NULL,
    password_changed_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_user_credential_user_id FOREIGN KEY (user_id) REFERENCES users (id)
);
--rollback DROP TABLE user_credential;
--rollback DROP TABLE users;
