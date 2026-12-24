--liquibase formatted sql

--changeset tam.nguyenthanh:dev-005-people
--comment: LOCAL ONLY. Made-up students and a second teacher, so rosters, the admin user list and the
--comment: per-teacher ownership checks have something to show. Every password is bcrypt(cost 12) of
--comment: 'student-dev': weak and committed on purpose, like the rest of the local stack. Students need
--comment: no stored grant (learner is a default role at sign-in); the teacher gets instructor like
--comment: dev-003. An email that already has an account is left exactly as it is
--comment: and gets nothing. The password hash marks the accounts made here for the later dev changesets and
--comment: the rollback. One account is suspended (with its admin action) and one never verified its email.
WITH added AS (
INSERT INTO users (type, email, display_name, status, email_verified_at, created_at, updated_at)
SELECT 'USER', p.email, p.name, p.status,
       CASE WHEN p.status <> 'PENDING_VERIFICATION' THEN now() - make_interval(days => p.age) + INTERVAL '10 minutes' END,
       now() - make_interval(days => p.age),
       CASE WHEN p.status = 'DISABLED' THEN now() - INTERVAL '50 days'
            ELSE now() - make_interval(days => p.age) + INTERVAL '10 minutes' END
  FROM (VALUES
    ('teacher@example.test',    'Nguyễn Thị Hạnh',  'ACTIVE',               160),
    ('minhanh@example.test',    'Nguyễn Minh Anh',  'ACTIVE',               150),
    ('giabao@example.test',     'Trần Gia Bảo',     'ACTIVE',               148),
    ('khanhchi@example.test',   'Lê Khánh Chi',     'ACTIVE',               145),
    ('quocdung@example.test',   'Phạm Quốc Dũng',   'ACTIVE',               120),
    ('thuha@example.test',      'Hoàng Thu Hà',     'ACTIVE',                98),
    ('duchuy@example.test',     'Vũ Đức Huy',       'ACTIVE',                90),
    ('ngoclan@example.test',    'Đặng Ngọc Lan',    'ACTIVE',                75),
    ('tuankiet@example.test',   'Bùi Tuấn Kiệt',    'ACTIVE',                62),
    ('phuonglinh@example.test', 'Đỗ Phương Linh',   'ACTIVE',                40),
    ('baongoc@example.test',    'Ngô Bảo Ngọc',     'ACTIVE',                80),
    ('emma@example.test',       'Emma Wilson',      'ACTIVE',               140),
    ('kenji@example.test',      'Kenji Sato',       'ACTIVE',                21),
    ('lucas@example.test',      'Lucas Martin',     'ACTIVE',                16),
    ('vannam@example.test',     'Phan Văn Nam',     'DISABLED',             135),
    ('maiphuong@example.test',  'Trịnh Mai Phương', 'PENDING_VERIFICATION',   2)
  ) AS p(email, name, status, age)
ON CONFLICT (email) DO NOTHING
RETURNING id, email, created_at
), credentials AS (
INSERT INTO user_credential (user_id, password_hash, password_changed_at)
SELECT id, '$2y$12$IrjaW9SuAZ/RnPKTFLIqQODCEKslX2Uz0JzVRy/38VDQQtYmSVjie', created_at FROM added
), grants AS (
INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by)
SELECT u.id, r.id, '*', '*', u.created_at, 'liquibase:dev-005'
  FROM added u JOIN role r ON r.tenant_id IS NULL AND r.name = 'instructor'
 WHERE u.email = 'teacher@example.test'
)
INSERT INTO user_admin_action (user_id, action, reason, actor_type, actor_id, occurred_at)
SELECT u.id, 'SUSPENDED', 'Đã nghỉ học, phụ huynh đề nghị khoá tài khoản.', 'USER', a.id::text,
       now() - INTERVAL '50 days'
  FROM added u JOIN users a ON a.email = 'admin@example.test'
 WHERE u.email = 'vannam@example.test';
--rollback DELETE FROM user_admin_action WHERE reason = 'Đã nghỉ học, phụ huynh đề nghị khoá tài khoản.' AND user_id IN (SELECT cr.user_id FROM user_credential cr WHERE cr.password_hash = '$2y$12$IrjaW9SuAZ/RnPKTFLIqQODCEKslX2Uz0JzVRy/38VDQQtYmSVjie');
--rollback DELETE FROM role_grant WHERE granted_by = 'liquibase:dev-005';
--rollback WITH gone AS (DELETE FROM user_credential WHERE password_hash = '$2y$12$IrjaW9SuAZ/RnPKTFLIqQODCEKslX2Uz0JzVRy/38VDQQtYmSVjie' RETURNING user_id) DELETE FROM users WHERE id IN (SELECT user_id FROM gone);
