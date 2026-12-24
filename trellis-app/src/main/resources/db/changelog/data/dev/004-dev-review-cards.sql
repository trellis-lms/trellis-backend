--liquibase formatted sql

--changeset tam.nguyenthanh:dev-004-dev-review-cards
--comment: LOCAL ONLY. Review cards of reader@example.test for the browser walkthroughs: words in every
--comment: state (new, learning, young, mature, relearning, suspended, buried), "passion" met in two
--comment: sentences, "harbor" saved but never answered, one sentence card of a video, and a few answers
--comment: today. Times follow the moment the stack starts, so some cards are always due.
INSERT INTO video_learner (user_id, time_zone, current_streak, longest_streak, created_at, updated_at, version)
SELECT u.id, 'Asia/Ho_Chi_Minh', 0, 0, now(), now(), 1 FROM users u WHERE u.email = 'reader@example.test'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO review_card
       (learner_id, card_type, language, card_key, surface, meaning, note, part_of_speech, search_text,
        topic, topic_choice, deck_kind, state, suspended_at, buried_until, due_at, stability,
        difficulty, reps, lapses, learning_step, scheduled_days, last_reviewed_at, created_at,
        updated_at, version)
SELECT l.id, 'WORD', 'en', w.card_key, w.surface, w.meaning, '', w.pos, w.card_key || ' ' || w.search,
       w.topic, w.topic_choice, 'OWN', w.state,
       CASE WHEN w.suspended THEN now() - INTERVAL '2 days' END,
       CASE WHEN w.buried THEN now() + INTERVAL '1 day' END,
       now() + w.due, w.stability, w.difficulty, w.reps, w.lapses, w.step, w.days,
       CASE WHEN w.reps > 0 THEN now() - w.age / 2 END, now() - w.age, now(), w.reps
  FROM video_learner l
  JOIN users u ON u.id = l.user_id AND u.email = 'reader@example.test'
 CROSS JOIN (VALUES
    ('harbor',   'harbor',   'bến cảng',      'NOUN', 'ben cang',       'TRAVEL',   'AUTOMATIC', 'NEW',        false, false, INTERVAL '0',         0.0,  0.0, 0, 0, 0, 0,  INTERVAL '1 day'),
    ('passion',  'passion',  'niềm đam mê',   'NOUN', 'niem dam me',    'FEELINGS', 'LEARNER',   'REVIEW',     false, false, INTERVAL '-2 hours',  8.2,  5.1, 4, 0, 0, 8,  INTERVAL '20 days'),
    ('journey',  'journey',  'chuyến đi',     'NOUN', 'chuyen di',      'TRAVEL',   'AUTOMATIC', 'REVIEW',     false, false, INTERVAL '-1 day',    3.1,  6.0, 3, 1, 0, 3,  INTERVAL '12 days'),
    ('grateful', 'grateful', 'biết ơn',       'ADJ',  'biet on',        'FEELINGS', 'AUTOMATIC', 'LEARNING',   false, false, INTERVAL '5 minutes', 2.3,  4.9, 1, 0, 1, 0,  INTERVAL '1 hour'),
    ('recipe',   'recipe',   'công thức nấu ăn','NOUN','cong thuc nau an','FOOD',   'AUTOMATIC', 'REVIEW',     false, false, INTERVAL '30 days',   65.0, 3.2, 8, 0, 0, 40, INTERVAL '90 days'),
    ('borrow',   'borrow',   'mượn',          'VERB', 'muon',           'MONEY',    'AUTOMATIC', 'RELEARNING', false, false, INTERVAL '-3 minutes',1.2,  7.4, 6, 3, 0, 0,  INTERVAL '45 days'),
    ('meadow',   'meadow',   'đồng cỏ',       'NOUN', 'dong co',        'NATURE',   'AUTOMATIC', 'REVIEW',     true,  false, INTERVAL '4 days',    12.0, 5.5, 5, 0, 0, 12, INTERVAL '30 days'),
    ('whisper',  'whisper',  'thì thầm',      'VERB', 'thi tham',       NULL,       'AUTOMATIC', 'REVIEW',     false, true,  INTERVAL '-1 hour',   6.0,  5.0, 3, 0, 0, 6,  INTERVAL '14 days'),
    ('curious',  'curious',  'tò mò',         'ADJ',  'to mo',          'CHARACTER','AUTOMATIC', 'NEW',        false, false, INTERVAL '0',         0.0,  0.0, 0, 0, 0, 0,  INTERVAL '2 days'),
    ('ladder',   'ladder',   'cái thang',     'NOUN', 'cai thang',      'HOME',     'AUTOMATIC', 'NEW',        false, false, INTERVAL '0',         0.0,  0.0, 0, 0, 0, 0,  INTERVAL '3 days'),
    ('shelter',  'shelter',  'nơi trú ẩn',    'NOUN', 'noi tru an',     NULL,       'LEARNER',   'REVIEW',     false, false, INTERVAL '2 days',    25.0, 4.0, 6, 1, 0, 22, INTERVAL '60 days')
 ) AS w(card_key, surface, meaning, pos, search, topic, topic_choice, state, suspended, buried, due,
        stability, difficulty, reps, lapses, step, days, age)
ON CONFLICT DO NOTHING;

INSERT INTO review_card
       (learner_id, card_type, language, card_key, surface, meaning, search_text, deck_kind,
        youtube_video_id, segment_start_ms, segment_end_ms, video_title, spoken_in_video, state,
        due_at, stability, difficulty, reps, lapses, learning_step, scheduled_days, created_at,
        updated_at, version)
SELECT l.id, 'SENTENCE', 'en', 'the harbor was quiet at dawn', 'The harbor was quiet at dawn.',
       'Bến cảng yên tĩnh lúc bình minh.', 'the harbor was quiet at dawn ben cang yen tinh luc binh minh',
       'VIDEO', 'M7lc1UVf-VE', 12000, 15500, 'A walk by the sea', true, 'NEW', now(), 0, 0, 0, 0, 0,
       0, now() - INTERVAL '1 hour', now(), 0
  FROM video_learner l
  JOIN users u ON u.id = l.user_id AND u.email = 'reader@example.test'
ON CONFLICT DO NOTHING;

INSERT INTO review_card_source
       (card_id, learner_id, sentence, youtube_video_id, segment_start_ms, segment_end_ms, created_at)
SELECT c.id, c.learner_id, s.sentence, 'M7lc1UVf-VE', s.start_ms, s.start_ms + 3000, c.created_at
  FROM review_card c
  JOIN video_learner l ON l.id = c.learner_id
  JOIN users u ON u.id = l.user_id AND u.email = 'reader@example.test'
  JOIN (VALUES
    ('harbor',   'The harbor was quiet at dawn.',            12000),
    ('passion',  'Music has always been her passion.',       24000),
    ('passion',  'They share a passion for old maps.',       48000),
    ('journey',  'The journey took us three days.',          31000),
    ('grateful', 'I am grateful for your help.',             40000),
    ('recipe',   'This recipe needs fresh basil.',           55000),
    ('borrow',   'Can I borrow your pen?',                   62000),
    ('meadow',   'Cows rested in the meadow.',               70000),
    ('whisper',  'She spoke in a whisper.',                  77000),
    ('curious',  'The cat was curious about the box.',       83000),
    ('ladder',   'He climbed the ladder slowly.',            90000),
    ('shelter',  'We found shelter from the rain.',          96000)
 ) AS s(card_key, sentence, start_ms) ON s.card_key = c.card_key AND c.card_type = 'WORD'
ON CONFLICT DO NOTHING;

INSERT INTO review_log
       (learner_id, card_id, client_review_id, card_type, word, rating, state_before, state_after,
        reviewed_at, study_date, elapsed_days, scheduled_days, due_after, duration_ms,
        algorithm_version, schedule_before, version_after)
SELECT c.learner_id, c.id, 'dev-seed-' || c.card_key, 'WORD', c.surface, a.rating, a.state_before,
       c.state, now() - INTERVAL '10 minutes',
       (((now() - INTERVAL '10 minutes') AT TIME ZONE 'Asia/Ho_Chi_Minh') - INTERVAL '4 hours')::date,
       a.elapsed, c.scheduled_days, c.due_at, 6000, 'fsrs-6/ts-fsrs-6.0.1',
       jsonb_build_object('state', a.state_before, 'dueAt', to_char((now() - INTERVAL '10 minutes') AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"'),
                          'stability', 0, 'difficulty', 0, 'reps', 0, 'lapses', 0, 'learningStep', 0,
                          'scheduledDays', 0, 'lastReviewedAt', NULL),
       c.version
  FROM review_card c
  JOIN video_learner l ON l.id = c.learner_id
  JOIN users u ON u.id = l.user_id AND u.email = 'reader@example.test'
  JOIN (VALUES
    ('grateful', 'GOOD',  'NEW',    0.00),
    ('borrow',   'AGAIN', 'REVIEW', 12.00)
 ) AS a(card_key, rating, state_before, elapsed) ON a.card_key = c.card_key
ON CONFLICT DO NOTHING;
--rollback DELETE FROM review_log WHERE client_review_id LIKE 'dev-seed-%';
--rollback DELETE FROM review_card_source WHERE learner_id = (SELECT l.id FROM video_learner l JOIN users u ON u.id = l.user_id WHERE u.email = 'reader@example.test');
--rollback DELETE FROM review_card WHERE learner_id = (SELECT l.id FROM video_learner l JOIN users u ON u.id = l.user_id WHERE u.email = 'reader@example.test');
