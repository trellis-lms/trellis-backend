--liquibase formatted sql
--changeset tam.nguyenthanh:notification-006-notification-published-index
--comment: The notification list filters by a publication range. Without this an old range walked the whole
--comment: created index; evidence in docs/tasks/TL-210.
CREATE INDEX ix_notification_published ON notification (published_at);
--rollback DROP INDEX ix_notification_published;
