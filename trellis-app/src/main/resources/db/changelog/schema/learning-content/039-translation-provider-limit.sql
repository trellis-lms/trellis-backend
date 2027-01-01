--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-039-translation-provider-limit
--comment: The last time a real job found a key at its provider's limit, without credit or
--comment: overloaded, until a later answer or a passed test. Such a key is still tried, unlike a refused one.
ALTER TABLE translation_provider_key ADD COLUMN limit_kind VARCHAR(16);
ALTER TABLE translation_provider_key ADD COLUMN limited_at TIMESTAMPTZ;
ALTER TABLE translation_provider_key ADD CONSTRAINT ck_translation_provider_key_limit
    CHECK ((limit_kind IS NULL) = (limited_at IS NULL));
--rollback ALTER TABLE translation_provider_key DROP CONSTRAINT ck_translation_provider_key_limit;
--rollback ALTER TABLE translation_provider_key DROP COLUMN limited_at;
--rollback ALTER TABLE translation_provider_key DROP COLUMN limit_kind;
