--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-032-public-video-search-unaccent
--comment: The public list is searched ignoring accents, so a title typed without Vietnamese tone marks
--comment: is still found. unaccent is a trusted extension: the database owner may create it.
CREATE EXTENSION IF NOT EXISTS unaccent;
--rollback DROP EXTENSION IF EXISTS unaccent;
