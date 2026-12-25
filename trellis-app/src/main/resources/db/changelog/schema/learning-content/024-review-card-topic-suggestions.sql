--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-024-review-card-topic-suggestions
--comment: The likely topics of a word automatic sorting was not sure of, offered to the learner.
ALTER TABLE review_card ADD COLUMN topic_suggestions JSONB NOT NULL DEFAULT '[]';
--rollback ALTER TABLE review_card DROP COLUMN topic_suggestions;
