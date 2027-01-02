--liquibase formatted sql

--changeset tam.nguyenthanh:platform-seo-002-seo-permission
--comment: Editing the SEO setting is an operator task. Included after identity, which owns the permission and role tables.
INSERT INTO permission (code, module) VALUES ('platform.seo:manage', 'platform');

INSERT INTO role_permission (role_id, permission)
SELECT id, 'platform.seo:manage' FROM role WHERE tenant_id IS NULL AND name = 'platform-admin'
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission = 'platform.seo:manage';
--rollback DELETE FROM permission WHERE code = 'platform.seo:manage';
