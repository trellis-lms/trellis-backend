--liquibase formatted sql

--changeset tam.nguyenthanh:platform-aop-003-audit-event-search-indexes
--comment: The audit explorer filters by action, actor and correlation id and pages newest id first (TL-130).
--comment: Without these the planner walks the primary key backward until it has a page (slow for a rare
--comment: action) or scans the whole table (actor, correlation id). Measured on 500k rows: 58 ms and
--comment: 17-20 ms before, 0.05-0.2 ms after. Equality column first, id last, so each filter yields its
--comment: rows already in page order. A plain CREATE INDEX is acceptable only while the table is small;
--comment: build a later index on a large deployed table CONCURRENTLY.
CREATE INDEX ix_audit_event_action ON audit_event (action, id);
CREATE INDEX ix_audit_event_actor ON audit_event (actor_id, id);
CREATE INDEX ix_audit_event_correlation ON audit_event (correlation_id);
--rollback DROP INDEX ix_audit_event_correlation;
--rollback DROP INDEX ix_audit_event_actor;
--rollback DROP INDEX ix_audit_event_action;
