--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-036-drop-practice-run-outcomes
--comment: Each turn of a practice run is a row of self_study_run_answer. Stored outcomes become rows,
--comment: as self-checks because no mark was kept, and the column goes.
INSERT INTO self_study_run_answer (run_id, position, question_id, mark, is_known)
SELECT r.id, o.position - 1, o.value ->> 'questionId', 'SELF_CHECK',
       CAST(o.value ->> 'known' AS boolean)
  FROM self_study_run r
       CROSS JOIN LATERAL jsonb_array_elements(r.outcomes) WITH ORDINALITY AS o(value, position)
 WHERE NOT EXISTS (SELECT 1 FROM self_study_run_answer a WHERE a.run_id = r.id);
ALTER TABLE self_study_run DROP COLUMN outcomes;
--rollback ALTER TABLE self_study_run ADD COLUMN outcomes JSONB NOT NULL DEFAULT '[]';
