--liquibase formatted sql

--changeset tam.nguyenthanh:identity-010-instructor-role
--comment: Native accounts receive learner and instructor through default-roles configuration.
--comment: Each business module owns the instructor permissions it adds; no global management grant.
INSERT INTO role (tenant_id, name, description, created_at) VALUES
    (NULL, 'instructor', 'Creates personally owned learning content', TIMESTAMPTZ '2026-12-14 00:00:00+00')
ON CONFLICT (tenant_id, name) DO NOTHING;
--rollback DELETE FROM role WHERE tenant_id IS NULL AND name = 'instructor';
