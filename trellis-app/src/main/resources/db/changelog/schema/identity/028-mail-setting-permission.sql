--liquibase formatted sql

--changeset tam.nguyenthanh:identity-028-mail-setting-permission
--comment: mail-settings:manage from IdentityPermissions, for the platform-admin system role.
INSERT INTO permission (code, module) VALUES ('mail-settings:manage', 'identity')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role_id, permission)
SELECT id, 'mail-settings:manage' FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'mail-settings:manage';
--rollback DELETE FROM permission WHERE code = 'mail-settings:manage';
