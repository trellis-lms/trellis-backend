--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-019-video-assignment
--comment: A saved video lesson given to classes, and whether each student finished it
--comment: (docs/tasks/TL-197). An assignment pins one revision. opened_at stays null until the
--comment: opening notice is queued. No column holds audio or a recording. No foreign keys (ADR 0004).
CREATE SEQUENCE video_assignment_id_seq INCREMENT BY 1;
CREATE TABLE video_assignment (
    id              BIGINT      DEFAULT nextval('video_assignment_id_seq') PRIMARY KEY,
    owner_id        BIGINT      NOT NULL,
    lesson_id       BIGINT      NOT NULL,
    lesson_revision INTEGER     NOT NULL,
    opens_at        TIMESTAMPTZ NOT NULL,
    due_at          TIMESTAMPTZ NOT NULL,
    step_watch      BOOLEAN     NOT NULL,
    step_shadow     BOOLEAN     NOT NULL,
    step_dictation  BOOLEAN     NOT NULL,
    opened_at       TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_video_assignment_window CHECK (due_at > opens_at),
    CONSTRAINT ck_video_assignment_steps CHECK (step_watch OR step_shadow OR step_dictation)
);
ALTER SEQUENCE video_assignment_id_seq OWNED BY video_assignment.id;
CREATE INDEX ix_video_assignment_owner ON video_assignment (owner_id, id DESC);
CREATE INDEX ix_video_assignment_lesson ON video_assignment (lesson_id, id DESC);
CREATE INDEX ix_video_assignment_unopened ON video_assignment (opens_at) WHERE opened_at IS NULL;

CREATE SEQUENCE video_assignment_class_id_seq INCREMENT BY 1;
CREATE TABLE video_assignment_class (
    id            BIGINT DEFAULT nextval('video_assignment_class_id_seq') PRIMARY KEY,
    assignment_id BIGINT NOT NULL,
    class_id      BIGINT NOT NULL
);
ALTER SEQUENCE video_assignment_class_id_seq OWNED BY video_assignment_class.id;
CREATE UNIQUE INDEX ux_video_assignment_class ON video_assignment_class (assignment_id, class_id);
CREATE INDEX ix_video_assignment_class_class ON video_assignment_class (class_id, assignment_id);

CREATE SEQUENCE video_assignment_progress_id_seq INCREMENT BY 1;
CREATE TABLE video_assignment_progress (
    id             BIGINT      DEFAULT nextval('video_assignment_progress_id_seq') PRIMARY KEY,
    assignment_id  BIGINT      NOT NULL,
    student_id     BIGINT      NOT NULL,
    saved_word_ids JSONB       NOT NULL DEFAULT '[]'::jsonb,
    completed_at   TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_video_assignment_progress_words CHECK (jsonb_typeof(saved_word_ids) = 'array')
);
ALTER SEQUENCE video_assignment_progress_id_seq OWNED BY video_assignment_progress.id;
CREATE UNIQUE INDEX ux_video_assignment_progress
    ON video_assignment_progress (assignment_id, student_id);
CREATE INDEX ix_video_assignment_progress_student
    ON video_assignment_progress (student_id, assignment_id);

--rollback DROP TABLE video_assignment_progress;
--rollback DROP TABLE video_assignment_class;
--rollback DROP TABLE video_assignment;
