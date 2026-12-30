--liquibase formatted sql

--changeset tam.nguyenthanh:identity-029-start-teaching
--comment: Whether people may give themselves the instructor role (on by default, one more switch of the
--comment: sign-in settings, same revision and history), and which global grants an administrator took away.
--comment: A revoked grant is deleted and audit_event does not say whose it was, so without the second table
--comment: a removed teacher could simply switch teaching on again. user_id and role_id carry no foreign
--comment: key (ADR 0004). Grants revoked before this changeset are not known.
ALTER TABLE auth_method_setting
    ADD COLUMN self_teaching_enabled BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE auth_method_setting_history
    ADD COLUMN self_teaching_enabled BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE role_grant_removal (
    user_id    BIGINT       NOT NULL,
    role_id    BIGINT       NOT NULL,
    removed_at TIMESTAMPTZ  NOT NULL,
    removed_by VARCHAR(200) NOT NULL,
    CONSTRAINT pk_role_grant_removal PRIMARY KEY (user_id, role_id)
);
--rollback DROP TABLE role_grant_removal;
--rollback ALTER TABLE auth_method_setting_history DROP COLUMN self_teaching_enabled;
--rollback ALTER TABLE auth_method_setting DROP COLUMN self_teaching_enabled;
