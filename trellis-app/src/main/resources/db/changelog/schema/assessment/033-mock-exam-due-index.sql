--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-033-mock-exam-due-index
--comment: The clock job looks for the sets with an open timed exam past its deadline; only open timed exams are indexed.
CREATE INDEX ix_self_study_mock_due ON self_study_mock (set_id, deadline_at)
    WHERE submitted_at IS NULL AND deadline_at IS NOT NULL;
--rollback DROP INDEX ix_self_study_mock_due;
