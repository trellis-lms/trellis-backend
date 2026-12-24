--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-008-exam-grade
--comment: Automatic scoring (docs/tasks/TL-30). A round says how a true/false group is marked and whether results open as a paper is handed in; existing practice rounds keep opening at once. Grades and releases are append-only, numbered per attempt, the highest number being the current one; a release pins the grade and copies the round's rules. points is null while a question waits for the teacher. No foreign keys (ADR 0004).
ALTER TABLE exam_round ADD COLUMN statement_scoring VARCHAR(16) NOT NULL DEFAULT 'ALL_OR_NOTHING';
ALTER TABLE exam_round ADD COLUMN release_at_hand_in BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE exam_round SET release_at_hand_in = TRUE WHERE mode = 'PRACTICE';
ALTER TABLE exam_round ALTER COLUMN statement_scoring DROP DEFAULT;
ALTER TABLE exam_round ALTER COLUMN release_at_hand_in DROP DEFAULT;

CREATE SEQUENCE exam_grade_id_seq INCREMENT BY 1;
CREATE TABLE exam_grade (
    id            BIGINT        DEFAULT nextval('exam_grade_id_seq') PRIMARY KEY,
    attempt_id    BIGINT        NOT NULL,
    number        INTEGER       NOT NULL,
    score         NUMERIC(8, 2) NOT NULL,
    max_score     NUMERIC(8, 2) NOT NULL,
    pending_count INTEGER       NOT NULL,
    graded_by     BIGINT,
    reason        VARCHAR(500),
    created_at    TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_exam_grade_number CHECK (number >= 1),
    CONSTRAINT ck_exam_grade_pending CHECK (pending_count >= 0)
);
ALTER SEQUENCE exam_grade_id_seq OWNED BY exam_grade.id;
CREATE UNIQUE INDEX ux_exam_grade_number ON exam_grade (attempt_id, number);

CREATE SEQUENCE exam_grade_item_id_seq INCREMENT BY 1;
CREATE TABLE exam_grade_item (
    id                   BIGINT        DEFAULT nextval('exam_grade_item_id_seq') PRIMARY KEY,
    grade_id             BIGINT        NOT NULL,
    question_revision_id BIGINT        NOT NULL,
    points               NUMERIC(6, 2),
    max_points           NUMERIC(6, 2) NOT NULL
);
ALTER SEQUENCE exam_grade_item_id_seq OWNED BY exam_grade_item.id;
CREATE UNIQUE INDEX ux_exam_grade_item ON exam_grade_item (grade_id, question_revision_id);

CREATE SEQUENCE exam_release_id_seq INCREMENT BY 1;
CREATE TABLE exam_release (
    id                     BIGINT        DEFAULT nextval('exam_release_id_seq') PRIMARY KEY,
    attempt_id             BIGINT        NOT NULL,
    number                 INTEGER       NOT NULL,
    grade_id               BIGINT        NOT NULL,
    score_release          VARCHAR(16)   NOT NULL,
    responses_release      VARCHAR(16)   NOT NULL,
    answers_release        VARCHAR(16)   NOT NULL,
    explanations_release   VARCHAR(16)   NOT NULL,
    threshold              NUMERIC(8, 2) NOT NULL,
    hide_incorrect_answers BOOLEAN       NOT NULL,
    released_by            BIGINT,
    created_at             TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_exam_release_number CHECK (number >= 1)
);
ALTER SEQUENCE exam_release_id_seq OWNED BY exam_release.id;
CREATE UNIQUE INDEX ux_exam_release_number ON exam_release (attempt_id, number);
--rollback DROP TABLE exam_release;
--rollback DROP TABLE exam_grade_item;
--rollback DROP TABLE exam_grade;
--rollback ALTER TABLE exam_round DROP COLUMN release_at_hand_in;
--rollback ALTER TABLE exam_round DROP COLUMN statement_scoring;
