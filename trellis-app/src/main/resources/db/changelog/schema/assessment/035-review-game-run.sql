--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-035-review-game-run
--comment: One finished timed review game and the score the server gave it, so a run sent again counts once. The answers are not kept. No foreign keys (ADR 0004).
CREATE SEQUENCE review_game_run_id_seq INCREMENT BY 1;
CREATE TABLE review_game_run (
    id            BIGINT       DEFAULT nextval('review_game_run_id_seq') PRIMARY KEY,
    learner_id    BIGINT       NOT NULL,
    round_id      BIGINT       NOT NULL,
    client_run_id VARCHAR(100) NOT NULL,
    score         INTEGER      NOT NULL,
    played_at     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_review_game_run_score CHECK (score >= 0)
);
ALTER SEQUENCE review_game_run_id_seq OWNED BY review_game_run.id;
CREATE UNIQUE INDEX ux_review_game_run_client ON review_game_run (learner_id, round_id, client_run_id);
--rollback DROP TABLE review_game_run;
