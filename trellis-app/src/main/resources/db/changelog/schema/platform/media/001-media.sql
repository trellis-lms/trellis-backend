--liquibase formatted sql

--changeset tam.nguyenthanh:platform-media-001-media
--comment: Stored pictures (ADR 0021). A media row is created PENDING when an upload is requested and becomes READY once the server has read the stored bytes: content_type is then the type read from them, never the declared one. object_key is media/<owner_id>/<uuidv7>, never a file name. owner_id is the users.id of the uploader. media_ref records which field of which owner shows a picture (owner_module, owner_type and owner_id name the module's own row; field is PROMPT, CHOICE, EXPLANATION or ANSWER), so reads can depend on the field later. The clean-up removes PENDING rows after an hour and unreferenced READY rows after a day; ix_media_created serves it and ux_media_ref (leading media_id) its NOT EXISTS. No foreign keys (ADR 0004).
CREATE SEQUENCE media_id_seq INCREMENT BY 1;
CREATE TABLE media (
    id           BIGINT        DEFAULT nextval('media_id_seq') PRIMARY KEY,
    owner_id     BIGINT        NOT NULL,
    object_key   VARCHAR(200)  NOT NULL,
    status       VARCHAR(16)   NOT NULL,
    content_type VARCHAR(64)   NOT NULL,
    size_bytes   BIGINT        NOT NULL,
    width        INTEGER,
    height       INTEGER,
    created_at   TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_media_status CHECK (status IN ('PENDING', 'READY')),
    CONSTRAINT ck_media_size CHECK (size_bytes > 0),
    CONSTRAINT ck_media_dimensions CHECK ((width IS NULL OR width > 0) AND (height IS NULL OR height > 0))
);
ALTER SEQUENCE media_id_seq OWNED BY media.id;
CREATE UNIQUE INDEX ux_media_object_key ON media (object_key);
CREATE INDEX ix_media_created ON media (created_at, id);

CREATE SEQUENCE media_ref_id_seq INCREMENT BY 1;
CREATE TABLE media_ref (
    id           BIGINT       DEFAULT nextval('media_ref_id_seq') PRIMARY KEY,
    media_id     BIGINT       NOT NULL,
    owner_module VARCHAR(40)  NOT NULL,
    owner_type   VARCHAR(40)  NOT NULL,
    owner_id     BIGINT       NOT NULL,
    field        VARCHAR(16)  NOT NULL,
    CONSTRAINT ck_media_ref_field CHECK (field IN ('PROMPT', 'CHOICE', 'EXPLANATION', 'ANSWER'))
);
ALTER SEQUENCE media_ref_id_seq OWNED BY media_ref.id;
CREATE UNIQUE INDEX ux_media_ref ON media_ref (media_id, owner_module, owner_type, owner_id, field);
CREATE INDEX ix_media_ref_owner ON media_ref (owner_module, owner_type, owner_id);
--rollback DROP TABLE media_ref;
--rollback DROP TABLE media;
