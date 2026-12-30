--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-038-transcript-fallback
--comment: A request for a language the video has no captions in names the transcript of the captions
--comment: it does have (video_transcript.id; no foreign key, ADR 0004).
ALTER TABLE video_transcript ADD COLUMN fallback_transcript_id BIGINT;
ALTER TABLE video_transcript ADD CONSTRAINT ck_video_transcript_fallback CHECK (
    fallback_transcript_id IS NULL
    OR (failure_code IS NOT NULL AND failure_code = 'LANGUAGE_UNAVAILABLE'));
-- A missing language recorded before the video's own captions were kept is asked once more.
UPDATE video_transcript SET sources_changed_at = TIMESTAMPTZ 'epoch'
 WHERE failure_code = 'LANGUAGE_UNAVAILABLE';
--rollback ALTER TABLE video_transcript DROP COLUMN fallback_transcript_id;
