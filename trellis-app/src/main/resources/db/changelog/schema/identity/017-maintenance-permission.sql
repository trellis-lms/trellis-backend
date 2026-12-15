--liquibase formatted sql

--changeset tam.nguyenthanh:identity-017-maintenance-permission
--comment: Only global operators may turn platform maintenance mode on or off, and they keep full access while it is on (TL-195).
INSERT INTO role_permission (role_id, permission)
SELECT id, 'platform.maintenance:manage' FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'platform.maintenance:manage' AND role_id IN (SELECT id FROM role WHERE tenant_id IS NULL AND name = 'platform-admin');
