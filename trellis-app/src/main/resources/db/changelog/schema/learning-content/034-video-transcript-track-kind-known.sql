--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-034-video-transcript-track-kind-known
--comment: Some caption sources do not say whether a track was uploaded or made automatically. Its
--comment: track_kind stays MANUAL, so it is no evidence of the spoken language, and this column says
--comment: the kind is unknown so that teachers are still warned. Supadata is the one such source, and
--comment: the only MANUAL rows it wrote are those it could not tell.
ALTER TABLE video_transcript
    ADD COLUMN track_kind_known BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE video_transcript
   SET track_kind_known = FALSE
 WHERE track_kind = 'MANUAL' AND caption_source = 'SUPADATA';
--rollback ALTER TABLE video_transcript DROP COLUMN track_kind_known;
