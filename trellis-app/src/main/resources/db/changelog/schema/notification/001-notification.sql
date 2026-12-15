--liquibase formatted sql

--changeset tam.nguyenthanh:notification-001-notification
--comment: Notification aggregate of the sample module. code is the public id (unique, the lookup key of
--comment: every endpoint); version is the optimistic lock and the ETag. The created index matches the
--comment: list API's keyset order (created_at DESC, id DESC). Sequence increment stays 1 because native
--comment: defaults and Hibernate share it (ADR 0004). author_id and published_by are ids of users rows (ADR 0013),
--comment: NULL when the system acted, which has no row.
CREATE SEQUENCE notification_id_seq INCREMENT BY 1;
CREATE TABLE notification (
    id                 BIGINT       DEFAULT nextval('notification_id_seq') PRIMARY KEY,
    code               VARCHAR(17)  NOT NULL,
    title              VARCHAR(200) NOT NULL,
    body               TEXT         NOT NULL,
    severity           VARCHAR(16)  NOT NULL,
    audience           VARCHAR(16)  NOT NULL,
    status             VARCHAR(16)  NOT NULL,
    author_id          BIGINT,
    version            BIGINT       NOT NULL,
    publish_count      INTEGER      NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ  NOT NULL,
    updated_at         TIMESTAMPTZ  NOT NULL,
    first_published_at TIMESTAMPTZ,
    published_at       TIMESTAMPTZ,
    published_by       BIGINT,
    archived_at        TIMESTAMPTZ,
    CONSTRAINT uq_notification_code UNIQUE (code)
);
ALTER SEQUENCE notification_id_seq OWNED BY notification.id;
CREATE INDEX ix_notification_created ON notification (created_at DESC, id DESC);
--rollback DROP TABLE notification;
