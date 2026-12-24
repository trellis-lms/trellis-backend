--liquibase formatted sql

--changeset tam.nguyenthanh:dev-006-classes
--comment: LOCAL ONLY. Classes of the two sample teachers in every shape a screen shows: full, small, empty
--comment: and archived, with a removed member. Each member joined with an accepted single-use code, as in
--comment: the application, and there are pending, expired (pending past expires_at) and revoked codes. Codes
--comment: are stored as typed, without the dash. Times are relative to the first start.
--comment: Everything hangs on the classes this statement creates, so no existing class is touched; the only
--comment: accounts used are reader@, admin@ and the ones dev-005 made.
WITH seeded AS (
SELECT cr.user_id FROM user_credential cr WHERE cr.password_hash = '$2y$12$IrjaW9SuAZ/RnPKTFLIqQODCEKslX2Uz0JzVRy/38VDQQtYmSVjie'
), new_class AS (
INSERT INTO teaching_class (owner_id, name, description, archived_at, version, created_at, updated_at)
SELECT o.id, c.name, c.description,
       now() - make_interval(days => c.archived),
       CASE WHEN c.archived IS NULL THEN 1 ELSE 2 END,
       now() - make_interval(days => c.created),
       now() - make_interval(days => COALESCE(c.archived, c.created))
  FROM (VALUES
    ('a', 'admin@example.test', 'Tiếng Anh 9A — Ôn thi vào lớp 10',
     'Tối thứ Ba và thứ Năm. Mang theo sách bài tập và vở ghi từ vựng.', 70, NULL::int),
    ('t', 'admin@example.test', 'Toán 11 — Nhóm bồi dưỡng',
     'Nhóm nhỏ, học sáng Chủ nhật.', 45, NULL::int),
    ('w', 'admin@example.test', 'Lập trình Web cơ bản (khai giảng tháng 1)',
     'Lớp mới, đang nhận đăng ký.', 3, NULL::int),
    ('i', 'admin@example.test', 'IELTS Foundation 2025',
     'Khoá đã kết thúc.', 150, 30),
    ('s', 'teacher@example.test', 'English Speaking Club',
     'Practise speaking every Saturday.', 25, NULL::int)
  ) AS c(key, owner, name, description, created, archived)
  JOIN users o ON o.email = c.owner
 WHERE o.email = 'admin@example.test' OR o.id IN (SELECT user_id FROM seeded)
RETURNING id, name, owner_id
), member_data (class_name, email, joined, removed, code) AS (VALUES
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'reader@example.test', 65, NULL::int, 'ENQ22R'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'minhanh@example.test', 64, NULL::int, 'ENQ23R'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'giabao@example.test', 63, NULL::int, 'ENQ24R'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'khanhchi@example.test', 60, NULL::int, 'ENQ25R'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'quocdung@example.test', 55, NULL::int, 'ENQ26R'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'thuha@example.test', 50, NULL::int, 'ENQ27R'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'duchuy@example.test', 41, NULL::int, 'ENQ28R'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'ngoclan@example.test', 33, NULL::int, 'ENQ29R'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'tuankiet@example.test', 20, NULL::int, 'ENQ2AR'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'phuonglinh@example.test', 12, NULL::int, 'ENQ2BR'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'emma@example.test', 6, NULL::int, 'ENQ2CR'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'kenji@example.test', 2, NULL::int, 'ENQ2DR'),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'baongoc@example.test', 58, 15, 'ENQ2ER'),
    ('Toán 11 — Nhóm bồi dưỡng', 'reader@example.test', 44, NULL::int, 'MTQ2FR'),
    ('Toán 11 — Nhóm bồi dưỡng', 'minhanh@example.test', 30, NULL::int, 'MTQ2GR'),
    ('Toán 11 — Nhóm bồi dưỡng', 'lucas@example.test', 4, NULL::int, 'MTQ2HR'),
    ('IELTS Foundation 2025', 'reader@example.test', 140, NULL::int, 'JEQ2JR'),
    ('IELTS Foundation 2025', 'khanhchi@example.test', 139, NULL::int, 'JEQ2KR'),
    ('IELTS Foundation 2025', 'emma@example.test', 130, NULL::int, 'JEQ2MR'),
    ('IELTS Foundation 2025', 'vannam@example.test', 120, 60, 'JEQ2NR'),
    ('English Speaking Club', 'reader@example.test', 20, NULL::int, 'SPQ2PR'),
    ('English Speaking Club', 'ngoclan@example.test', 19, NULL::int, 'SPQ2QR'),
    ('English Speaking Club', 'lucas@example.test', 10, NULL::int, 'SPQ2RR'),
    ('English Speaking Club', 'thuha@example.test', 1, NULL::int, 'SPQ2SR')
), accepted AS (
INSERT INTO teaching_class_invite
       (class_id, code, state, expires_at, created_by, accepted_by, accepted_at, version, created_at)
SELECT c.id, m.code, 'ACCEPTED', now() - make_interval(days => m.joined + 1) + INTERVAL '7 days',
       c.owner_id, s.id, now() - make_interval(days => m.joined), 2,
       now() - make_interval(days => m.joined + 1)
  FROM member_data m
  JOIN new_class c ON c.name = m.class_name
  JOIN users s ON s.email = m.email
 WHERE s.email = 'reader@example.test' OR s.id IN (SELECT user_id FROM seeded)
ON CONFLICT (code) DO NOTHING
RETURNING id, class_id, code, accepted_by, accepted_at
), members AS (
INSERT INTO teaching_class_member (class_id, student_id, joined_at, removed_at, joined_by_invite_id)
SELECT i.class_id, i.accepted_by, i.accepted_at, now() - make_interval(days => m.removed), i.id
  FROM accepted i
  JOIN member_data m ON m.code = i.code
)
INSERT INTO teaching_class_invite
       (class_id, code, state, expires_at, created_by, revoked_at, version, created_at)
SELECT c.id, v.code, v.state, now() - make_interval(days => v.age) + INTERVAL '7 days', c.owner_id,
       CASE WHEN v.state = 'REVOKED' THEN now() - make_interval(days => v.age) + INTERVAL '1 hour' END,
       CASE WHEN v.state = 'REVOKED' THEN 2 ELSE 1 END,
       now() - make_interval(days => v.age)
  FROM (VALUES
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'HK7M2Q', 'PENDING', 1),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'HK4TRX', 'PENDING', 12),
    ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'HK9WZB', 'REVOKED', 5),
    ('Toán 11 — Nhóm bồi dưỡng', 'MT5PQ8', 'PENDING', 2),
    ('Lập trình Web cơ bản (khai giảng tháng 1)', 'WB3NHC', 'PENDING', 0),
    ('Lập trình Web cơ bản (khai giảng tháng 1)', 'WB8KJD', 'PENDING', 1),
    ('Lập trình Web cơ bản (khai giảng tháng 1)', 'WB6VXE', 'PENDING', 10),
    ('Lập trình Web cơ bản (khai giảng tháng 1)', 'WB2FGA', 'REVOKED', 2)
  ) AS v(class_name, code, state, age)
  JOIN new_class c ON c.name = v.class_name
ON CONFLICT (code) DO NOTHING;
--rollback WITH inv AS (DELETE FROM teaching_class_invite WHERE code IN ('ENQ22R', 'ENQ23R', 'ENQ24R', 'ENQ25R', 'ENQ26R', 'ENQ27R', 'ENQ28R', 'ENQ29R', 'ENQ2AR', 'ENQ2BR', 'ENQ2CR', 'ENQ2DR', 'ENQ2ER', 'MTQ2FR', 'MTQ2GR', 'MTQ2HR', 'JEQ2JR', 'JEQ2KR', 'JEQ2MR', 'JEQ2NR', 'SPQ2PR', 'SPQ2QR', 'SPQ2RR', 'SPQ2SR', 'HK7M2Q', 'HK4TRX', 'HK9WZB', 'MT5PQ8', 'WB3NHC', 'WB8KJD', 'WB6VXE', 'WB2FGA') AND class_id IN (SELECT i.class_id FROM teaching_class_invite i JOIN teaching_class c ON c.id = i.class_id WHERE i.code IN ('ENQ22R', 'ENQ23R', 'ENQ24R', 'ENQ25R', 'ENQ26R', 'ENQ27R', 'ENQ28R', 'ENQ29R', 'ENQ2AR', 'ENQ2BR', 'ENQ2CR', 'ENQ2DR', 'ENQ2ER', 'MTQ2FR', 'MTQ2GR', 'MTQ2HR', 'JEQ2JR', 'JEQ2KR', 'JEQ2MR', 'JEQ2NR', 'SPQ2PR', 'SPQ2QR', 'SPQ2RR', 'SPQ2SR', 'HK7M2Q', 'HK4TRX', 'HK9WZB', 'MT5PQ8', 'WB3NHC', 'WB8KJD', 'WB6VXE', 'WB2FGA') AND c.name IN ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'Toán 11 — Nhóm bồi dưỡng', 'Lập trình Web cơ bản (khai giảng tháng 1)', 'IELTS Foundation 2025', 'English Speaking Club')) RETURNING id, class_id), mem AS (DELETE FROM teaching_class_member WHERE joined_by_invite_id IN (SELECT id FROM inv)) DELETE FROM teaching_class c WHERE c.id IN (SELECT class_id FROM inv) AND NOT EXISTS (SELECT 1 FROM teaching_class_member m WHERE m.class_id = c.id AND (m.joined_by_invite_id IS NULL OR m.joined_by_invite_id NOT IN (SELECT id FROM inv))) AND NOT EXISTS (SELECT 1 FROM teaching_class_invite o WHERE o.class_id = c.id AND o.id NOT IN (SELECT id FROM inv));
