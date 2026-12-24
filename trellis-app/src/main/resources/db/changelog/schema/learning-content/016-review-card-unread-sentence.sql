--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-016-review-card-unread-sentence
--comment: Storing the readings of a transcript fills the sentence cards saved before them. Only cards
--comment: still without a reading are indexed, so the index stays small and the fill never scans.
CREATE INDEX ix_review_card_unread_sentence
    ON review_card (transcript_id) WHERE card_type = 'SENTENCE' AND pronunciation = '[]';
--rollback DROP INDEX ix_review_card_unread_sentence;
