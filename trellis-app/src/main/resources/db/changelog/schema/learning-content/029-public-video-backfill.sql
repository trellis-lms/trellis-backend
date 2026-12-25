--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-029-public-video-backfill
--comment: Counts the learners of videos already in libraries (a video can be there without a row in
--comment: video_source), and gives each video with a ready transcript the one the list opens: no
--comment: translation first, then manual captions. The sort requests are sent by the application's
--comment: job, which writes the outbox the normal way.
INSERT INTO video_source AS s (youtube_video_id, learner_count, created_at, updated_at)
SELECT e.youtube_video_id, COUNT(*), MIN(e.created_at), MIN(e.created_at)
  FROM video_library_entry e
 GROUP BY e.youtube_video_id
ON CONFLICT ON CONSTRAINT uq_video_source_youtube_video_id
DO UPDATE SET learner_count = EXCLUDED.learner_count;

UPDATE video_source s
   SET public_transcript_id = chosen.id,
       listed_at = chosen.completed_at,
       duration_seconds = (SELECT CAST(MAX(CAST(line ->> 'endMs' AS BIGINT)) / 1000 AS INTEGER)
                             FROM jsonb_array_elements(chosen.segments) line)
  FROM (SELECT DISTINCT ON (video_source_id) id, video_source_id, completed_at, segments
          FROM video_transcript
         WHERE status = 'READY'
         ORDER BY video_source_id, (translate_to IS NOT NULL),
                  (track_kind IS DISTINCT FROM 'MANUAL'), id) chosen
 WHERE s.id = chosen.video_source_id;
--rollback UPDATE video_source SET public_transcript_id = NULL, listed_at = NULL, duration_seconds = NULL, learner_count = 0;
