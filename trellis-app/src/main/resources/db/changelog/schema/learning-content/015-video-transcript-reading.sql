--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-015-video-transcript-reading
--comment: How each word of a Japanese or Simplified Chinese transcript is read (docs/tasks/TL-224). One
--comment: row per transcript, shared by every learner, so concurrent asks become one worker job; it
--comment: holds both the state of that job and the last good lines, which stay while a newer engine
--comment: version recomputes them. The unique key is the only lookup, and the repository names it in ON
--comment: CONFLICT ON CONSTRAINT. No foreign key (ADR 0004).
CREATE SEQUENCE video_transcript_reading_id_seq INCREMENT BY 1;
CREATE TABLE video_transcript_reading (
    id                       BIGINT      DEFAULT nextval('video_transcript_reading_id_seq') PRIMARY KEY,
    transcript_id            BIGINT      NOT NULL,
    status                   VARCHAR(16) NOT NULL,
    failure_code             VARCHAR(32),
    engine_version           INTEGER,
    requested_engine_version INTEGER     NOT NULL,
    lines                    JSONB       NOT NULL DEFAULT '[]'::jsonb,
    requested_at             TIMESTAMPTZ NOT NULL,
    completed_at             TIMESTAMPTZ,
    version                  BIGINT      NOT NULL,
    CONSTRAINT uq_video_transcript_reading UNIQUE (transcript_id),
    CONSTRAINT ck_video_transcript_reading_status CHECK (status IN ('PENDING', 'READY', 'FAILED')),
    CONSTRAINT ck_video_transcript_reading_failure CHECK (
        (status = 'FAILED') = (failure_code IS NOT NULL)),
    CONSTRAINT ck_video_transcript_reading_failure_code CHECK (
        failure_code IS NULL OR failure_code IN ('UNSUPPORTED_SCRIPT', 'OUTPUT_INVALID', 'ENGINE_ERROR')),
    CONSTRAINT ck_video_transcript_reading_lines CHECK (
        jsonb_typeof(lines) = 'array'
        AND (engine_version IS NULL) = (lines = '[]'::jsonb)
        AND (status <> 'READY' OR engine_version IS NOT NULL)),
    CONSTRAINT ck_video_transcript_reading_completed CHECK ((status = 'PENDING') = (completed_at IS NULL)),
    CONSTRAINT ck_video_transcript_reading_version CHECK (version >= 1)
);
ALTER SEQUENCE video_transcript_reading_id_seq OWNED BY video_transcript_reading.id;
--rollback DROP TABLE video_transcript_reading;
