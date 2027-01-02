--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-037-practice-run-statement
--comment: The statement of a true/false group a turn answered on its own, as a race asks them; null
--comment: when the question was answered whole.
ALTER TABLE self_study_run_answer ADD COLUMN statement_id VARCHAR(10);
--rollback ALTER TABLE self_study_run_answer DROP COLUMN statement_id;
