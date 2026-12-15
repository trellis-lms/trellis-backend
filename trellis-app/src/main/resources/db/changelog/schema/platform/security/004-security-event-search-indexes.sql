--liquibase formatted sql

--changeset tam.nguyenthanh:platform-security-004-security-event-search-indexes
--comment: GET /api/platform/security-events filters by actor, action, outcome, error code and correlation id and
--comment: pages newest id first. The existing actor index is ordered by time and starts with actor
--comment: type, which the search does not filter, so it cannot serve these. Equality column first and id last
--comment: puts each filter's rows already in page order. Measured on 500k rows with rare values: a sequential
--comment: scan (16-20 ms) or a long primary-key walk (40 ms) before, 0.05-0.3 ms after. Outcome is mostly
--comment: SUCCESS, so a rare REJECTED or ERROR is exactly the case the primary key walk handles badly.
--comment: error_code is NULL on most rows, hence the partial index (88 kB instead of about 15 MB); an
--comment: equality filter on it implies NOT NULL, so the planner may use it with a bound parameter.
CREATE INDEX ix_security_event_actor_id ON security_event (actor_id, id);
CREATE INDEX ix_security_event_action ON security_event (action, id);
CREATE INDEX ix_security_event_outcome ON security_event (outcome, id);
CREATE INDEX ix_security_event_error_code ON security_event (error_code, id) WHERE error_code IS NOT NULL;
CREATE INDEX ix_security_event_correlation ON security_event (correlation_id);
--rollback DROP INDEX ix_security_event_correlation;
--rollback DROP INDEX ix_security_event_error_code;
--rollback DROP INDEX ix_security_event_outcome;
--rollback DROP INDEX ix_security_event_action;
--rollback DROP INDEX ix_security_event_actor_id;
