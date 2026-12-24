--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-012-video-learner-review-settings
--comment: The daily card limits of review are fixed in Release 1 (10 new cards and 100 reviews a day),
--comment: so the editable columns go (docs/how/breaking-changes.md). The sentence cards that practice
--comment: makes by itself get their own settings: on by default, at most 5 new ones a day (0 to 20),
--comment: counted inside the 10 new cards.
ALTER TABLE video_learner DROP CONSTRAINT ck_video_learner_limits;
ALTER TABLE video_learner DROP COLUMN daily_new_limit;
ALTER TABLE video_learner DROP COLUMN daily_review_limit;
ALTER TABLE video_learner ADD COLUMN sentence_cards_automatic BOOLEAN NOT NULL DEFAULT true;
ALTER TABLE video_learner ADD COLUMN sentence_cards_per_day INTEGER NOT NULL DEFAULT 5;
ALTER TABLE video_learner ADD CONSTRAINT ck_video_learner_sentence_cards
    CHECK (sentence_cards_per_day BETWEEN 0 AND 20);
--rollback ALTER TABLE video_learner DROP CONSTRAINT ck_video_learner_sentence_cards;
--rollback ALTER TABLE video_learner DROP COLUMN sentence_cards_per_day;
--rollback ALTER TABLE video_learner DROP COLUMN sentence_cards_automatic;
--rollback ALTER TABLE video_learner ADD COLUMN daily_new_limit INTEGER NOT NULL DEFAULT 20;
--rollback ALTER TABLE video_learner ADD COLUMN daily_review_limit INTEGER NOT NULL DEFAULT 200;
--rollback ALTER TABLE video_learner ADD CONSTRAINT ck_video_learner_limits CHECK (daily_new_limit BETWEEN 0 AND 500 AND daily_review_limit BETWEEN 0 AND 2000);
