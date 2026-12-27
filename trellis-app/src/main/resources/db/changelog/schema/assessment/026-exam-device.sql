--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-026-exam-device
--comment: A timed exam attempt is bound to the login session and browser that write it, and a browser to one person at a time. device_hash is a keyed hash of the browser's token, never the token. The partial unique index allows one open lock per device, which settles two people starting at once. exam_device_event keeps conflicts, rebinds and recoveries. No foreign keys (ADR 0004).
CREATE SEQUENCE exam_attempt_binding_id_seq INCREMENT BY 1;
CREATE TABLE exam_attempt_binding (
    id                  BIGINT      DEFAULT nextval('exam_attempt_binding_id_seq') PRIMARY KEY,
    attempt_id          BIGINT      NOT NULL,
    session_id          BIGINT,
    device_hash         VARCHAR(64),
    recovery_granted_at TIMESTAMPTZ,
    recovery_granted_by BIGINT,
    created_at          TIMESTAMPTZ NOT NULL,
    updated_at          TIMESTAMPTZ NOT NULL
);
ALTER SEQUENCE exam_attempt_binding_id_seq OWNED BY exam_attempt_binding.id;
CREATE UNIQUE INDEX ux_exam_attempt_binding_attempt ON exam_attempt_binding (attempt_id);
CREATE INDEX ix_exam_attempt_binding_device ON exam_attempt_binding (device_hash)
    WHERE device_hash IS NOT NULL;

CREATE SEQUENCE exam_device_lock_id_seq INCREMENT BY 1;
CREATE TABLE exam_device_lock (
    id          BIGINT      DEFAULT nextval('exam_device_lock_id_seq') PRIMARY KEY,
    device_hash VARCHAR(64) NOT NULL,
    student_id  BIGINT,
    guest_id    BIGINT,
    acquired_at TIMESTAMPTZ NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    released_at TIMESTAMPTZ,
    CONSTRAINT ck_exam_device_lock_holder CHECK (num_nonnulls(student_id, guest_id) = 1)
);
ALTER SEQUENCE exam_device_lock_id_seq OWNED BY exam_device_lock.id;
CREATE UNIQUE INDEX ux_exam_device_lock_open ON exam_device_lock (device_hash)
    WHERE released_at IS NULL;

CREATE SEQUENCE exam_device_event_id_seq INCREMENT BY 1;
CREATE TABLE exam_device_event (
    id          BIGINT      DEFAULT nextval('exam_device_event_id_seq') PRIMARY KEY,
    attempt_id  BIGINT,
    round_id    BIGINT      NOT NULL,
    student_id  BIGINT,
    guest_id    BIGINT,
    kind        VARCHAR(24) NOT NULL,
    session_id  BIGINT,
    device_hash VARCHAR(64),
    actor_id    BIGINT,
    reason      VARCHAR(500),
    created_at  TIMESTAMPTZ NOT NULL
);
ALTER SEQUENCE exam_device_event_id_seq OWNED BY exam_device_event.id;
CREATE INDEX ix_exam_device_event_round ON exam_device_event (round_id, id);
--rollback DROP TABLE exam_device_event;
--rollback DROP TABLE exam_device_lock;
--rollback DROP TABLE exam_attempt_binding;
