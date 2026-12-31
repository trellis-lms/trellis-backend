--liquibase formatted sql

--changeset tam.nguyenthanh:identity-030-administrator-permissions
--comment: An administrator has full rights: platform-admin holds every permission except the workers' own,
--comment: which answer for a program and never for a person (the service-only key reads and the result
--comment: writes of the three workers). Included after every module's seed, so the permission table is
--comment: complete here. A later changeset that adds a permission grants it to platform-admin itself;
--comment: AdministratorPermissionsTest fails when one does not.
INSERT INTO role_permission (role_id, permission)
SELECT r.id, p.code
  FROM permission p
  JOIN role r ON r.tenant_id IS NULL AND r.name = 'platform-admin'
 WHERE p.code NOT IN ('caption-source-key:read', 'translation-provider-key:read',
       'video-transcript:record', 'public-video:classify', 'review-topic:record')
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback -- The rows added here are not told apart from earlier grants, so they stay.
