--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-022-video-assignment-quiz
--comment: A video assignment may end with an exam round (docs/tasks/TL-197). No index: nothing looks
--comment: an assignment up by its round. No foreign keys (ADR 0004).
ALTER TABLE video_assignment ADD COLUMN quiz_round_id BIGINT;
--rollback ALTER TABLE video_assignment DROP COLUMN quiz_round_id;
