--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-001-course
--comment: Course aggregate. code is the public id (unique, the lookup key of every endpoint); version is
--comment: the optimistic lock and the ETag. The created index matches the list API's keyset order
--comment: (created_at DESC, id DESC). owner_id is the id of the creator's users row (ADR 0013),
--comment: NULL for a course the system created, which has no owner and holds no grant. No foreign keys
--comment: between aggregates or modules (ADR 0004).
--comment: Sequence increment stays 1 because native defaults and Hibernate share it.
CREATE SEQUENCE course_id_seq INCREMENT BY 1;
CREATE TABLE course (
    id           BIGINT       DEFAULT nextval('course_id_seq') PRIMARY KEY,
    code         VARCHAR(17)  NOT NULL,
    name         VARCHAR(200) NOT NULL,
    description  TEXT         NOT NULL,
    status       VARCHAR(16)  NOT NULL,
    owner_id     BIGINT,
    version      BIGINT       NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL,
    activated_at TIMESTAMPTZ,
    archived_at  TIMESTAMPTZ,
    CONSTRAINT uq_course_code UNIQUE (code),
    CONSTRAINT ck_course_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_course_version CHECK (version >= 1)
);
ALTER SEQUENCE course_id_seq OWNED BY course.id;
CREATE INDEX ix_course_created ON course (created_at DESC, id DESC);
--rollback DROP TABLE course;
