--liquibase formatted sql

--changeset tam.nguyenthanh:identity-016-audit-export-permission
--comment: Audit downloads are separate from on-screen reads and restricted to global operators.
INSERT INTO role_permission (role_id, permission)
SELECT id, 'platform.audit:export' FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'platform.audit:export' AND role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'platform-admin');
