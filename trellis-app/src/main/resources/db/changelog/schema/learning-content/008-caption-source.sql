--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-008-caption-source
--comment: Where the worker gets captions: one policy row guarding one setting per
--comment: source, so a whole save or none of it lands, and a change history the audit row has no room
--comment: for. The position constraint is deferred because a reorder passes through duplicates.
CREATE TABLE caption_source_policy (
    id         SMALLINT    PRIMARY KEY,
    version    BIGINT      NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    updated_by BIGINT,
    CONSTRAINT ck_caption_source_policy_singleton CHECK (id = 1)
);

CREATE SEQUENCE caption_source_setting_id_seq INCREMENT BY 1;
CREATE TABLE caption_source_setting (
    id                    BIGINT      DEFAULT nextval('caption_source_setting_id_seq') PRIMARY KEY,
    source                VARCHAR(16) NOT NULL,
    position              INTEGER     NOT NULL,
    enabled               BOOLEAN     NOT NULL,
    daily_cost_cap_micros BIGINT,
    daily_call_cap        INTEGER,
    resting_until         TIMESTAMPTZ,
    CONSTRAINT uq_caption_source_setting_source UNIQUE (source),
    CONSTRAINT uq_caption_source_setting_position UNIQUE (position) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT ck_caption_source_setting_caps CHECK (
        (daily_cost_cap_micros IS NULL OR daily_cost_cap_micros >= 0)
        AND (daily_call_cap IS NULL OR daily_call_cap >= 0))
);
ALTER SEQUENCE caption_source_setting_id_seq OWNED BY caption_source_setting.id;

CREATE SEQUENCE caption_source_change_id_seq INCREMENT BY 1;
CREATE SEQUENCE caption_source_change_set_id_seq INCREMENT BY 1;
CREATE TABLE caption_source_change (
    id            BIGINT      DEFAULT nextval('caption_source_change_id_seq') PRIMARY KEY,
    change_set_id BIGINT      NOT NULL,
    ordinal       INTEGER     NOT NULL,
    kind          VARCHAR(16) NOT NULL,
    source        VARCHAR(16),
    provider      VARCHAR(16),
    changed_by    BIGINT,
    changed_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_caption_source_change UNIQUE (change_set_id, ordinal),
    CONSTRAINT ck_caption_source_change_subject CHECK ((source IS NULL) <> (provider IS NULL))
);
ALTER SEQUENCE caption_source_change_id_seq OWNED BY caption_source_change.id;
ALTER SEQUENCE caption_source_change_set_id_seq OWNED BY caption_source_change.change_set_id;

CREATE SEQUENCE caption_provider_key_id_seq INCREMENT BY 1;
CREATE TABLE caption_provider_key (
    id          BIGINT      DEFAULT nextval('caption_provider_key_id_seq') PRIMARY KEY,
    provider    VARCHAR(16) NOT NULL,
    key_id      VARCHAR(40) NOT NULL,
    nonce       BYTEA       NOT NULL,
    ciphertext  BYTEA       NOT NULL,
    last_four   VARCHAR(4)  NOT NULL,
    rejected_at TIMESTAMPTZ,
    saved_by    BIGINT,
    saved_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_caption_provider_key_provider UNIQUE (provider)
);
ALTER SEQUENCE caption_provider_key_id_seq OWNED BY caption_provider_key.id;

CREATE SEQUENCE caption_source_usage_id_seq INCREMENT BY 1;
CREATE TABLE caption_source_usage (
    id          BIGINT      DEFAULT nextval('caption_source_usage_id_seq') PRIMARY KEY,
    source      VARCHAR(16) NOT NULL,
    usage_day   DATE        NOT NULL,
    calls       INTEGER     NOT NULL,
    successes   INTEGER     NOT NULL,
    cost_micros BIGINT      NOT NULL,
    CONSTRAINT uq_caption_source_usage UNIQUE (source, usage_day)
);
ALTER SEQUENCE caption_source_usage_id_seq OWNED BY caption_source_usage.id;

CREATE SEQUENCE caption_source_reservation_id_seq INCREMENT BY 1;
CREATE TABLE caption_source_reservation (
    id              BIGINT       DEFAULT nextval('caption_source_reservation_id_seq') PRIMARY KEY,
    reservation_key VARCHAR(128) NOT NULL,
    source          VARCHAR(16)  NOT NULL,
    usage_day       DATE         NOT NULL,
    state           VARCHAR(16)  NOT NULL,
    cost_micros     BIGINT       NOT NULL,
    outcome         VARCHAR(16),
    duration_ms     BIGINT,
    created_at      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_caption_source_reservation_key UNIQUE (reservation_key),
    CONSTRAINT ck_caption_source_reservation_state CHECK (state IN ('RESERVED', 'SETTLED'))
);
ALTER SEQUENCE caption_source_reservation_id_seq OWNED BY caption_source_reservation.id;
CREATE INDEX ix_caption_source_reservation_created ON caption_source_reservation (created_at);

INSERT INTO caption_source_policy (id, version, updated_at) VALUES (1, 1, TIMESTAMPTZ '2026-12-23 00:00:00+00');

-- YouTube first, then Dami, which costs nothing until a key is saved. Supadata's free plan allows 3
-- calls a day; the Apify sources are capped at $0.16 a day.
INSERT INTO caption_source_setting (source, position, enabled, daily_cost_cap_micros, daily_call_cap) VALUES
  ('YOUTUBE', 1, TRUE, NULL, NULL),
  ('DAMI', 2, TRUE, 160000, NULL),
  ('SUPADATA', 3, TRUE, NULL, 3),
  ('STREAMERS', 4, FALSE, 160000, NULL),
  ('DEAPI', 5, FALSE, 160000, NULL);
--rollback DROP TABLE caption_source_reservation;
--rollback DROP TABLE caption_source_usage;
--rollback DROP TABLE caption_provider_key;
--rollback DROP TABLE caption_source_change;
--rollback DROP TABLE caption_source_setting;
--rollback DROP TABLE caption_source_policy;
