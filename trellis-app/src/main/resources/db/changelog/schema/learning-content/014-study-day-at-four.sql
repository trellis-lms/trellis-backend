--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-014-study-day-at-four
--comment: A study day starts at 04:00 everywhere, and the streak is read from the days of the answers
--comment: instead of being counted (docs/tasks/TL-184). Practice answers were dated by the calendar day,
--comment: so their study_date is computed again from answered_at. The zone at answer time was never
--comment: stored: the learner's current one is used. The index serves "the days this learner studied".
--comment: The three streak columns of video_learner are no longer read or written. They are kept with
--comment: their data and marked unused; their defaults keep inserts working.
--comment: A stored zone that is not a region name Postgres knows (an offset, say) is read as UTC here,
--comment: as the application reads it; video_learner.time_zone itself is not changed.
WITH region AS MATERIALIZED (
    SELECT name FROM pg_timezone_names WHERE name LIKE '%/%'
), learner_zone AS (
    SELECT l.id, COALESCE(r.name, 'UTC') AS name
      FROM video_learner l
      LEFT JOIN region r ON r.name = l.time_zone
)
UPDATE video_practice_answer a
   SET study_date = CAST((a.answered_at AT TIME ZONE z.name) - INTERVAL '4 hours' AS date)
  FROM learner_zone z
 WHERE z.id = a.learner_id;
CREATE INDEX ix_video_practice_answer_learner_day ON video_practice_answer (learner_id, study_date);
COMMENT ON COLUMN video_learner.current_streak IS 'Unused: the streak is read from the days of the answers';
COMMENT ON COLUMN video_learner.longest_streak IS 'Unused: the streak is read from the days of the answers';
COMMENT ON COLUMN video_learner.last_study_date IS 'Unused: the streak is read from the days of the answers';
--rollback DROP INDEX ix_video_practice_answer_learner_day;
--rollback COMMENT ON COLUMN video_learner.current_streak IS NULL;
--rollback COMMENT ON COLUMN video_learner.longest_streak IS NULL;
--rollback COMMENT ON COLUMN video_learner.last_study_date IS NULL;
