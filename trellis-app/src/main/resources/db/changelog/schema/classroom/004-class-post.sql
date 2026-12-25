--liquibase formatted sql

--changeset tam.nguyenthanh:classroom-004-class-post
--comment: Posts a teacher writes on one class (docs/tasks/TL-228). pin_order and listed_at are generated so that both lists (pinned first, then newest) are one keyset over one index; an unpinned row sits at the epoch, after every pinned one. Deleting removes the row. No foreign keys (ADR 0004).
CREATE SEQUENCE class_post_id_seq INCREMENT BY 1;
CREATE TABLE class_post (
    id           BIGINT       DEFAULT nextval('class_post_id_seq') PRIMARY KEY,
    class_id     BIGINT       NOT NULL,
    author_id    BIGINT       NOT NULL,
    title        VARCHAR(160) NOT NULL,
    body         TEXT         NOT NULL,
    state        VARCHAR(16)  NOT NULL,
    pinned_at    TIMESTAMPTZ,
    published_at TIMESTAMPTZ,
    edited_at    TIMESTAMPTZ,
    version      BIGINT       NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL,
    pin_order    TIMESTAMPTZ  NOT NULL
        GENERATED ALWAYS AS (COALESCE(pinned_at, TIMESTAMPTZ '1970-01-01 00:00:00+00')) STORED,
    listed_at    TIMESTAMPTZ  NOT NULL
        GENERATED ALWAYS AS (COALESCE(published_at, created_at)) STORED,
    CONSTRAINT ck_class_post_state CHECK (state IN ('DRAFT', 'PUBLISHED')),
    CONSTRAINT ck_class_post_published CHECK ((state = 'PUBLISHED') = (published_at IS NOT NULL)),
    CONSTRAINT ck_class_post_pin CHECK (pinned_at IS NULL OR state = 'PUBLISHED'),
    CONSTRAINT ck_class_post_title CHECK (length(title) BETWEEN 1 AND 160),
    CONSTRAINT ck_class_post_body CHECK (length(body) BETWEEN 1 AND 10000),
    CONSTRAINT ck_class_post_version CHECK (version >= 1)
);
ALTER SEQUENCE class_post_id_seq OWNED BY class_post.id;
CREATE INDEX ix_class_post_list ON class_post (class_id, pin_order DESC, listed_at DESC, id DESC);
--rollback DROP TABLE class_post;
