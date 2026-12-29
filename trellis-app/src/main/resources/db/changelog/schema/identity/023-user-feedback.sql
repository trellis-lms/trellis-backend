--liquibase formatted sql

--changeset tam.nguyenthanh:identity-023-user-feedback
--comment: What signed-in people send from inside the app. page_path has no query or fragment and is shown
--comment: as text only. The list is a keyset page newest first, optionally narrowed by state.
CREATE SEQUENCE user_feedback_id_seq;
CREATE TABLE user_feedback (
    id          BIGINT        NOT NULL DEFAULT nextval('user_feedback_id_seq'),
    user_id     BIGINT        NOT NULL,
    kind        VARCHAR(16)   NOT NULL,
    message     VARCHAR(2000) NOT NULL,
    page_path   VARCHAR(500),
    ui_language VARCHAR(16)   NOT NULL,
    state       VARCHAR(8)    NOT NULL,
    version     BIGINT        NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL,
    updated_at  TIMESTAMPTZ   NOT NULL,
    CONSTRAINT pk_user_feedback PRIMARY KEY (id),
    CONSTRAINT ck_user_feedback_kind CHECK (kind IN ('PROBLEM', 'IDEA', 'OTHER')),
    CONSTRAINT ck_user_feedback_state CHECK (state IN ('NEW', 'SEEN', 'DONE')),
    CONSTRAINT ck_user_feedback_message CHECK (length(btrim(message)) > 0),
    CONSTRAINT ck_user_feedback_version CHECK (version >= 1)
);
ALTER SEQUENCE user_feedback_id_seq OWNED BY user_feedback.id;
CREATE INDEX ix_user_feedback_created ON user_feedback (created_at, id);
CREATE INDEX ix_user_feedback_state ON user_feedback (state, created_at, id);
CREATE INDEX ix_user_feedback_user ON user_feedback (user_id);
--rollback DROP TABLE user_feedback;
