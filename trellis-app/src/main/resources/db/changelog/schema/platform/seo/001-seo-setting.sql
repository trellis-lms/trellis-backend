--liquibase formatted sql

--changeset tam.nguyenthanh:platform-seo-001-seo-setting
--comment: Site-wide SEO values an administrator edits instead of redeploying the web. A singleton row (id = 1);
--comment: version guards concurrent edits; updated_by is the users.id of the editor, NULL for the seed and system
--comment: actors (no foreign key, ADR 0004). Blank text means not set. The seed row is required data.
CREATE TABLE platform_seo (
    id                       SMALLINT     PRIMARY KEY,
    google_site_verification VARCHAR(200) NOT NULL,
    bing_site_verification   VARCHAR(200) NOT NULL,
    extra_meta_tags          JSONB        NOT NULL,
    indexing_allowed         BOOLEAN      NOT NULL,
    title_vi                 VARCHAR(70)  NOT NULL,
    description_vi           VARCHAR(170) NOT NULL,
    title_en                 VARCHAR(70)  NOT NULL,
    description_en           VARCHAR(170) NOT NULL,
    title_zh                 VARCHAR(70)  NOT NULL,
    description_zh           VARCHAR(170) NOT NULL,
    default_share_image_url  VARCHAR(500) NOT NULL,
    version                  BIGINT       NOT NULL,
    updated_at               TIMESTAMPTZ  NOT NULL,
    updated_by               BIGINT       NULL,
    CONSTRAINT ck_platform_seo_singleton CHECK (id = 1),
    CONSTRAINT ck_platform_seo_extra_meta_tags CHECK (jsonb_typeof(extra_meta_tags) = 'array')
);

INSERT INTO platform_seo (id, google_site_verification, bing_site_verification, extra_meta_tags,
    indexing_allowed, title_vi, description_vi, title_en, description_en, title_zh, description_zh,
    default_share_image_url, version, updated_at, updated_by)
VALUES (1, '', '', '[]'::jsonb, TRUE, '', '', '', '', '', '', '', 1, CURRENT_TIMESTAMP, NULL);
--rollback DROP TABLE platform_seo;
