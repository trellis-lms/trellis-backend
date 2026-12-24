--liquibase formatted sql

--changeset tam.nguyenthanh:dev-009-video-lessons
--comment: LOCAL ONLY. One video lesson of the sample teacher (admin@example.test) on the Sprite Fright
--comment: cues of dev-008 (CC BY 4.0, Blender Studio), given to their class of dev-006 three days ago and
--comment: due in four, with the work of four students, enough for a weak sentence list. Only adds rows:
--comment: nothing happens when the teacher already has a lesson of this title, or the class or the cues
--comment: are missing. No notice is queued.
WITH teacher AS (
  SELECT id FROM users WHERE email = 'admin@example.test'
), class AS (
  SELECT c.id FROM teaching_class c, teacher t
   WHERE c.owner_id = t.id AND c.archived_at IS NULL AND c.name = 'Tiếng Anh 9A — Ôn thi vào lớp 10'
   ORDER BY c.id LIMIT 1
), captions AS (
  SELECT vt.segments FROM video_transcript vt
    JOIN video_source s ON s.id = vt.video_source_id
   WHERE s.youtube_video_id = '_cMxraX_5RE' AND vt.requested_language = 'en' AND vt.status = 'READY'
   ORDER BY vt.id LIMIT 1
), lesson AS (
  INSERT INTO video_lesson
         (owner_id, youtube_video_id, title, channel_name, language, duration_seconds,
          key_sentence_count, word_count, latest_revision, search_text, version, created_at, updated_at)
  SELECT t.id, '_cMxraX_5RE', 'Sprite Fright: gọi tên muôn loài', 'Blender Studio', 'en', 630,
         4, 2, 1, 'sprite fright: goi ten muon loai blender studio', 2,
         now() - INTERVAL '5 days', now() - INTERVAL '5 days'
    FROM teacher t, class, captions
   WHERE NOT EXISTS (SELECT 1 FROM video_lesson l
                      WHERE l.owner_id = t.id AND l.title = 'Sprite Fright: gọi tên muôn loài')
  RETURNING id, owner_id, created_at
), revision AS (
  INSERT INTO video_lesson_revision
         (lesson_id, number, title, channel_name, language, duration_seconds, cues, key_cue_indexes,
          words, created_at)
  SELECT l.id, 1, 'Sprite Fright: gọi tên muôn loài', 'Blender Studio', 'en', 630, c.segments,
         '[0, 3, 4, 6]'::jsonb,
         '[{"id": "w1", "word": "nature", "meaning": "thiên nhiên", "cueIndex": 3},
           {"id": "w2", "word": "distress", "meaning": "cơn nguy khốn", "cueIndex": 6}]'::jsonb,
         l.created_at
    FROM lesson l, captions c
), assignment AS (
  INSERT INTO video_assignment
         (owner_id, lesson_id, lesson_revision, opens_at, due_at, step_watch, step_shadow,
          step_dictation, opened_at, created_at)
  SELECT l.owner_id, l.id, 1, now() - INTERVAL '3 days', now() + INTERVAL '4 days', TRUE, TRUE, TRUE,
         now() - INTERVAL '3 days', now() - INTERVAL '3 days'
    FROM lesson l
  RETURNING id
), given AS (
  INSERT INTO video_assignment_class (assignment_id, class_id)
  SELECT a.id, c.id FROM assignment a, class c
), work (email, cue, rating, best) AS (VALUES
  ('reader@example.test', 0, 'GOOD', 100), ('reader@example.test', 3, 'HARD', 45),
  ('reader@example.test', 4, 'OK', 85), ('reader@example.test', 6, 'GOOD', 92),
  ('minhanh@example.test', 0, 'GOOD', 100), ('minhanh@example.test', 3, 'HARD', 55),
  ('minhanh@example.test', 4, 'HARD', 70), ('minhanh@example.test', 6, 'OK', 88),
  ('giabao@example.test', 0, 'OK', 90), ('giabao@example.test', 3, 'OK', 40),
  ('giabao@example.test', 4, 'HARD', 50),
  ('khanhchi@example.test', 0, 'GOOD', 100), ('khanhchi@example.test', 3, 'GOOD', 95)
), done AS (
  INSERT INTO video_assignment_sentence
         (assignment_id, student_id, cue_index, watched_at, self_rating, shadow_tries,
          dictation_best, dictation_tries, updated_at)
  SELECT a.id, u.id, w.cue, now() - INTERVAL '1 day', w.rating, 1, w.best, 1, now() - INTERVAL '1 day'
    FROM assignment a, work w
    JOIN users u ON u.email = w.email
)
INSERT INTO video_assignment_progress (assignment_id, student_id, completed_at, created_at, updated_at)
SELECT a.id, u.id,
       CASE WHEN count(*) = 4 THEN now() - INTERVAL '1 day' END,
       now() - INTERVAL '2 days', now() - INTERVAL '1 day'
  FROM assignment a, work w
  JOIN users u ON u.email = w.email
 GROUP BY a.id, u.id;
--rollback empty
