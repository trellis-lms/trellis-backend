--liquibase formatted sql

--changeset tam.nguyenthanh:identity-024-feedback-permission
--comment: feedback:manage from IdentityPermissions, for the platform-admin system role.
INSERT INTO permission (code, module) VALUES ('feedback:manage', 'identity')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role_id, permission)
SELECT id, 'feedback:manage' FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'feedback:manage';
--rollback DELETE FROM permission WHERE code = 'feedback:manage';
