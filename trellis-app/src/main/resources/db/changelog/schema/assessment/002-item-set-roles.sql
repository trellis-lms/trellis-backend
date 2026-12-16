--liquibase formatted sql

--changeset tam.nguyenthanh:assessment-002-item-set-roles
--comment: Permissions of the module (AssessmentPermissions). 'learner' is the role every native account gets
--comment: from trellis.identity.default-role (alongside 'instructor'), so every learner and teacher can author
--comment: and read their own item sets; the owner check in the application is what keeps one user out of
--comment: another's. No dedicated owner role: sharing (grants on the item-set scope) is a later story.
--comment: Every role is found by name, never by id; ON CONFLICT keeps the seed idempotent.
INSERT INTO role_permission (role_id, permission)
SELECT r.id, seed.permission
  FROM (VALUES
        ('learner', 'item-set:read'),
        ('learner', 'item-set:manage')) AS seed(role_name, permission)
  JOIN role r ON r.tenant_id IS NULL AND r.name = seed.role_name
ON CONFLICT (role_id, permission) DO NOTHING;
--rollback DELETE FROM role_permission WHERE permission LIKE 'item-set:%';
