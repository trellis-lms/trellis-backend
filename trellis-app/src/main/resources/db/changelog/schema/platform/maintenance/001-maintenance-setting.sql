--liquibase formatted sql

--changeset tam.nguyenthanh:platform-maintenance-001-maintenance-setting
--comment: Platform maintenance mode (TL-195). A singleton row (id = 1) read by the request gate on every API call
--comment: while cached, and edited by an administrator. version guards concurrent edits; updated_by is the users.id
--comment: of the editor, NULL for the seed and system actors (no foreign key, ADR 0004). A CHECK keeps the visitor
--comment: message non-blank while the mode is on, so the maintenance page is never empty. The disabled seed row is
--comment: required data: the gate and the public status endpoint read it.
CREATE TABLE platform_maintenance (
    id         SMALLINT      PRIMARY KEY,
    enabled    BOOLEAN       NOT NULL,
    title      VARCHAR(120)  NOT NULL,
    message    VARCHAR(1000) NOT NULL,
    version    BIGINT        NOT NULL,
    updated_at TIMESTAMPTZ   NOT NULL,
    updated_by BIGINT        NULL,
    CONSTRAINT ck_platform_maintenance_singleton CHECK (id = 1),
    CONSTRAINT ck_platform_maintenance_message_required CHECK (NOT enabled OR length(btrim(message)) > 0)
);

INSERT INTO platform_maintenance (id, enabled, title, message, version, updated_at, updated_by)
VALUES (1, FALSE, '', '', 1, CURRENT_TIMESTAMP, NULL);
--rollback DROP TABLE platform_maintenance;
