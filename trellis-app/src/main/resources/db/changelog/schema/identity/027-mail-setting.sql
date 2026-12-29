--liquibase formatted sql

--changeset tam.nguyenthanh:identity-027-mail-setting
--comment: The one mail server account mail is sent through, set by an administrator. The password is
--comment: sealed by the provider key ring and bound to host, port, security and user name.
CREATE TABLE mail_setting (
    id                  SMALLINT     NOT NULL,
    host                VARCHAR(253) NOT NULL,
    port                INTEGER      NOT NULL,
    security            VARCHAR(8)   NOT NULL,
    username            VARCHAR(254),
    password_key_id     VARCHAR(64),
    password_nonce      BYTEA,
    password_ciphertext BYTEA,
    password_changed_at TIMESTAMPTZ,
    from_name           VARCHAR(100) NOT NULL,
    from_address        VARCHAR(254) NOT NULL,
    version             BIGINT       NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL,
    updated_by          BIGINT,
    last_test_at        TIMESTAMPTZ,
    last_test_outcome   VARCHAR(24),
    CONSTRAINT pk_mail_setting PRIMARY KEY (id),
    CONSTRAINT ck_mail_setting_singleton CHECK (id = 1),
    CONSTRAINT ck_mail_setting_port CHECK (port BETWEEN 1 AND 65535),
    CONSTRAINT ck_mail_setting_security CHECK (security IN ('STARTTLS', 'TLS')),
    CONSTRAINT ck_mail_setting_password CHECK (
        (password_key_id IS NULL) = (password_ciphertext IS NULL)
        AND (password_nonce IS NULL) = (password_ciphertext IS NULL)),
    CONSTRAINT ck_mail_setting_version CHECK (version >= 1)
);
--rollback DROP TABLE mail_setting;
