--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-010-caption-source-usage-settled
--comment: A day's success rate needs the calls that have ended: without them a call still running reads
--comment: as a failed one. Days already counted take what their kept reservations say, and never less
--comment: than their successes once the reservations are purged.
ALTER TABLE caption_source_usage ADD COLUMN settled INTEGER NOT NULL DEFAULT 0;

UPDATE caption_source_usage u
   SET settled = GREATEST(u.successes,
           (SELECT count(*) FROM caption_source_reservation r
             WHERE r.source = u.source AND r.usage_day = u.usage_day AND r.state = 'SETTLED'));
--rollback ALTER TABLE caption_source_usage DROP COLUMN settled;
