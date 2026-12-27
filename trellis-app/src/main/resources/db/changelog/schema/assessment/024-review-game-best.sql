--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-024-review-game-best
--comment: A student's best score in the timed review game, one row per round. Practice only: no gradebook reads it and the teacher never sees it. The index finds a student's released papers. No foreign keys (ADR 0004).
CREATE SEQUENCE review_game_best_id_seq INCREMENT BY 1;
CREATE TABLE review_game_best (
    id         BIGINT      DEFAULT nextval('review_game_best_id_seq') PRIMARY KEY,
    learner_id BIGINT      NOT NULL,
    round_id   BIGINT      NOT NULL,
    best_score INTEGER     NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_review_game_best_score CHECK (best_score >= 0)
);
ALTER SEQUENCE review_game_best_id_seq OWNED BY review_game_best.id;
CREATE UNIQUE INDEX ux_review_game_best_round ON review_game_best (learner_id, round_id);
CREATE INDEX ix_mistake_paper_learner ON mistake_paper (learner_id, round_id);
--rollback DROP INDEX ix_mistake_paper_learner;
--rollback DROP TABLE review_game_best;
