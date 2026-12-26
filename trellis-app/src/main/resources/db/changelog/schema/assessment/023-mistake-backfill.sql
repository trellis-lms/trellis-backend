--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-023-mistake-backfill
--comment: Answers given before the notebook, from video practice and own sets. Released exam papers are added by the application, which alone may read an answer key.
INSERT INTO mistake_item (learner_id, source, item_key, kind, snapshot, search_text, created_at)
SELECT DISTINCT ON (l.user_id, a.youtube_video_id, md5(a.sentence_key))
       l.user_id, 'VIDEO', a.youtube_video_id || ':' || md5(a.sentence_key),
       CASE a.exercise_kind WHEN 'FILL_BLANK' THEN 'VIDEO_FILL_BLANK' ELSE a.exercise_kind END,
       jsonb_build_object('sentence', jsonb_build_object(
           'text', a.sentence, 'translation', NULL, 'videoId', a.youtube_video_id,
           'videoTitle', s.title, 'language', a.language, 'transcriptId', a.transcript_id::text,
           'startMs', a.segment_start_ms, 'endMs', a.segment_end_ms)),
       a.sentence, a.answered_at
  FROM video_practice_answer a
  JOIN video_learner l ON l.id = a.learner_id
  LEFT JOIN video_source s ON s.youtube_video_id = a.youtube_video_id
 WHERE a.sentence_key IS NOT NULL AND a.outcome <> 'SHAKY'
 ORDER BY l.user_id, a.youtube_video_id, md5(a.sentence_key), (a.outcome = 'MISSED') DESC,
          a.answered_at DESC, a.id DESC;

INSERT INTO mistake_event (item_id, learner_id, event_key, correct, answer, occurred_at,
                           context_type, context_id, context_title, key_may_show)
SELECT i.id, i.learner_id, 'video:' || a.id, a.outcome = 'FINE',
       CASE WHEN a.exercise_kind IN ('DICTATION', 'FILL_BLANK')
            THEN jsonb_build_object('text', (SELECT string_agg(t.value, ' ' ORDER BY t.ordinality)
                                               FROM jsonb_array_elements_text(a.answers) WITH ORDINALITY t))
       END,
       a.answered_at, 'VIDEO', a.youtube_video_id,
       COALESCE(s.title, a.youtube_video_id), TRUE
  FROM video_practice_answer a
  JOIN video_learner l ON l.id = a.learner_id
  JOIN mistake_item i ON i.learner_id = l.user_id AND i.source = 'VIDEO'
                     AND i.item_key = a.youtube_video_id || ':' || md5(a.sentence_key)
  LEFT JOIN video_source s ON s.youtube_video_id = a.youtube_video_id
 WHERE a.sentence_key IS NOT NULL AND a.outcome <> 'SHAKY';

-- A content is the browser's [prompt, [[option, correct]], answer]; anything else is left out.
CREATE TEMPORARY TABLE mistake_own_question ON COMMIT DROP AS
SELECT s.id AS set_id, s.learner_id, q ->> 'id' AS question_id, (q ->> 'content')::jsonb AS content
  FROM self_study_set s, jsonb_array_elements(s.questions) q
 WHERE pg_input_is_valid(q ->> 'content', 'jsonb');

DELETE FROM mistake_own_question
 WHERE CASE WHEN jsonb_typeof(content) <> 'array' THEN TRUE
            ELSE jsonb_typeof(content -> 1) IS DISTINCT FROM 'array' END;

INSERT INTO mistake_item (learner_id, source, item_key, kind, set_id, question_id, snapshot,
                          search_text, created_at)
SELECT o.learner_id, 'OWN_SET', o.set_id || ':' || o.question_id,
       CASE WHEN jsonb_array_length(o.content -> 1) = 0
            THEN CASE WHEN o.content ->> 2 IS NULL THEN 'ESSAY' ELSE 'FILL_BLANK' END
            WHEN (SELECT count(*) FROM jsonb_array_elements(o.content -> 1) c
                   WHERE (c ->> 1)::boolean) > 1 THEN 'MULTIPLE'
            ELSE 'SINGLE' END,
       o.set_id, o.question_id,
       jsonb_build_object('question', jsonb_build_object(
           'prompt', o.content ->> 0,
           'options', COALESCE((SELECT jsonb_agg(jsonb_build_object(
                                   'id', chr(64 + c.ordinality::int), 'text', c.value ->> 0,
                                   'correct', (c.value ->> 1)::boolean) ORDER BY c.ordinality)
                                  FROM jsonb_array_elements(o.content -> 1) WITH ORDINALITY c),
                               '[]'::jsonb),
           'accepted', CASE WHEN jsonb_array_length(o.content -> 1) = 0 AND o.content ->> 2 IS NOT NULL
                            THEN jsonb_build_array(o.content ->> 2) ELSE '[]'::jsonb END,
           'explanation', NULL)),
       o.content ->> 0, CURRENT_TIMESTAMP
  FROM mistake_own_question o;

INSERT INTO mistake_event (item_id, learner_id, event_key, correct, occurred_at, context_type,
                           context_id, key_may_show)
SELECT i.id, i.learner_id, 'run:' || r.id || ':' || (o.ordinality - 1),
       (o.value ->> 'known')::boolean, r.practised_at, 'OWN_SET', r.set_id::text, TRUE
  FROM self_study_run r
 CROSS JOIN LATERAL jsonb_array_elements(r.outcomes) WITH ORDINALITY o
  JOIN mistake_item i ON i.learner_id = r.learner_id AND i.source = 'OWN_SET'
                     AND i.item_key = r.set_id || ':' || (o.value ->> 'questionId');
--rollback DELETE FROM mistake_event WHERE context_type IN ('VIDEO', 'OWN_SET');
--rollback DELETE FROM mistake_item WHERE source IN ('VIDEO', 'OWN_SET');
