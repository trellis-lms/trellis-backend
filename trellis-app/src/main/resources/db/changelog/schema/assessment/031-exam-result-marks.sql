--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-031-exam-result-marks
--comment: A round may show each question as right, partly or wrong apart from its answer key. Rounds and releases that exist never chose this, so theirs is NEVER; the default stays for a writer that does not know the column yet.
ALTER TABLE exam_round ADD COLUMN marks_release VARCHAR(16) NOT NULL DEFAULT 'NEVER';
ALTER TABLE exam_release ADD COLUMN marks_release VARCHAR(16) NOT NULL DEFAULT 'NEVER';
--rollback ALTER TABLE exam_release DROP COLUMN marks_release;
--rollback ALTER TABLE exam_round DROP COLUMN marks_release;
