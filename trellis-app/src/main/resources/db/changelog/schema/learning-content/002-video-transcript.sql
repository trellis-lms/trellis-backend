--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-002-video-transcript
--comment: Shared transcript cache of the video feature (docs/tasks/TL-7), so a hundred learners pasting
--comment: the same link cost one upstream fetch and one translation. video_source is one row per YouTube
--comment: video; video_transcript one row per (video, language, translation target);
--comment: video_transcript_translation one row per (transcript, target language), made on a learner's
--comment: device or by the server - the first saved is kept; video_translation_request is the server-side
--comment: translation job, one per (transcript, target language) so concurrent asks become one job.
--comment: Every lookup arrives by those natural keys, so the unique constraints are the only indexes;
--comment: repositories name them in ON CONFLICT ON CONSTRAINT. version guards a worker's answer against
--comment: a retry. Foreign keys (ADR 0013): transcript to source, translation and request to transcript;
--comment: each key is the leading column of the unique constraint above it, so none needs an index.
--comment: contributed_by_learner_id references video_learner, which is created later, so that key is
--comment: added by learning-content/003 once the table exists.
CREATE SEQUENCE video_source_id_seq INCREMENT BY 1;
CREATE TABLE video_source (
    id               BIGINT       DEFAULT nextval('video_source_id_seq') PRIMARY KEY,
    youtube_video_id VARCHAR(11)  NOT NULL,
    title            VARCHAR(500),
    channel_name     VARCHAR(300),
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_video_source_youtube_video_id UNIQUE (youtube_video_id)
);
ALTER SEQUENCE video_source_id_seq OWNED BY video_source.id;

CREATE SEQUENCE video_transcript_id_seq INCREMENT BY 1;
CREATE TABLE video_transcript (
    id                 BIGINT      DEFAULT nextval('video_transcript_id_seq') PRIMARY KEY,
    video_source_id    BIGINT      NOT NULL,
    requested_language VARCHAR(35) NOT NULL,
    translate_to       VARCHAR(35),
    status             VARCHAR(16) NOT NULL,
    failure_code       VARCHAR(32),
    track_kind         VARCHAR(16),
    source_language    VARCHAR(35),
    segments           JSONB       NOT NULL DEFAULT '[]'::jsonb,
    translation        JSONB       NOT NULL DEFAULT '[]'::jsonb,
    requested_at       TIMESTAMPTZ NOT NULL,
    completed_at       TIMESTAMPTZ,
    version            BIGINT      NOT NULL,
    -- NULLS NOT DISTINCT: "no translation" is NULL, and two NULLs must still collide, otherwise
    -- concurrent first requests for the same video and language would each insert a row.
    CONSTRAINT fk_video_transcript_video_source_id
        FOREIGN KEY (video_source_id) REFERENCES video_source (id),
    CONSTRAINT uq_video_transcript_request
        UNIQUE NULLS NOT DISTINCT (video_source_id, requested_language, translate_to),
    CONSTRAINT ck_video_transcript_status CHECK (status IN ('PENDING', 'READY', 'FAILED')),
    CONSTRAINT ck_video_transcript_failure_code CHECK (
        (status = 'FAILED') = (failure_code IS NOT NULL)
        AND (failure_code IS NULL OR failure_code IN (
            'NO_CAPTIONS', 'VIDEO_UNAVAILABLE', 'LOGIN_REQUIRED',
            'LANGUAGE_UNAVAILABLE', 'UPSTREAM_BLOCKED', 'UPSTREAM_ERROR'))),
    CONSTRAINT ck_video_transcript_track_kind CHECK (
        track_kind IS NULL OR track_kind IN ('MANUAL', 'GENERATED')),
    CONSTRAINT ck_video_transcript_segments CHECK (
        jsonb_typeof(segments) = 'array' AND jsonb_typeof(translation) = 'array'),
    CONSTRAINT ck_video_transcript_completed CHECK ((status = 'PENDING') = (completed_at IS NULL)),
    CONSTRAINT ck_video_transcript_version CHECK (version >= 1)
);
ALTER SEQUENCE video_transcript_id_seq OWNED BY video_transcript.id;

CREATE SEQUENCE video_transcript_translation_id_seq INCREMENT BY 1;
CREATE TABLE video_transcript_translation (
    id                        BIGINT      DEFAULT nextval('video_transcript_translation_id_seq') PRIMARY KEY,
    transcript_id             BIGINT      NOT NULL,
    target_language           VARCHAR(35) NOT NULL,
    engine                    VARCHAR(32) NOT NULL,
    segments                  JSONB       NOT NULL,
    created_at                TIMESTAMPTZ NOT NULL,
    contributed_by_learner_id BIGINT,
    CONSTRAINT fk_video_transcript_translation_transcript_id
        FOREIGN KEY (transcript_id) REFERENCES video_transcript (id),
    CONSTRAINT uq_video_transcript_translation UNIQUE (transcript_id, target_language),
    CONSTRAINT ck_video_transcript_translation_engine CHECK (engine IN ('BROWSER_ON_DEVICE', 'SERVER_MACHINE')),
    CONSTRAINT ck_video_transcript_translation_segments CHECK (jsonb_typeof(segments) = 'array')
);
ALTER SEQUENCE video_transcript_translation_id_seq OWNED BY video_transcript_translation.id;

CREATE SEQUENCE video_translation_request_id_seq INCREMENT BY 1;
CREATE TABLE video_translation_request (
    id              BIGINT      DEFAULT nextval('video_translation_request_id_seq') PRIMARY KEY,
    transcript_id   BIGINT      NOT NULL,
    target_language VARCHAR(35) NOT NULL,
    status          VARCHAR(16) NOT NULL,
    failure_code    VARCHAR(32),
    requested_at    TIMESTAMPTZ NOT NULL,
    completed_at    TIMESTAMPTZ,
    version         BIGINT      NOT NULL,
    CONSTRAINT fk_video_translation_request_transcript_id
        FOREIGN KEY (transcript_id) REFERENCES video_transcript (id),
    CONSTRAINT uq_video_translation_request UNIQUE (transcript_id, target_language),
    CONSTRAINT ck_video_translation_request_status CHECK (status IN ('PENDING', 'READY', 'FAILED')),
    CONSTRAINT ck_video_translation_request_failure CHECK (
        (status = 'FAILED') = (failure_code IS NOT NULL)),
    CONSTRAINT ck_video_translation_request_failure_code CHECK (
        failure_code IS NULL OR failure_code IN ('NOT_CONFIGURED', 'OUTPUT_INVALID', 'UPSTREAM_ERROR'))
);
ALTER SEQUENCE video_translation_request_id_seq OWNED BY video_translation_request.id;
--rollback DROP TABLE video_translation_request;
--rollback DROP TABLE video_transcript_translation;
--rollback DROP TABLE video_transcript;
--rollback DROP TABLE video_source;
