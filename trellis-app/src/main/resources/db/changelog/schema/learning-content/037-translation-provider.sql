--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-037-translation-provider
--comment: The AI services that translate subtitles, set and keyed by an administrator: their order,
--comment: models and limits, who changed what, and what each UTC day used.
CREATE TABLE translation_provider_policy (
    id                      SMALLINT    PRIMARY KEY,
    version                 BIGINT      NOT NULL,
    updated_at              TIMESTAMPTZ NOT NULL,
    updated_by              BIGINT,
    daily_requests_per_user INTEGER     NOT NULL,
    daily_requests_total    INTEGER     NOT NULL,
    max_transcript_chars    INTEGER     NOT NULL,
    CONSTRAINT ck_translation_provider_policy_singleton CHECK (id = 1),
    CONSTRAINT ck_translation_provider_policy_limits CHECK (
        daily_requests_per_user >= 0 AND daily_requests_total >= 0 AND max_transcript_chars >= 0)
);
INSERT INTO translation_provider_policy (id, version, updated_at, daily_requests_per_user,
    daily_requests_total, max_transcript_chars)
VALUES (1, 0, TIMESTAMPTZ 'epoch', 10, 200, 60000);

CREATE SEQUENCE translation_provider_setting_id_seq INCREMENT BY 1;
CREATE TABLE translation_provider_setting (
    id            BIGINT      DEFAULT nextval('translation_provider_setting_id_seq') PRIMARY KEY,
    provider      VARCHAR(16) NOT NULL,
    position      INTEGER     NOT NULL,
    enabled       BOOLEAN     NOT NULL,
    model         VARCHAR(100) NOT NULL,
    CONSTRAINT uq_translation_provider_setting_provider UNIQUE (provider),
    CONSTRAINT uq_translation_provider_setting_position UNIQUE (position) DEFERRABLE INITIALLY DEFERRED
);
ALTER SEQUENCE translation_provider_setting_id_seq OWNED BY translation_provider_setting.id;
INSERT INTO translation_provider_setting (provider, position, enabled, model) VALUES
    ('GEMINI', 1, TRUE, 'gemini-3.5-flash-lite'),
    ('ANTHROPIC', 2, TRUE, 'claude-haiku-5-5'),
    ('OPENAI', 3, TRUE, 'gpt-6-luna');

CREATE SEQUENCE translation_provider_change_id_seq INCREMENT BY 1;
CREATE TABLE translation_provider_change (
    id            BIGINT      DEFAULT nextval('translation_provider_change_id_seq') PRIMARY KEY,
    change_set_id BIGINT      NOT NULL,
    ordinal       INTEGER     NOT NULL,
    kind          VARCHAR(16) NOT NULL,
    provider      VARCHAR(16),
    changed_by    BIGINT,
    changed_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_translation_provider_change UNIQUE (change_set_id, ordinal),
    CONSTRAINT ck_translation_provider_change_subject CHECK ((kind = 'LIMITS') = (provider IS NULL))
);
ALTER SEQUENCE translation_provider_change_id_seq OWNED BY translation_provider_change.id;
CREATE SEQUENCE translation_provider_change_set_id_seq INCREMENT BY 1;

CREATE SEQUENCE translation_provider_key_id_seq INCREMENT BY 1;
CREATE TABLE translation_provider_key (
    id            BIGINT      DEFAULT nextval('translation_provider_key_id_seq') PRIMARY KEY,
    provider      VARCHAR(16) NOT NULL,
    key_id        VARCHAR(40) NOT NULL,
    nonce         BYTEA       NOT NULL,
    ciphertext    BYTEA       NOT NULL,
    last_four     VARCHAR(4)  NOT NULL,
    rejected_at   TIMESTAMPTZ,
    saved_by      BIGINT,
    saved_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_translation_provider_key_provider UNIQUE (provider)
);
ALTER SEQUENCE translation_provider_key_id_seq OWNED BY translation_provider_key.id;

CREATE SEQUENCE translation_provider_token_usage_id_seq INCREMENT BY 1;
CREATE TABLE translation_provider_token_usage (
    id            BIGINT      DEFAULT nextval('translation_provider_token_usage_id_seq') PRIMARY KEY,
    provider      VARCHAR(16) NOT NULL,
    usage_day     DATE        NOT NULL,
    input_tokens  BIGINT      NOT NULL,
    output_tokens BIGINT      NOT NULL,
    CONSTRAINT uq_translation_provider_token_usage UNIQUE (provider, usage_day)
);
ALTER SEQUENCE translation_provider_token_usage_id_seq OWNED BY translation_provider_token_usage.id;

CREATE SEQUENCE video_translation_request_usage_id_seq INCREMENT BY 1;
CREATE TABLE video_translation_request_usage (
    id            BIGINT      DEFAULT nextval('video_translation_request_usage_id_seq') PRIMARY KEY,
    user_id       BIGINT      NOT NULL,
    usage_day     DATE        NOT NULL,
    requests      INTEGER     NOT NULL,
    CONSTRAINT uq_video_translation_request_usage UNIQUE (user_id, usage_day)
);
ALTER SEQUENCE video_translation_request_usage_id_seq OWNED BY video_translation_request_usage.id;

CREATE SEQUENCE video_translation_platform_usage_id_seq INCREMENT BY 1;
CREATE TABLE video_translation_platform_usage (
    id            BIGINT      DEFAULT nextval('video_translation_platform_usage_id_seq') PRIMARY KEY,
    usage_day     DATE        NOT NULL,
    requests      INTEGER     NOT NULL,
    CONSTRAINT uq_video_translation_platform_usage UNIQUE (usage_day)
);
ALTER SEQUENCE video_translation_platform_usage_id_seq OWNED BY video_translation_platform_usage.id;
--rollback DROP TABLE video_translation_platform_usage;
--rollback DROP TABLE video_translation_request_usage;
--rollback DROP TABLE translation_provider_token_usage;
--rollback DROP TABLE translation_provider_key;
--rollback DROP SEQUENCE translation_provider_change_set_id_seq;
--rollback DROP TABLE translation_provider_change;
--rollback DROP TABLE translation_provider_setting;
--rollback DROP TABLE translation_provider_policy;

--changeset tam.nguyenthanh:learning-content-037-translation-attempts
--comment: How many times a UTC day one translation was sent to a provider, which bounds what retrying
--comment: a failing one can cost.
ALTER TABLE video_translation_request ADD COLUMN attempts_day DATE;
UPDATE video_translation_request SET attempts_day = (requested_at AT TIME ZONE 'UTC')::date;
ALTER TABLE video_translation_request ALTER COLUMN attempts_day SET NOT NULL;
ALTER TABLE video_translation_request ADD COLUMN attempts INTEGER NOT NULL DEFAULT 1;
--rollback ALTER TABLE video_translation_request DROP COLUMN attempts;
--rollback ALTER TABLE video_translation_request DROP COLUMN attempts_day;

--changeset tam.nguyenthanh:learning-content-037-translation-permissions
--comment: The platform admin sets and keys the providers; only the transcript worker reads keys back.
INSERT INTO permission (code, module) VALUES
    ('translation-provider:manage', 'learning-content'),
    ('translation-provider-key:manage', 'learning-content'),
    ('translation-provider-key:read', 'learning-content')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM role r
  JOIN (VALUES ('platform-admin', 'translation-provider:manage'),
               ('platform-admin', 'translation-provider-key:manage'),
               ('transcript-worker', 'translation-provider-key:read')) AS seed(role_name, permission)
    ON r.name = seed.role_name AND r.tenant_id IS NULL
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'translation-provider%';
--rollback DELETE FROM permission WHERE code LIKE 'translation-provider%';
