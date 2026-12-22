--liquibase formatted sql

--changeset tam.nguyenthanh:identity-018-permission
--comment: The permissions that exist, one row per code. Rows are written only by changesets; the application checks them against the @PermissionCatalog classes at startup (PermissionCatalogVerifier).
--comment: A module that adds a permission inserts its row in the same changeset that grants it to roles. No foreign key from role_permission (ADR 0004).
CREATE TABLE permission (
  code       VARCHAR(150) PRIMARY KEY,
  module     VARCHAR(60)  NOT NULL,
  created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

INSERT INTO permission (code, module) VALUES
  ('platform.events:replay', 'platform'),
  ('platform.read-models:rebuild', 'platform'),
  ('platform.audit:read', 'platform'),
  ('platform.audit:export', 'platform'),
  ('platform.maintenance:manage', 'platform'),
  ('platform.role-grants:manage', 'platform'),
  ('settings:read', 'identity'),
  ('settings:write', 'identity'),
  ('user:read', 'identity'),
  ('user:manage', 'identity'),
  ('course:read', 'learning-content'),
  ('course:create', 'learning-content'),
  ('course:preview', 'learning-content'),
  ('course:manage', 'learning-content'),
  ('video-transcript:record', 'learning-content'),
  ('video-study:use', 'learning-content'),
  ('notification:read', 'notification'),
  ('notification:read-staff', 'notification'),
  ('notification:manage', 'notification');
--rollback DROP TABLE permission;
