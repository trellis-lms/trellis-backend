--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-007-video-library
--comment: The learner's personal video library: one row per (learner, video) holding the metadata the
--comment: library shows and the resume position, plus time-anchored notes per video. learner_id is
--comment: video_learner.id; transcript_id is video_transcript.id (nullable, a hint for the study page).
--comment: No foreign keys (ADR 0004): the application validates every id.
--comment: Read paths: the recent list (learner, last_opened_at DESC, id DESC) as a keyset page, the entry by
--comment: (learner, video) through the unique constraint, and a video's notes in timeline order. The position
--comment: write is a plain UPDATE of one column pair, last write wins (no version predicate on purpose: it
--comment: carries a scalar and an older tab must not turn a save into a conflict). Notes are version-guarded.
--comment: Deleting a library entry keeps the notes of that video, so there is no cascade between the tables.
--comment: uq_video_note_import is what makes the browser-data import safe to repeat or race: the same video,
--comment: point and text cannot be stored twice for a learner (md5 keeps the index entry small for long bodies).
CREATE SEQUENCE video_library_entry_id_seq INCREMENT BY 1;
CREATE TABLE video_library_entry (
    id                 BIGINT        DEFAULT nextval('video_library_entry_id_seq') PRIMARY KEY,
    learner_id         BIGINT        NOT NULL,
    youtube_video_id   VARCHAR(11)   NOT NULL,
    title              VARCHAR(500)  NOT NULL,
    channel_name       VARCHAR(300),
    duration_seconds   INTEGER,
    language           VARCHAR(35),
    transcript_id      BIGINT,
    resume_position_ms BIGINT        NOT NULL DEFAULT 0,
    last_opened_at     TIMESTAMPTZ   NOT NULL,
    created_at         TIMESTAMPTZ   NOT NULL,
    updated_at         TIMESTAMPTZ   NOT NULL,
    version            BIGINT        NOT NULL DEFAULT 1,
    CONSTRAINT uq_video_library_entry_learner_video UNIQUE (learner_id, youtube_video_id),
    CONSTRAINT ck_video_library_entry_position CHECK (resume_position_ms >= 0),
    CONSTRAINT ck_video_library_entry_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0)
);
ALTER SEQUENCE video_library_entry_id_seq OWNED BY video_library_entry.id;
CREATE INDEX ix_video_library_entry_recent
    ON video_library_entry (learner_id, last_opened_at DESC, id DESC);

CREATE SEQUENCE video_note_id_seq INCREMENT BY 1;
CREATE TABLE video_note (
    id               BIGINT        DEFAULT nextval('video_note_id_seq') PRIMARY KEY,
    learner_id       BIGINT        NOT NULL,
    youtube_video_id VARCHAR(11)   NOT NULL,
    at_ms            BIGINT        NOT NULL,
    body             VARCHAR(2000) NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL,
    updated_at       TIMESTAMPTZ   NOT NULL,
    version          BIGINT        NOT NULL DEFAULT 1,
    CONSTRAINT ck_video_note_at CHECK (at_ms >= 0)
);
ALTER SEQUENCE video_note_id_seq OWNED BY video_note.id;
CREATE INDEX ix_video_note_learner_video
    ON video_note (learner_id, youtube_video_id, at_ms, id);
CREATE UNIQUE INDEX uq_video_note_import
    ON video_note (learner_id, youtube_video_id, at_ms, md5(body));
--rollback DROP TABLE video_note;
--rollback DROP TABLE video_library_entry;
