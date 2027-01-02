--liquibase formatted sql

--changeset tam.nguyenthanh:dev-008-video-study
--validCheckSum: ANY
--comment: LOCAL ONLY. Two weeks of video study for reader@example.test: a library with resume positions,
--comment: one shared transcript (the official English cues of Sprite Fright, CC BY 4.0, Blender Studio),
--comment: notes and practice answers on those cues. Practice is dated by the study day, which starts at
--comment: 04:00 in the learner's zone, and graded with the server's thresholds. Only adds rows: a learner,
--comment: video or library entry that already exists stays as it is, streak included. A learner made here
--comment: gets the streak its answers add up to (days 7 to 0 in a row, 13 to 10 before). Seeded rows carry
--comment: .000707 in their creation time, which is how the rollback tells them from the reader's own; the
--comment: learner row stays.
INSERT INTO video_learner
       (user_id, time_zone, current_streak, longest_streak, last_study_date, created_at, updated_at, version)
SELECT u.id, 'Asia/Ho_Chi_Minh', 8, 8,
       ((now() AT TIME ZONE 'Asia/Ho_Chi_Minh') - INTERVAL '4 hours')::date, now(), now(), 1
  FROM users u
 WHERE u.email = 'reader@example.test'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO video_source (youtube_video_id, title, channel_name, created_at, updated_at)
VALUES ('_cMxraX_5RE', 'Sprite Fright - Blender Open Movie', 'Blender Studio', date_trunc('second', now() - INTERVAL '14 days') + INTERVAL '707 microseconds', now() - INTERVAL '14 days')
ON CONFLICT (youtube_video_id) DO NOTHING;

INSERT INTO video_transcript
       (video_source_id, requested_language, status, track_kind, source_language, segments, requested_at,
        completed_at, version)
SELECT id, 'en', 'READY', 'MANUAL', 'en',
       '[{"startMs": 17375, "endMs": 19458, "text": "Hello, Mr. Snail!"}, {"startMs": 19458, "endMs": 22333, "text": "Aw, you cute little cornu aspersum."}, {"startMs": 22333, "endMs": 25125, "text": "Latin name bonus-points!"}, {"startMs": 44250, "endMs": 48625, "text": "C’mon, team! We mustn’t dilly-dally when there’s so much nature to see!"}, {"startMs": 48625, "endMs": 53667, "text": "I was thinking we should call our class project, “Fungis in a Forest!”"}, {"startMs": 53667, "endMs": 56167, "text": "Get it? Because we’re a group of fun guys."}, {"startMs": 57667, "endMs": 62458, "text": "Shush! That’s a yellow wagtail. And she’s in distress!"}, {"startMs": 62750, "endMs": 66333, "text": "There, there, my little motacilla flava."}, {"startMs": 67792, "endMs": 70042, "text": "Oh! Look at her go!"}, {"startMs": 177375, "endMs": 179583, "text": "They’re absolutely adorable."}, {"startMs": 182000, "endMs": 185625, "text": "And I bet we’ll make a fortune if we catch one of those things."}, {"startMs": 185625, "endMs": 186958, "text": "We''d be famous!"}, {"startMs": 186958, "endMs": 188292, "text": "Get on MTV."}, {"startMs": 188292, "endMs": 189875, "text": "I wonder what they taste like."}, {"startMs": 189875, "endMs": 192500, "text": "We really shouldn''t disrupt their habitat."}, {"startMs": 192500, "endMs": 195917, "text": "Right. Sure, sure."}, {"startMs": 195917, "endMs": 197500, "text": "Greetings."}, {"startMs": 197500, "endMs": 199000, "text": "Welcome, friends."}, {"startMs": 199000, "endMs": 201208, "text": "I''ll be right down."}, {"startMs": 206250, "endMs": 208750, "text": "Could I interest you in some peppermint tea?"}, {"startMs": 208750, "endMs": 210667, "text": "What are you guys?"}, {"startMs": 210667, "endMs": 214417, "text": "We are Sprites. We sprite balance to the forest."}, {"startMs": 214417, "endMs": 219667, "text": "We take care of the animals, plants, birds, moss..."}, {"startMs": 221000, "endMs": 223917, "text": "Guys? Guys, I..."}, {"startMs": 226583, "endMs": 231542, "text": "Hey, uh, little mushroom geezer, you cool with us camping here for the night?"}, {"startMs": 231542, "endMs": 236333, "text": "Absolutely. A friend of the forest is a friend of the sprites."}]'::jsonb,
       date_trunc('second', now() - INTERVAL '14 days') + INTERVAL '707 microseconds', now() - INTERVAL '14 days' + INTERVAL '8 seconds', 2
  FROM video_source
 WHERE youtube_video_id = '_cMxraX_5RE'
ON CONFLICT ON CONSTRAINT uq_video_transcript_request DO NOTHING;

INSERT INTO video_practice_answer
       (learner_id, youtube_video_id, transcript_id, language, exercise_kind, segment_start_ms,
        segment_end_ms, sentence, typed_text, correct_count, total_count, score, answered_at, study_date,
        self_rating, outcome)
SELECT me.id, '_cMxraX_5RE', t.id, 'en', v.kind, v.start_ms, v.end_ms, v.sentence,
       CASE WHEN v.kind = 'DICTATION' THEN v.answers::jsonb ->> 0 END,
       v.correct, v.total, v.score, x.answered_at,
       CAST((x.answered_at AT TIME ZONE me.zone) - INTERVAL '4 hours' AS date),
       CASE WHEN v.kind = 'SHADOWING' THEN upper(v.answers::jsonb ->> 0) END,
       CASE
         WHEN v.kind = 'SHADOWING' THEN
              CASE v.answers::jsonb ->> 0 WHEN 'good' THEN 'FINE' WHEN 'ok' THEN 'SHAKY' ELSE 'MISSED' END
         WHEN v.kind = 'DICTATION' THEN
              CASE WHEN v.score >= 90 THEN 'FINE' WHEN v.score >= 60 THEN 'SHAKY' ELSE 'MISSED' END
         ELSE CASE WHEN v.score >= 100 THEN 'FINE' WHEN v.score >= 1 THEN 'SHAKY' ELSE 'MISSED' END
       END
  FROM (VALUES
    (13, 0, 'FILL_BLANK', 17375, 19458, 'Hello, Mr. Snail!', '["Snail"]', 1, 1, 100),
    (12, 0, 'DICTATION', 19458, 22333, 'Aw, you cute little cornu aspersum.', '["aw you cute little cornu aspersum"]', 6, 6, 100),
    (11, 0, 'FILL_BLANK', 44250, 48625, 'C’mon, team! We mustn’t dilly-dally when there’s so much nature to see!', '["team", "nature"]', 2, 2, 100),
    (10, 0, 'DICTATION', 48625, 53667, 'I was thinking we should call our class project, “Fungis in a Forest!”', '["I was thinking we should call our class project fungus in a forest"]', 11, 13, 85),
    (7, 0, 'FILL_BLANK', 53667, 56167, 'Get it? Because we’re a group of fun guys.', '["group", "fun"]', 2, 2, 100),
    (7, 1, 'SHADOWING', 57667, 62458, 'Shush! That’s a yellow wagtail. And she’s in distress!', '["ok"]', 0, 0, 60),
    (6, 0, 'DICTATION', 62750, 66333, 'There, there, my little motacilla flava.', '["there there my little motacilla flava"]', 6, 6, 100),
    (5, 0, 'FILL_BLANK', 177375, 179583, 'They’re absolutely adorable.', '["adorable"]', 1, 1, 100),
    (4, 0, 'DICTATION', 182000, 185625, 'And I bet we’ll make a fortune if we catch one of those things.', '["and I bet will make a fortune if we catch one of those things"]', 13, 14, 93),
    (4, 1, 'FILL_BLANK', 189875, 192500, 'We really shouldn''t disrupt their habitat.', '["disturb", "habitat"]', 1, 2, 50),
    (3, 0, 'SHADOWING', 197500, 199000, 'Welcome, friends.', '["good"]', 0, 0, 100),
    (2, 0, 'FILL_BLANK', 206250, 208750, 'Could I interest you in some peppermint tea?', '["interest", "tea"]', 2, 2, 100),
    (1, 0, 'DICTATION', 210667, 214417, 'We are Sprites. We sprite balance to the forest.', '["we are sprites we sprite balance to the forest"]', 9, 9, 100),
    (0, 0, 'DICTATION', 214417, 219667, 'We take care of the animals, plants, birds, moss...', '["we take care of the animals plants birds and moss"]', 9, 9, 100),
    (0, 1, 'FILL_BLANK', 231542, 236333, 'Absolutely. A friend of the forest is a friend of the sprites.', '["friend", "spirits"]', 1, 2, 50)
  ) AS v(days_ago, seq, kind, start_ms, end_ms, sentence, answers, correct, total, score)
 CROSS JOIN (
       SELECT l.id, COALESCE(r.name, 'UTC') AS zone
         FROM video_learner l
         JOIN users u ON u.id = l.user_id AND u.email = 'reader@example.test'
         LEFT JOIN pg_timezone_names r ON r.name = l.time_zone AND r.name LIKE '%/%') AS me
 CROSS JOIN LATERAL (
       SELECT CAST((now() AT TIME ZONE me.zone) - INTERVAL '4 hours' AS date) AS today) d
 CROSS JOIN LATERAL (
       SELECT CASE WHEN v.days_ago = 0
                   THEN GREATEST(now() - make_interval(mins => 20 - v.seq * 4),
                                 (d.today + TIME '04:00') AT TIME ZONE me.zone)
                   ELSE (d.today - v.days_ago + TIME '20:00' + make_interval(mins => v.seq * 4))
                        AT TIME ZONE me.zone
              END AS at_time) y
 CROSS JOIN LATERAL (SELECT date_trunc('second', y.at_time) + INTERVAL '707 microseconds' AS answered_at) x
  JOIN video_source s ON s.youtube_video_id = '_cMxraX_5RE'
  JOIN video_transcript t ON t.video_source_id = s.id AND t.requested_language = 'en' AND t.translate_to IS NULL;

INSERT INTO video_practice_blank
       (answer_id, position, start_offset, end_offset, expected, typed, is_correct)
SELECT a.id, v.position, strpos(a.sentence, v.expected) - 1,
       strpos(a.sentence, v.expected) - 1 + length(v.expected), v.expected, v.typed,
       v.expected = v.typed
  FROM (VALUES
    (17375, 0, 'Snail', 'Snail'),
    (44250, 0, 'team', 'team'), (44250, 1, 'nature', 'nature'),
    (53667, 0, 'group', 'group'), (53667, 1, 'fun', 'fun'),
    (177375, 0, 'adorable', 'adorable'),
    (189875, 0, 'disrupt', 'disturb'), (189875, 1, 'habitat', 'habitat'),
    (206250, 0, 'interest', 'interest'), (206250, 1, 'tea', 'tea'),
    (231542, 0, 'friend', 'friend'), (231542, 1, 'sprites', 'spirits')
  ) AS v(start_ms, position, expected, typed)
  JOIN video_practice_answer a
    ON a.youtube_video_id = '_cMxraX_5RE' AND a.exercise_kind = 'FILL_BLANK'
   AND a.segment_start_ms = v.start_ms
   AND (extract(microseconds FROM a.answered_at)::bigint % 1000000) = 707
  JOIN video_learner l ON l.id = a.learner_id
  JOIN users u ON u.id = l.user_id AND u.email = 'reader@example.test';

INSERT INTO video_library_entry
       (learner_id, youtube_video_id, title, channel_name, duration_seconds, language, transcript_id,
        resume_position_ms, last_opened_at, created_at, updated_at)
SELECT (SELECT l.id FROM video_learner l JOIN users u ON u.id = l.user_id WHERE u.email = 'reader@example.test'), v.video, v.title, v.channel, v.duration, 'en', t.id, v.position, v.opened,
       date_trunc('second', now() - make_interval(days => v.added)) + INTERVAL '707 microseconds', v.opened
  FROM (VALUES
    ('_cMxraX_5RE', 'Sprite Fright - Blender Open Movie', 'Blender Studio', 630, 231542::bigint, now() - INTERVAL '5 minutes', 13),
    ('eRsGyueVLvQ', 'Sintel - Open Movie by Blender Foundation', 'Blender', 888, 207250::bigint, now() - INTERVAL '2 days', 9),
    ('M7lc1UVf-VE', 'YouTube Developers Live: Embedded Web Player Customization', 'Google for Developers', 1344, 74000::bigint, now() - INTERVAL '5 days', 5)
  ) AS v(video, title, channel, duration, position, opened, added)
  LEFT JOIN video_source s ON s.youtube_video_id = v.video
  LEFT JOIN video_transcript t ON t.video_source_id = s.id AND t.requested_language = 'en' AND t.translate_to IS NULL
ON CONFLICT (learner_id, youtube_video_id) DO NOTHING;

INSERT INTO video_note (learner_id, youtube_video_id, at_ms, body, created_at, updated_at)
SELECT (SELECT l.id FROM video_learner l JOIN users u ON u.id = l.user_id WHERE u.email = 'reader@example.test'), v.video, v.at_ms, v.body,
       date_trunc('second', now() - make_interval(days => v.days_ago, mins => 2)) + INTERVAL '707 microseconds', now() - make_interval(days => v.days_ago, mins => 2)
  FROM (VALUES
    ('_cMxraX_5RE', 19458, 'cornu aspersum: tên Latin của loài ốc sên vườn.', 11),
    ('_cMxraX_5RE', 48625, '"I was thinking we should..." — cách gợi ý lịch sự, dùng được khi làm việc nhóm.', 10),
    ('_cMxraX_5RE', 189875, 'disrupt their habitat = làm xáo trộn nơi sống của chúng.', 4),
    ('_cMxraX_5RE', 214417, 'take care of = chăm sóc. Đồng nghĩa: look after.', 0),
    ('M7lc1UVf-VE', 12000, 'Nghe lại đoạn mở đầu, chú ý cách nối âm.', 5)
  ) AS v(video, at_ms, body, days_ago)
ON CONFLICT DO NOTHING;
--rollback DELETE FROM video_note WHERE learner_id = (SELECT l.id FROM video_learner l JOIN users u ON u.id = l.user_id WHERE u.email = 'reader@example.test') AND (extract(microseconds FROM created_at)::bigint % 1000000) = 707;
--rollback DELETE FROM video_library_entry WHERE learner_id = (SELECT l.id FROM video_learner l JOIN users u ON u.id = l.user_id WHERE u.email = 'reader@example.test') AND (extract(microseconds FROM created_at)::bigint % 1000000) = 707;
--rollback DELETE FROM video_practice_blank WHERE answer_id IN (SELECT a.id FROM video_practice_answer a JOIN video_learner l ON l.id = a.learner_id JOIN users u ON u.id = l.user_id WHERE u.email = 'reader@example.test' AND (extract(microseconds FROM a.answered_at)::bigint % 1000000) = 707);
--rollback DELETE FROM video_practice_answer WHERE learner_id = (SELECT l.id FROM video_learner l JOIN users u ON u.id = l.user_id WHERE u.email = 'reader@example.test') AND (extract(microseconds FROM answered_at)::bigint % 1000000) = 707;
--rollback DELETE FROM video_transcript t WHERE (extract(microseconds FROM t.requested_at)::bigint % 1000000) = 707 AND t.video_source_id IN (SELECT id FROM video_source WHERE youtube_video_id = '_cMxraX_5RE') AND NOT EXISTS (SELECT 1 FROM video_practice_answer a WHERE a.transcript_id = t.id) AND NOT EXISTS (SELECT 1 FROM video_library_entry e WHERE e.transcript_id = t.id);
--rollback DELETE FROM video_source s WHERE s.youtube_video_id = '_cMxraX_5RE' AND (extract(microseconds FROM s.created_at)::bigint % 1000000) = 707 AND NOT EXISTS (SELECT 1 FROM video_transcript t WHERE t.video_source_id = s.id);
