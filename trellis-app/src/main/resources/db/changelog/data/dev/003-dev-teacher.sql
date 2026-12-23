--liquibase formatted sql

--changeset tam.nguyenthanh:dev-003-dev-teacher
--comment: LOCAL ONLY. Sign-up gives learner only now, so the sample teacher (admin@example.test, the
--comment: teacher of the web walkthroughs) holds instructor as a stored grant, like any real teacher.
INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by) VALUES
    ((SELECT id FROM users WHERE email = 'admin@example.test'), (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'instructor'), '*', '*',
     TIMESTAMPTZ '2026-12-23 00:00:00+00', 'liquibase:dev-seed')
ON CONFLICT (user_id, role_id, scope_type, scope_id) DO NOTHING;
--rollback DELETE FROM role_grant WHERE granted_by = 'liquibase:dev-seed' AND role_id = (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'instructor');
