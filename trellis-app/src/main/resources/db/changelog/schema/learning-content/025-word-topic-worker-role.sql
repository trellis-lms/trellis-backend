--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-025-word-topic-worker-role
--comment: word-topic-worker is a service role holding exactly one permission: write the topic a saved
--comment: word was sorted into. It reads nothing.
INSERT INTO permission (code, module) VALUES ('review-topic:record', 'learning-content');

INSERT INTO role (tenant_id, name, description, created_at) VALUES
    (NULL, 'word-topic-worker', 'Records the topic of saved words sorted by the worker',
     TIMESTAMPTZ '2026-12-25 00:00:00+00');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, 'review-topic:record' FROM role r
 WHERE r.tenant_id IS NULL AND r.name = 'word-topic-worker';
--rollback DELETE FROM role_permission WHERE permission = 'review-topic:record';
--rollback DELETE FROM role WHERE tenant_id IS NULL AND name = 'word-topic-worker';
--rollback DELETE FROM permission WHERE code = 'review-topic:record';
