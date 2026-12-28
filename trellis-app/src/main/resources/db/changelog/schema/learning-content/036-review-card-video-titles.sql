--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-036-review-card-video-titles
--comment: A sentence card made in an assigned lesson was named after that lesson. A video is named by its own title, or by nothing.
UPDATE review_card c
   SET video_title = left(s.title, 300)
  FROM video_source s
 WHERE c.card_type = 'SENTENCE' AND s.youtube_video_id = c.youtube_video_id
   AND s.title IS NOT NULL;

-- Without a title of its own, neither a lesson's name nor the video id may stand in.
UPDATE review_card c
   SET video_title = ''
 WHERE c.card_type = 'SENTENCE'
   AND NOT EXISTS (SELECT 1 FROM video_source s
                    WHERE s.youtube_video_id = c.youtube_video_id AND s.title IS NOT NULL)
   AND (c.video_title = c.youtube_video_id
        OR EXISTS (SELECT 1 FROM video_practice_answer a
                    WHERE a.learner_id = c.learner_id AND a.youtube_video_id = c.youtube_video_id
                      AND a.sentence_key = c.card_key AND a.context <> 'SELF_STUDY'));
--rollback empty
