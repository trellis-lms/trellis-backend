--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-023-video-translation-words
--comment: Words worth learning that the worker picks while it translates, with their meaning and the
--comment: segment they come from. They describe the segments of their own row, so a browser translation
--comment: holds an empty list. From here the server's translation replaces a browser's row, so "the first
--comment: saved is kept" holds for browser uploads only. Read and written only with their row, no index.
ALTER TABLE video_transcript_translation
    ADD COLUMN words JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD CONSTRAINT ck_video_transcript_translation_words CHECK (jsonb_typeof(words) = 'array');
--rollback ALTER TABLE video_transcript_translation DROP COLUMN words;
