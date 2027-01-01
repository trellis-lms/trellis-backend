--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-040-translation-google
--comment: Google Cloud Translation as a provider, the monthly character limit kept on it, and where
--comment: an administrator lets machine translations be made.
ALTER TABLE translation_provider_setting ADD COLUMN monthly_char_limit BIGINT;
ALTER TABLE translation_provider_setting ADD CONSTRAINT ck_translation_provider_setting_char_limit
    CHECK (monthly_char_limit >= 0);
INSERT INTO translation_provider_setting (provider, position, enabled, model, monthly_char_limit)
VALUES ('GOOGLE_TRANSLATE', 4, TRUE, 'nmt', 490000);

-- The monthly character limit, which keeps a provider billed by the character from costing money.
-- One limit per provider (its billing account), not per key. A month is Google's billing month, the
-- calendar month in America/Los_Angeles, named by its first day. Characters are counted in UTF-16
-- code units and booked before a request is sent: reserved while its fate is unknown, used once it
-- was sent or may have been. Only a request that never left is released, and a booking nobody closes
-- stays counted. A booking is one row per idempotency key and leaves RESERVED once.
CREATE SEQUENCE translation_provider_character_usage_id_seq INCREMENT BY 1;
CREATE TABLE translation_provider_character_usage (
    id            BIGINT      DEFAULT nextval('translation_provider_character_usage_id_seq') PRIMARY KEY,
    provider      VARCHAR(16) NOT NULL,
    usage_month   DATE        NOT NULL,
    used          BIGINT      NOT NULL,
    reserved      BIGINT      NOT NULL,
    refused_limit BIGINT,
    CONSTRAINT uq_translation_provider_character_usage UNIQUE (provider, usage_month),
    CONSTRAINT ck_translation_provider_character_usage CHECK (used >= 0 AND reserved >= 0)
);
ALTER SEQUENCE translation_provider_character_usage_id_seq
    OWNED BY translation_provider_character_usage.id;

CREATE SEQUENCE translation_provider_character_reservation_id_seq INCREMENT BY 1;
CREATE TABLE translation_provider_character_reservation (
    id              BIGINT      DEFAULT nextval('translation_provider_character_reservation_id_seq') PRIMARY KEY,
    idempotency_key VARCHAR(64) NOT NULL,
    provider        VARCHAR(16) NOT NULL,
    usage_month     DATE        NOT NULL,
    characters      BIGINT      NOT NULL,
    state           VARCHAR(8)  NOT NULL,
    reserved_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_translation_provider_character_reservation UNIQUE (idempotency_key),
    CONSTRAINT ck_translation_provider_character_reservation CHECK (
        characters > 0 AND state IN ('RESERVED', 'SETTLED', 'RELEASED'))
);
ALTER SEQUENCE translation_provider_character_reservation_id_seq
    OWNED BY translation_provider_character_reservation.id;

ALTER TABLE translation_provider_policy
    ADD COLUMN on_device_route VARCHAR(24) NOT NULL DEFAULT 'ON_DEVICE_THEN_SERVER';
ALTER TABLE translation_provider_policy
    ADD COLUMN other_browser_route VARCHAR(8) NOT NULL DEFAULT 'SERVER';
ALTER TABLE translation_provider_policy
    ADD COLUMN share_browser_translations BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE translation_provider_policy ADD CONSTRAINT ck_translation_provider_policy_routes CHECK (
    on_device_route IN ('ON_DEVICE_THEN_SERVER', 'ON_DEVICE_ONLY', 'SERVER_ONLY')
    AND other_browser_route IN ('SERVER', 'OFF'));

ALTER TABLE translation_provider_change DROP CONSTRAINT ck_translation_provider_change_subject;
ALTER TABLE translation_provider_change ADD CONSTRAINT ck_translation_provider_change_subject
    CHECK ((kind IN ('LIMITS', 'ROUTING')) = (provider IS NULL));
--rollback DELETE FROM translation_provider_change WHERE kind IN ('ROUTING', 'CHARACTER_LIMIT');
--rollback ALTER TABLE translation_provider_change DROP CONSTRAINT ck_translation_provider_change_subject;
--rollback ALTER TABLE translation_provider_change ADD CONSTRAINT ck_translation_provider_change_subject CHECK ((kind = 'LIMITS') = (provider IS NULL));
--rollback ALTER TABLE translation_provider_policy DROP CONSTRAINT ck_translation_provider_policy_routes;
--rollback ALTER TABLE translation_provider_policy DROP COLUMN share_browser_translations;
--rollback ALTER TABLE translation_provider_policy DROP COLUMN other_browser_route;
--rollback ALTER TABLE translation_provider_policy DROP COLUMN on_device_route;
--rollback DROP TABLE translation_provider_character_reservation;
--rollback DROP TABLE translation_provider_character_usage;
--rollback DELETE FROM translation_provider_setting WHERE provider = 'GOOGLE_TRANSLATE';
--rollback ALTER TABLE translation_provider_setting DROP COLUMN monthly_char_limit;
