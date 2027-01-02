--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-044-drop-practice-answer-json
--comment: What a learner gave is read from typed_text, video_practice_blank and self_rating, so the
--comment: answers array goes. A stored dictation keeps its text in typed_text.
UPDATE video_practice_answer SET typed_text = left(answers ->> 0, 1000)
 WHERE exercise_kind = 'DICTATION' AND typed_text IS NULL;
ALTER TABLE video_practice_answer DROP COLUMN answers;
--rollback ALTER TABLE video_practice_answer ADD COLUMN answers JSONB NOT NULL DEFAULT '[]';
