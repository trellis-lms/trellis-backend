--liquibase formatted sql

--changeset tam.nguyenthanh:dev-001-dev-users
--comment: LOCAL ONLY (included from db.changelog-dev.yaml, never from the shared schema). Sign-in users
--comment: mirroring the Keycloak dev personas, so both providers offer the same three. Passwords are
--comment: bcrypt(cost 12) of 'reader-dev', 'staff-dev' and 'admin-dev': weak and committed on purpose,
--comment: like the rest of the local stack, which binds to 127.0.0.1 only. A native token carries only
--comment: trellis.identity.default-role, so everything else these users may do is a stored grant - the
--comment: worked example of the grant model; scope ('*', '*') means everywhere. Generated ids are
--comment: resolved by unique email and system roles by name.
INSERT INTO users (type, email, display_name, status, email_verified_at, created_at, updated_at) VALUES
    ('HUMAN', 'reader@example.test', 'Dev Reader', 'ACTIVE',
     TIMESTAMPTZ '2026-01-01 00:00:00+00', TIMESTAMPTZ '2026-01-01 00:00:00+00',
     TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ('HUMAN', 'staff@example.test', 'Dev Staff', 'ACTIVE',
     TIMESTAMPTZ '2026-01-01 00:00:00+00', TIMESTAMPTZ '2026-01-01 00:00:00+00',
     TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ('HUMAN', 'admin@example.test', 'Dev Admin', 'ACTIVE',
     TIMESTAMPTZ '2026-01-01 00:00:00+00', TIMESTAMPTZ '2026-01-01 00:00:00+00',
     TIMESTAMPTZ '2026-01-01 00:00:00+00');

INSERT INTO user_credential (user_id, password_hash, password_changed_at) VALUES
    ((SELECT id FROM users WHERE email = 'reader@example.test'),
     '$2y$12$dpob8j/abcmzK6Tfs/SpNO/NKcroSMKzXTCfNG3m7mpMW/Gdy90pK',
     TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ((SELECT id FROM users WHERE email = 'staff@example.test'),
     '$2y$12$zTA3hRUCUj3MAJsZVfE.J.QimeiTNEIMpxmm8LbXW4SjEaQe1HfXe',
     TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ((SELECT id FROM users WHERE email = 'admin@example.test'),
     '$2y$12$KPE1UiPj.KqqFlSRSTuhi.ZzZtL4C39KelLlyLIaxEOwfkeB15Z3y',
     TIMESTAMPTZ '2026-01-01 00:00:00+00');

INSERT INTO role_grant (subject_type, subject_id, role_id, scope_type, scope_id, granted_at, granted_by) VALUES
    ('USER', (SELECT id::text FROM users WHERE email = 'reader@example.test'), (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'notification-reader'), '*', '*',
     TIMESTAMPTZ '2026-01-01 00:00:00+00', 'liquibase:dev-seed'),
    ('USER', (SELECT id::text FROM users WHERE email = 'staff@example.test'), (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'staff'), '*', '*',
     TIMESTAMPTZ '2026-01-01 00:00:00+00', 'liquibase:dev-seed'),
    ('USER', (SELECT id::text FROM users WHERE email = 'admin@example.test'), (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'notification-admin'), '*', '*',
     TIMESTAMPTZ '2026-01-01 00:00:00+00', 'liquibase:dev-seed'),
    ('USER', (SELECT id::text FROM users WHERE email = 'admin@example.test'), (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'), '*', '*',
     TIMESTAMPTZ '2026-01-01 00:00:00+00', 'liquibase:dev-seed');
--rollback DELETE FROM role_grant WHERE granted_by = 'liquibase:dev-seed' AND subject_type = 'USER' AND subject_id IN (SELECT id::text FROM users WHERE email IN ('reader@example.test', 'staff@example.test', 'admin@example.test'));
--rollback DELETE FROM user_credential WHERE user_id IN (SELECT id FROM users WHERE email IN ('reader@example.test', 'staff@example.test', 'admin@example.test'));
--rollback DELETE FROM users WHERE email IN ('reader@example.test', 'staff@example.test', 'admin@example.test');
