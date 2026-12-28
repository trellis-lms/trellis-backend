--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-030-mistake-video-titles
--comment: A miss in an assigned lesson was named after that lesson, so misses on one video took the newest lesson's name. A video is named by its own title, or by nothing.
UPDATE mistake_event e
   SET context_title = s.title
  FROM video_source s
 WHERE e.context_type = 'VIDEO' AND s.youtube_video_id = e.context_id AND s.title IS NOT NULL;

-- Without a title of its own, neither a lesson's name nor the video id may stand in.
UPDATE mistake_event e
   SET context_title = NULL
 WHERE e.context_type = 'VIDEO'
   AND NOT EXISTS (SELECT 1 FROM video_source s
                    WHERE s.youtube_video_id = e.context_id AND s.title IS NOT NULL)
   AND (e.context_title = e.context_id
        OR EXISTS (SELECT 1 FROM video_practice_answer a
                    WHERE e.event_key = 'video:' || a.id AND a.context <> 'SELF_STUDY'));

UPDATE mistake_item i
   SET snapshot = jsonb_set(
       i.snapshot, '{sentence,videoTitle}',
       COALESCE((SELECT to_jsonb(s.title) FROM video_source s
                  WHERE s.youtube_video_id = i.snapshot -> 'sentence' ->> 'videoId'),
                'null'::jsonb))
 WHERE i.source = 'VIDEO'
   AND (EXISTS (SELECT 1 FROM video_source s
                 WHERE s.youtube_video_id = i.snapshot -> 'sentence' ->> 'videoId'
                   AND s.title IS NOT NULL)
        OR EXISTS (SELECT 1 FROM mistake_event e
                     JOIN video_practice_answer a ON e.event_key = 'video:' || a.id
                    WHERE e.item_id = i.id AND a.context <> 'SELF_STUDY'));
--rollback empty
