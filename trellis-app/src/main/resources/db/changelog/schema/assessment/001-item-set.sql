--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-001-item-set
--comment: Item sets and their draft items (ADR 0015). owner_id is the id of the creator's users row (ADR 0013),
--comment: NOT NULL because a set nobody owns could never be read. version is the optimistic lock and the ETag;
--comment: every change to a set's items advances the set's version too, so two writers on one set take turns.
--comment: item_set_item.position only orders the items of a set (no unique constraint: a delete leaves gaps
--comment: and a reorder rewrites them all in one statement). content is what a learner sees of the item and
--comment: answer_key is the secret, in separate JSONB columns so a learner read can select the first without
--comment: the second. item_type decides the shape of both documents (domain SubmittedItemRules). The media anchor
--comment: columns are all null or all set. The owner list is keyset ordered by id DESC, hence the index.
--comment: No foreign keys between aggregates (ADR 0004); the application deletes the items of a deleted set.
--comment: Sequence increment stays 1 because native defaults and Hibernate share it.
CREATE SEQUENCE item_set_id_seq INCREMENT BY 1;
CREATE TABLE item_set (
    id          BIGINT       DEFAULT nextval('item_set_id_seq') PRIMARY KEY,
    owner_id    BIGINT       NOT NULL,
    title       VARCHAR(200) NOT NULL,
    description TEXT,
    tag         VARCHAR(64),
    version     BIGINT       NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_item_set_version CHECK (version >= 1)
);
ALTER SEQUENCE item_set_id_seq OWNED BY item_set.id;
CREATE INDEX ix_item_set_owner ON item_set (owner_id, id DESC);

CREATE SEQUENCE item_set_item_id_seq INCREMENT BY 1;
CREATE TABLE item_set_item (
    id             BIGINT      DEFAULT nextval('item_set_item_id_seq') PRIMARY KEY,
    item_set_id    BIGINT      NOT NULL,
    position       INTEGER     NOT NULL,
    item_type      VARCHAR(24) NOT NULL,
    prompt         TEXT        NOT NULL,
    content        JSONB       NOT NULL,
    answer_key     JSONB       NOT NULL,
    explanation    TEXT,
    media_anchor_video_id VARCHAR(11),
    media_anchor_start_ms BIGINT,
    media_anchor_end_ms   BIGINT,
    version        BIGINT      NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_item_set_item_type CHECK (item_type IN
        ('SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'TRUE_FALSE', 'SHORT_ANSWER', 'CLOZE', 'PAIR')),
    CONSTRAINT ck_item_set_item_media_anchor CHECK (
        (media_anchor_video_id IS NULL AND media_anchor_start_ms IS NULL AND media_anchor_end_ms IS NULL)
        OR (media_anchor_video_id IS NOT NULL AND media_anchor_start_ms >= 0 AND media_anchor_end_ms > media_anchor_start_ms)),
    CONSTRAINT ck_item_set_item_position CHECK (position >= 1),
    CONSTRAINT ck_item_set_item_version CHECK (version >= 1)
);
ALTER SEQUENCE item_set_item_id_seq OWNED BY item_set_item.id;
CREATE INDEX ix_item_set_item_position ON item_set_item (item_set_id, position, id);
--rollback DROP TABLE item_set_item;
--rollback DROP TABLE item_set;
