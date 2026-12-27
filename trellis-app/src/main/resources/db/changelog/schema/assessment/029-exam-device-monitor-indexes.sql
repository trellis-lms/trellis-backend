--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-029-exam-device-monitor-indexes
--comment: The monitoring lists page newest first by (created_at, id).
CREATE INDEX ix_exam_device_event_created ON exam_device_event (created_at DESC, id DESC);
CREATE INDEX ix_exam_attempt_binding_created ON exam_attempt_binding (created_at DESC, id DESC);
--rollback DROP INDEX ix_exam_attempt_binding_created;
--rollback DROP INDEX ix_exam_device_event_created;
