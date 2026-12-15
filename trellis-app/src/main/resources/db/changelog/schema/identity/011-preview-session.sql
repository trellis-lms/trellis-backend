--liquibase formatted sql

--changeset tam.nguyenthanh:identity-011-preview-session
--comment: A preview session lets one signed-in user look at a resource as an audience would see it (a
--comment: course as a learner). user_id is the id of a users row (no foreign key, ADR 0004; the application
--comment: validates it, ADR 0013). user_session_id is the native login session that started it, NULL for an
--comment: identity-provider caller, which has no user_session row; it names no foreign key because live
--comment: sessions are purged while previews outlive them briefly. Logout and single-session replacement
--comment: end previews explicitly and the purge job deletes ended or expired rows, so nothing cascades.
--comment: resource_type and resource_id name the previewed scope of any registered resource type. The
--comment: partial index serves "this user's active previews", read on every start and every sign-out.
CREATE SEQUENCE preview_session_id_seq INCREMENT BY 1;
CREATE TABLE preview_session (
    id              BIGINT       DEFAULT nextval('preview_session_id_seq') PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    user_session_id BIGINT,
    audience        VARCHAR(16)  NOT NULL,
    resource_type   VARCHAR(60)  NOT NULL,
    resource_id     VARCHAR(200) NOT NULL,
    content_version VARCHAR(16)  NOT NULL,
    started_at      TIMESTAMPTZ  NOT NULL,
    expires_at      TIMESTAMPTZ  NOT NULL,
    ended_at        TIMESTAMPTZ,
    CONSTRAINT ck_preview_session_audience CHECK (audience IN ('LEARNER', 'INSTRUCTOR')),
    CONSTRAINT ck_preview_session_content_version CHECK (content_version IN ('PUBLISHED', 'DRAFT'))
);
ALTER SEQUENCE preview_session_id_seq OWNED BY preview_session.id;
CREATE INDEX ix_preview_session_active_user ON preview_session (user_id) WHERE ended_at IS NULL;
-- The purge job scans by expiry.
CREATE INDEX ix_preview_session_expires ON preview_session (expires_at);
--rollback DROP TABLE preview_session;
