--liquibase formatted sql

--changeset tam.nguyenthanh:notification-002-notification-stats
--comment: Read models fed by notification.published and rebuildable from the notification table, so
--comment: losing them loses nothing. notification_stats belongs to the Java NotificationStatsProjection.
--comment: notification_stats_counter belongs to the Python notification-stats worker when it shares this
--comment: database; the worker creates the same DDL from its own dev copy, hence IF NOT EXISTS - keep
--comment: both in step.
CREATE TABLE notification_stats (
    notification_code  VARCHAR(17) PRIMARY KEY,
    publish_count      INTEGER     NOT NULL,
    first_published_at TIMESTAMPTZ,
    last_published_at  TIMESTAMPTZ,
    updated_at         TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS notification_stats_counter (
    counter_key VARCHAR(100) PRIMARY KEY,
    value       BIGINT       NOT NULL DEFAULT 0,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
--rollback DROP TABLE notification_stats_counter;
--rollback DROP TABLE notification_stats;
