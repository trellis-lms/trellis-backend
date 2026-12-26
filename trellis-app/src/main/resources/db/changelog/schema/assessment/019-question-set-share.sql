--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-019-question-set-share
--comment: An exam shared read-only with one person. Revoking deletes the row; the audit log keeps the history. No foreign keys (ADR 0004).
CREATE SEQUENCE question_set_share_id_seq INCREMENT BY 1;
CREATE TABLE question_set_share (
    id              BIGINT      DEFAULT nextval('question_set_share_id_seq') PRIMARY KEY,
    question_set_id BIGINT      NOT NULL,
    user_id         BIGINT      NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL
);
ALTER SEQUENCE question_set_share_id_seq OWNED BY question_set_share.id;
CREATE UNIQUE INDEX ux_question_set_share_user ON question_set_share (question_set_id, user_id);
CREATE INDEX ix_question_set_share_shared_with ON question_set_share (user_id, id DESC);
--rollback DROP TABLE question_set_share;
