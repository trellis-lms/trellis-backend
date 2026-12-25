--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-018-video-lesson
--comment: Video lessons a teacher writes (docs/tasks/TL-197). The lesson row carries the unsaved
--comment: edits and the figures the list shows; saved content is appended to video_lesson_revision and
--comment: never changed. No column holds audio or a recording. No foreign keys (ADR 0004).
--comment: Teachers make lessons and, because a lesson starts from a transcript, use video study.
CREATE SEQUENCE video_lesson_id_seq INCREMENT BY 1;
CREATE TABLE video_lesson (
    id                 BIGINT        DEFAULT nextval('video_lesson_id_seq') PRIMARY KEY,
    owner_id           BIGINT        NOT NULL,
    youtube_video_id   VARCHAR(11)   NOT NULL,
    title              VARCHAR(500)  NOT NULL,
    channel_name       VARCHAR(300)  NOT NULL,
    language           VARCHAR(35)   NOT NULL,
    duration_seconds   INTEGER       NOT NULL,
    key_sentence_count INTEGER       NOT NULL,
    word_count         INTEGER       NOT NULL,
    latest_revision    INTEGER       NOT NULL DEFAULT 0,
    draft              JSONB,
    draft_saved_at     TIMESTAMPTZ,
    embed_refused      BOOLEAN       NOT NULL DEFAULT FALSE,
    search_text        VARCHAR(4000) NOT NULL,
    version            BIGINT        NOT NULL,
    created_at         TIMESTAMPTZ   NOT NULL,
    updated_at         TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_video_lesson_content CHECK (latest_revision > 0 OR draft IS NOT NULL),
    CONSTRAINT ck_video_lesson_draft CHECK ((draft IS NULL) = (draft_saved_at IS NULL))
);
ALTER SEQUENCE video_lesson_id_seq OWNED BY video_lesson.id;
CREATE INDEX ix_video_lesson_owner ON video_lesson (owner_id, updated_at DESC, id DESC);

CREATE SEQUENCE video_lesson_revision_id_seq INCREMENT BY 1;
CREATE TABLE video_lesson_revision (
    id               BIGINT       DEFAULT nextval('video_lesson_revision_id_seq') PRIMARY KEY,
    lesson_id        BIGINT       NOT NULL,
    number           INTEGER      NOT NULL,
    title            VARCHAR(160) NOT NULL,
    channel_name     VARCHAR(300) NOT NULL,
    language         VARCHAR(35)  NOT NULL,
    duration_seconds INTEGER      NOT NULL,
    transcript_id    BIGINT,
    cues             JSONB        NOT NULL,
    key_cue_indexes  JSONB        NOT NULL,
    words            JSONB        NOT NULL,
    converted_from   VARCHAR(35),
    reading_style    VARCHAR(16),
    created_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_video_lesson_revision_number CHECK (number > 0),
    CONSTRAINT ck_video_lesson_revision_documents CHECK (
        jsonb_typeof(cues) = 'array'
        AND jsonb_typeof(key_cue_indexes) = 'array'
        AND jsonb_typeof(words) = 'array')
);
ALTER SEQUENCE video_lesson_revision_id_seq OWNED BY video_lesson_revision.id;
CREATE UNIQUE INDEX ux_video_lesson_revision ON video_lesson_revision (lesson_id, number);

INSERT INTO permission (code, module) VALUES
  ('video-lesson:read', 'learning-content'),
  ('video-lesson:manage', 'learning-content');

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES ('instructor', 'video-lesson:read'),
               ('instructor', 'video-lesson:manage'),
               ('instructor', 'video-study:use')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission IN ('video-lesson:read', 'video-lesson:manage');
--rollback DELETE FROM role_permission WHERE permission = 'video-study:use' AND role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'instructor');
--rollback DELETE FROM permission WHERE code IN ('video-lesson:read', 'video-lesson:manage');
--rollback DROP TABLE video_lesson_revision;
--rollback DROP TABLE video_lesson;
