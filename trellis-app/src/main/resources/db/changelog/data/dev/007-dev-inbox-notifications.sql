--liquibase formatted sql

--changeset tam.nguyenthanh:dev-007-inbox-and-notifications
--comment: LOCAL ONLY. Inbox items of every kind, read and unread, and notifications in every status.
--comment: STUDENT_JOINED rows are derived from the accepted invites exactly as the join use case writes
--comment: them. The other kinds have no producer yet, so their target ids point at nothing: their links
--comment: in the web open a "not found" page until rounds and attempts exist.
--comment: Rows that already exist are left as they are.
INSERT INTO inbox_item
       (recipient_id, kind, subject, context, target_type, target_id, dedupe_key, occurred_at, read_at, created_at)
SELECT c.owner_id, 'STUDENT_JOINED', s.display_name, c.name, 'CLASS', c.id, i.id::text, i.accepted_at,
       CASE WHEN i.accepted_at < now() - INTERVAL '7 days' THEN i.accepted_at + INTERVAL '3 hours' END,
       i.accepted_at
  FROM teaching_class_invite i
  JOIN teaching_class c ON c.id = i.class_id
  JOIN users s ON s.id = i.accepted_by
 WHERE i.code IN ('ENQ22R', 'ENQ23R', 'ENQ24R', 'ENQ25R', 'ENQ26R', 'ENQ27R', 'ENQ28R', 'ENQ29R', 'ENQ2AR', 'ENQ2BR', 'ENQ2CR', 'ENQ2DR', 'ENQ2ER', 'MTQ2FR', 'MTQ2GR', 'MTQ2HR', 'JEQ2JR', 'JEQ2KR', 'JEQ2MR', 'JEQ2NR', 'SPQ2PR', 'SPQ2QR', 'SPQ2RR', 'SPQ2SR', 'HK7M2Q', 'HK4TRX', 'HK9WZB', 'MT5PQ8', 'WB3NHC', 'WB8KJD', 'WB6VXE', 'WB2FGA') AND c.name IN ('Tiếng Anh 9A — Ôn thi vào lớp 10', 'Toán 11 — Nhóm bồi dưỡng', 'Lập trình Web cơ bản (khai giảng tháng 1)', 'IELTS Foundation 2025', 'English Speaking Club')
ON CONFLICT DO NOTHING;

INSERT INTO inbox_item
       (recipient_id, kind, subject, context, note, target_type, target_id, dedupe_key, occurred_at, read_at, created_at)
SELECT u.id, v.kind, v.subject, v.context, v.note, v.target_type, v.target_id, v.dedupe_key,
       now() - make_interval(hours => v.age),
       CASE WHEN v.is_read THEN now() - make_interval(hours => v.age) + INTERVAL '1 hour' END,
       now() - make_interval(hours => v.age)
  FROM (VALUES
    ('admin@example.test', 'HAND_IN', 'Nguyễn Minh Anh', 'Đề kiểm tra giữa kỳ Tiếng Anh 9', NULL, 'EXAM_ATTEMPT', 1, 'dev-seed:h1', 3, false),
    ('admin@example.test', 'HAND_IN', 'Trần Gia Bảo', 'Đề kiểm tra giữa kỳ Tiếng Anh 9', NULL, 'EXAM_ATTEMPT', 2, 'dev-seed:h2', 20, false),
    ('admin@example.test', 'HAND_IN', 'Lê Khánh Chi', 'Bài viết: Môi trường quanh em', NULL, 'EXAM_ATTEMPT', 3, 'dev-seed:h3', 50, false),
    ('admin@example.test', 'HAND_IN', 'Vũ Đức Huy', 'Bài viết: Môi trường quanh em', NULL, 'EXAM_ATTEMPT', 4, 'dev-seed:h4', 200, true),
    ('reader@example.test', 'ROUND_OPENED', 'Đề kiểm tra giữa kỳ Tiếng Anh 9', 'Tiếng Anh 9A — Ôn thi vào lớp 10', NULL, 'EXAM_ROUND', 1, 'dev-seed:o1', 5, false),
    ('reader@example.test', 'ROUND_OPENED', 'Nghe và chép chính tả: Sprite Fright', 'English Speaking Club', NULL, 'VIDEO_ASSIGNMENT', 1, 'dev-seed:o2', 30, false),
    ('reader@example.test', 'ROUND_OPENED', 'Ôn tập chương Đạo hàm', 'Toán 11 — Nhóm bồi dưỡng', NULL, 'EXAM_ROUND', 2, 'dev-seed:o3', 190, true),
    ('reader@example.test', 'REMINDER', 'Nghe và chép chính tả: Sprite Fright', 'English Speaking Club', 'Bạn còn phần nghe chép chưa làm. Nhớ hoàn thành trước hạn nhé.', 'VIDEO_ASSIGNMENT', 1, 'dev-seed:r1', 2, false),
    ('reader@example.test', 'REMINDER', 'Ôn tập chương Đạo hàm', 'Toán 11 — Nhóm bồi dưỡng', 'Cả nhóm nộp trước tối thứ Bảy để cô chữa bài nhé.', 'EXAM_ROUND', 2, 'dev-seed:r2', 170, true),
    ('reader@example.test', 'RESULT_RELEASED', 'Ôn tập chương Đạo hàm', 'Toán 11 — Nhóm bồi dưỡng', NULL, 'EXAM_ATTEMPT', 5, 'dev-seed:g1', 26, false),
    ('reader@example.test', 'RESULT_RELEASED', 'Đề ôn tổng hợp cuối kỳ Tiếng Anh', 'Tiếng Anh 9A — Ôn thi vào lớp 10', NULL, 'EXAM_ATTEMPT', 6, 'dev-seed:g2', 330, true)
  ) AS v(email, kind, subject, context, note, target_type, target_id, dedupe_key, age, is_read)
  JOIN users u ON u.email = v.email
ON CONFLICT DO NOTHING;

WITH new_note AS (
INSERT INTO notification
       (code, title, body, severity, audience, status, author_id, version, publish_count, created_at,
        updated_at, first_published_at, published_at, published_by, archived_at)
SELECT v.code, v.title, v.body, v.severity, v.audience, v.status, a.id,
       CASE v.status WHEN 'DRAFT' THEN 1 WHEN 'PUBLISHED' THEN 2 ELSE 3 END,
       CASE WHEN v.status = 'DRAFT' THEN 0 ELSE 1 END,
       now() - make_interval(days => v.age, hours => 2),
       CASE WHEN v.status = 'ARCHIVED' THEN now() - INTERVAL '30 days' ELSE now() - make_interval(days => v.age) END,
       CASE WHEN v.status <> 'DRAFT' THEN now() - make_interval(days => v.age) END,
       CASE WHEN v.status <> 'DRAFT' THEN now() - make_interval(days => v.age) END,
       CASE WHEN v.status <> 'DRAFT' THEN a.id END,
       CASE WHEN v.status = 'ARCHIVED' THEN now() - INTERVAL '30 days' END
  FROM (VALUES
    ('NT-DEV0-SEED-0001', 'Lịch nghỉ Tết Nguyên đán',
     'Trung tâm nghỉ từ ngày 26 tháng Chạp đến hết mùng 5. Các lớp học lại theo lịch cũ.', 'INFO', 'ALL', 'PUBLISHED', 2),
    ('NT-DEV0-SEED-0002', 'Bảo trì hệ thống tối Chủ nhật',
     'Hệ thống tạm ngừng từ 23:00 đến 23:30 để nâng cấp. Bài đang làm được lưu tự động.', 'WARNING', 'ALL', 'PUBLISHED', 8),
    ('NT-DEV0-SEED-0003', 'Nộp điểm học kỳ',
     'Giáo viên hoàn tất nhập điểm trước thứ Sáu tuần này.', 'CRITICAL', 'STAFF', 'PUBLISHED', 1),
    ('NT-DEV0-SEED-0004', 'Đăng ký câu lạc bộ nói tiếng Anh',
     'Bản nháp: chờ chốt phòng học rồi mới đăng.', 'INFO', 'ALL', 'DRAFT', 1),
    ('NT-DEV0-SEED-0005', 'Khai giảng khoá IELTS Foundation',
     'Khoá học đã khai giảng, lịch chi tiết gửi trong lớp.', 'INFO', 'ALL', 'ARCHIVED', 150)
  ) AS v(code, title, body, severity, audience, status, age)
  JOIN users a ON a.email = 'admin@example.test'
ON CONFLICT (code) DO NOTHING
RETURNING code, publish_count, first_published_at, published_at
)
INSERT INTO notification_stats (notification_code, publish_count, first_published_at, last_published_at, updated_at)
SELECT code, publish_count, first_published_at, published_at, published_at FROM new_note WHERE publish_count > 0
ON CONFLICT (notification_code) DO NOTHING;
--rollback DELETE FROM notification_stats WHERE notification_code IN (SELECT code FROM notification WHERE (code, title) IN (('NT-DEV0-SEED-0001', 'Lịch nghỉ Tết Nguyên đán'), ('NT-DEV0-SEED-0002', 'Bảo trì hệ thống tối Chủ nhật'), ('NT-DEV0-SEED-0003', 'Nộp điểm học kỳ'), ('NT-DEV0-SEED-0004', 'Đăng ký câu lạc bộ nói tiếng Anh'), ('NT-DEV0-SEED-0005', 'Khai giảng khoá IELTS Foundation')));
--rollback DELETE FROM notification WHERE (code, title) IN (('NT-DEV0-SEED-0001', 'Lịch nghỉ Tết Nguyên đán'), ('NT-DEV0-SEED-0002', 'Bảo trì hệ thống tối Chủ nhật'), ('NT-DEV0-SEED-0003', 'Nộp điểm học kỳ'), ('NT-DEV0-SEED-0004', 'Đăng ký câu lạc bộ nói tiếng Anh'), ('NT-DEV0-SEED-0005', 'Khai giảng khoá IELTS Foundation'));
--rollback DELETE FROM inbox_item WHERE dedupe_key LIKE 'dev-seed:%';
--rollback DELETE FROM inbox_item WHERE kind = 'STUDENT_JOINED' AND dedupe_key IN (SELECT id::text FROM teaching_class_invite WHERE code IN ('ENQ22R', 'ENQ23R', 'ENQ24R', 'ENQ25R', 'ENQ26R', 'ENQ27R', 'ENQ28R', 'ENQ29R', 'ENQ2AR', 'ENQ2BR', 'ENQ2CR', 'ENQ2DR', 'ENQ2ER', 'MTQ2FR', 'MTQ2GR', 'MTQ2HR', 'JEQ2JR', 'JEQ2KR', 'JEQ2MR', 'JEQ2NR', 'SPQ2PR', 'SPQ2QR', 'SPQ2RR', 'SPQ2SR', 'HK7M2Q', 'HK4TRX', 'HK9WZB', 'MT5PQ8', 'WB3NHC', 'WB8KJD', 'WB6VXE', 'WB2FGA'));
