--liquibase formatted sql

--changeset tam.nguyenthanh:identity-005-auth-method-setting
--comment: Which sign-in methods are enabled (password, Google via OIDC). A singleton row (id = 1) with an
--comment: optimistic version, so concurrent admin edits cannot overwrite each other, and a CHECK that one
--comment: method stays enabled, so a setting can never lock every user out. Every revision is kept in
--comment: auth_method_setting_history for the audit trail (docs/tasks/TL-7). The singleton row and its
--comment: first revision are required data: the sign-in rules and app config read the row.
CREATE TABLE auth_method_setting (
    id               SMALLINT     PRIMARY KEY,
    password_enabled BOOLEAN      NOT NULL,
    google_enabled   BOOLEAN      NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    updated_by       VARCHAR(200) NOT NULL,
    version          BIGINT       NOT NULL,
    CONSTRAINT ck_auth_method_setting_singleton CHECK (id = 1),
    CONSTRAINT ck_auth_method_setting_at_least_one CHECK (password_enabled OR google_enabled)
);

CREATE SEQUENCE auth_method_setting_history_id_seq INCREMENT BY 1;
CREATE TABLE auth_method_setting_history (
    id               BIGINT       DEFAULT nextval('auth_method_setting_history_id_seq') PRIMARY KEY,
    revision         BIGINT       NOT NULL,
    password_enabled BOOLEAN      NOT NULL,
    google_enabled   BOOLEAN      NOT NULL,
    reason           VARCHAR(500) NOT NULL,
    changed_by       VARCHAR(200) NOT NULL,
    changed_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_auth_method_setting_history_revision UNIQUE (revision)
);
ALTER SEQUENCE auth_method_setting_history_id_seq OWNED BY auth_method_setting_history.id;

INSERT INTO auth_method_setting (id, password_enabled, google_enabled, updated_at, updated_by, version)
VALUES (1, TRUE, FALSE, CURRENT_TIMESTAMP, 'system', 1);

INSERT INTO auth_method_setting_history (revision, password_enabled, google_enabled, reason, changed_by, changed_at)
VALUES (1, TRUE, FALSE, 'Initial platform default', 'system', CURRENT_TIMESTAMP);
--rollback DROP TABLE auth_method_setting_history;
--rollback DROP TABLE auth_method_setting;
