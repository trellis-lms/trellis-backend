--liquibase formatted sql

--changeset tam.nguyenthanh:classroom-003-existing-teachers
--comment: Sign-up now gives learner only and an administrator grants instructor (ADR 0012 note). Default roles are applied at sign-in and never stored, so without this every account that already teaches would lose its tools: each owner of a question bank, an exam or a course gets a stored global instructor grant first.
INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by)
SELECT owners.user_id, r.id, '*', '*', CURRENT_TIMESTAMP, 'liquibase:classroom-003'
  FROM (SELECT owner_id AS user_id FROM question_bank
        UNION SELECT owner_id FROM question_set
        UNION SELECT owner_id FROM course WHERE owner_id IS NOT NULL) AS owners
  JOIN role r ON r.tenant_id IS NULL AND r.name = 'instructor'
ON CONFLICT (user_id, role_id, scope_type, scope_id) DO NOTHING;
--rollback DELETE FROM role_grant WHERE granted_by = 'liquibase:classroom-003';
