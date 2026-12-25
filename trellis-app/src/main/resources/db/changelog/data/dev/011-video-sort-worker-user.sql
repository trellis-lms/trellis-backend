--liquibase formatted sql

--changeset tam.nguyenthanh:dev-011-video-sort-worker-user
--comment: LOCAL ONLY. The account the video sorting worker delegates to through X-Internal-Key +
--comment: X-User-Id, with the video-sort-worker role granted everywhere. No user_credential row, so it
--comment: cannot sign in with a password.
INSERT INTO users (type, email, display_name, status, email_verified_at, created_at, updated_at) VALUES
    ('SERVICE', 'video-sort-worker@example.test', 'Dev Video Sort Worker', 'ACTIVE',
     TIMESTAMPTZ '2026-12-25 00:00:00+00', TIMESTAMPTZ '2026-12-25 00:00:00+00',
     TIMESTAMPTZ '2026-12-25 00:00:00+00');

INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by) VALUES
    ((SELECT id FROM users WHERE email = 'video-sort-worker@example.test'),
     (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'video-sort-worker'), '*', '*',
     TIMESTAMPTZ '2026-12-25 00:00:00+00', 'liquibase:dev-seed');
--rollback DELETE FROM role_grant WHERE user_id = (SELECT id FROM users WHERE email = 'video-sort-worker@example.test') AND granted_by = 'liquibase:dev-seed';
--rollback DELETE FROM users WHERE email = 'video-sort-worker@example.test';
