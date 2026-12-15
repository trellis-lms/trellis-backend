--liquibase formatted sql

--changeset tam.nguyenthanh:identity-015-user-directory-indexes
--comment: The administrator's search is a case-insensitive prefix on email or display name. uq_users_email is
--comment: case-sensitive and cannot serve lower(email) LIKE 'abc%', so each searched expression gets its own
--comment: pattern-ops index (prefix matching works under any collation). Results are ordered by id, so a
--comment: match is sorted from the index hits; the directory is an operator screen, not a hot path.
CREATE INDEX ix_users_email_prefix ON users (lower(email) text_pattern_ops);
CREATE INDEX ix_users_display_name_prefix ON users (lower(display_name) text_pattern_ops);
--rollback DROP INDEX ix_users_display_name_prefix;
--rollback DROP INDEX ix_users_email_prefix;
