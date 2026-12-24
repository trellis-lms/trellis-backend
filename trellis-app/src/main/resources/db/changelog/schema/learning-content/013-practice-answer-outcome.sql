--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-013-practice-answer-outcome
--comment: The server now decides how an answered exercise went (outcome MISSED, SHAKY or FINE, from the
--comment: score or the learner's own rating), so practice can make sentence cards without trusting the
--comment: browser (docs/tasks/TL-50, ADR 0022). Existing rows are backfilled with the same thresholds:
--comment: dictation >= 90 fine, >= 60 shaky; fill-blank 100 fine, >= 1 shaky; shadowing from its rating.
--comment: sentence_key is the normalized sentence (the card key); old rows keep it null and the card rule
--comment: ignores them. context says where the exercise was done. LISTEN_REPEAT is a self-rated kind.
--comment: The partial index serves "the newest answers of this sentence"; md5 keeps its entries small.
ALTER TABLE video_practice_answer ADD COLUMN outcome VARCHAR(16);
ALTER TABLE video_practice_answer ADD COLUMN self_rating VARCHAR(8);
ALTER TABLE video_practice_answer ADD COLUMN context VARCHAR(16) NOT NULL DEFAULT 'SELF_STUDY';
ALTER TABLE video_practice_answer ADD COLUMN sentence_key VARCHAR(1000);
UPDATE video_practice_answer
   SET self_rating = CASE lower(answers ->> 0) WHEN 'good' THEN 'GOOD' WHEN 'ok' THEN 'OK' ELSE 'HARD' END
 WHERE exercise_kind = 'SHADOWING';
UPDATE video_practice_answer
   SET outcome = CASE
         WHEN exercise_kind = 'SHADOWING' THEN
              CASE self_rating WHEN 'GOOD' THEN 'FINE' WHEN 'OK' THEN 'SHAKY' ELSE 'MISSED' END
         WHEN exercise_kind = 'DICTATION' THEN
              CASE WHEN score >= 90 THEN 'FINE' WHEN score >= 60 THEN 'SHAKY' ELSE 'MISSED' END
         ELSE CASE WHEN score >= 100 THEN 'FINE' WHEN score >= 1 THEN 'SHAKY' ELSE 'MISSED' END
       END;
ALTER TABLE video_practice_answer ALTER COLUMN outcome SET NOT NULL;
ALTER TABLE video_practice_answer DROP CONSTRAINT ck_video_practice_answer_kind;
ALTER TABLE video_practice_answer ADD CONSTRAINT ck_video_practice_answer_kind CHECK (
    exercise_kind IN ('FILL_BLANK', 'DICTATION', 'SHADOWING', 'LISTEN_REPEAT'));
ALTER TABLE video_practice_answer ADD CONSTRAINT ck_video_practice_answer_outcome CHECK (
    outcome IN ('MISSED', 'SHAKY', 'FINE'));
ALTER TABLE video_practice_answer ADD CONSTRAINT ck_video_practice_answer_self_rating CHECK (
    self_rating IS NULL OR self_rating IN ('HARD', 'OK', 'GOOD'));
ALTER TABLE video_practice_answer ADD CONSTRAINT ck_video_practice_answer_context CHECK (
    context IN ('SELF_STUDY', 'REVIEW', 'LESSON'));
CREATE INDEX ix_video_practice_answer_sentence
    ON video_practice_answer (learner_id, youtube_video_id, md5(sentence_key), answered_at DESC, id DESC)
    WHERE sentence_key IS NOT NULL;
--rollback DROP INDEX ix_video_practice_answer_sentence;
--rollback DELETE FROM video_practice_answer WHERE exercise_kind = 'LISTEN_REPEAT';
--rollback ALTER TABLE video_practice_answer DROP CONSTRAINT ck_video_practice_answer_context;
--rollback ALTER TABLE video_practice_answer DROP CONSTRAINT ck_video_practice_answer_self_rating;
--rollback ALTER TABLE video_practice_answer DROP CONSTRAINT ck_video_practice_answer_outcome;
--rollback ALTER TABLE video_practice_answer DROP CONSTRAINT ck_video_practice_answer_kind;
--rollback ALTER TABLE video_practice_answer ADD CONSTRAINT ck_video_practice_answer_kind CHECK (exercise_kind IN ('FILL_BLANK', 'DICTATION', 'SHADOWING'));
--rollback ALTER TABLE video_practice_answer DROP COLUMN sentence_key;
--rollback ALTER TABLE video_practice_answer DROP COLUMN context;
--rollback ALTER TABLE video_practice_answer DROP COLUMN self_rating;
--rollback ALTER TABLE video_practice_answer DROP COLUMN outcome;
