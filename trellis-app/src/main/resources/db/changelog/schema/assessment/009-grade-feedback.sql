--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-009-grade-feedback
--comment: The teacher's comment on one question of a grade (docs/tasks/TL-190). Grades stay append-only, so a comment is part of the grade that was written with it. No foreign keys (ADR 0004).
ALTER TABLE exam_grade_item ADD COLUMN feedback VARCHAR(2000);
--rollback ALTER TABLE exam_grade_item DROP COLUMN feedback;
