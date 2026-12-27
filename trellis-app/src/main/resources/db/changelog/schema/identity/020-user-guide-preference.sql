--liquibase formatted sql
--changeset tam.nguyenthanh:identity-020-user-guide-preference
--comment: Which of a user's on-screen guides are switched off or back on, so the choice follows them across
--comment: devices. No row means the guide behaves as by default. guide_key is owned by the client.
CREATE SEQUENCE user_guide_preference_id_seq;
CREATE TABLE user_guide_preference (
    id         BIGINT       NOT NULL DEFAULT nextval('user_guide_preference_id_seq'),
    user_id    BIGINT       NOT NULL,
    role       VARCHAR(16)  NOT NULL,
    guide_key  VARCHAR(64)  NOT NULL,
    enabled    BOOLEAN      NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT pk_user_guide_preference PRIMARY KEY (id),
    CONSTRAINT uq_user_guide_preference UNIQUE (user_id, role, guide_key),
    CONSTRAINT ck_user_guide_preference_role CHECK (role IN ('TEACHER', 'STUDENT'))
);
ALTER SEQUENCE user_guide_preference_id_seq OWNED BY user_guide_preference.id;
--rollback DROP TABLE user_guide_preference;
