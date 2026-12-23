--liquibase formatted sql

--changeset tam.nguyenthanh:classroom-001-teaching-class
--comment: Classes, their members and single-use invite codes (ADR 0020). A member row is one stay of a student in a class: removal sets removed_at and a rejoin is a new row, so the partial unique index allows one active row per student and class, also under two codes used at once. Invite codes are unique for ever, used ones included, so an old code never lets anyone into another class. Expiry is computed from expires_at, never stored as a state. No foreign keys (ADR 0004).
CREATE SEQUENCE teaching_class_id_seq INCREMENT BY 1;
CREATE TABLE teaching_class (
    id          BIGINT        DEFAULT nextval('teaching_class_id_seq') PRIMARY KEY,
    owner_id    BIGINT        NOT NULL,
    name        VARCHAR(120)  NOT NULL,
    description VARCHAR(1000),
    archived_at TIMESTAMPTZ,
    version     BIGINT        NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL,
    updated_at  TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_teaching_class_version CHECK (version >= 1),
    CONSTRAINT ck_teaching_class_name CHECK (length(name) >= 1)
);
ALTER SEQUENCE teaching_class_id_seq OWNED BY teaching_class.id;
CREATE INDEX ix_teaching_class_owner ON teaching_class (owner_id, archived_at, id);

CREATE SEQUENCE teaching_class_member_id_seq INCREMENT BY 1;
CREATE TABLE teaching_class_member (
    id                  BIGINT      DEFAULT nextval('teaching_class_member_id_seq') PRIMARY KEY,
    class_id            BIGINT      NOT NULL,
    student_id          BIGINT      NOT NULL,
    joined_at           TIMESTAMPTZ NOT NULL,
    removed_at          TIMESTAMPTZ,
    joined_by_invite_id BIGINT
);
ALTER SEQUENCE teaching_class_member_id_seq OWNED BY teaching_class_member.id;
CREATE UNIQUE INDEX ux_teaching_class_member_active ON teaching_class_member (class_id, student_id)
    WHERE removed_at IS NULL;
CREATE INDEX ix_teaching_class_member_class ON teaching_class_member (class_id, id);
CREATE INDEX ix_teaching_class_member_student ON teaching_class_member (student_id, removed_at);

CREATE SEQUENCE teaching_class_invite_id_seq INCREMENT BY 1;
CREATE TABLE teaching_class_invite (
    id          BIGINT      DEFAULT nextval('teaching_class_invite_id_seq') PRIMARY KEY,
    class_id    BIGINT      NOT NULL,
    code        VARCHAR(6)  NOT NULL,
    state       VARCHAR(16) NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    created_by  BIGINT      NOT NULL,
    accepted_by BIGINT,
    accepted_at TIMESTAMPTZ,
    revoked_at  TIMESTAMPTZ,
    version     BIGINT      NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_teaching_class_invite_state CHECK (state IN ('PENDING', 'ACCEPTED', 'REVOKED')),
    CONSTRAINT ck_teaching_class_invite_accepted CHECK ((state = 'ACCEPTED') = (accepted_by IS NOT NULL)),
    CONSTRAINT ck_teaching_class_invite_code CHECK (length(code) = 6),
    CONSTRAINT ck_teaching_class_invite_version CHECK (version >= 1)
);
ALTER SEQUENCE teaching_class_invite_id_seq OWNED BY teaching_class_invite.id;
CREATE UNIQUE INDEX ux_teaching_class_invite_code ON teaching_class_invite (code);
CREATE INDEX ix_teaching_class_invite_class ON teaching_class_invite (class_id, id);
--rollback DROP TABLE teaching_class_invite;
--rollback DROP TABLE teaching_class_member;
--rollback DROP TABLE teaching_class;
