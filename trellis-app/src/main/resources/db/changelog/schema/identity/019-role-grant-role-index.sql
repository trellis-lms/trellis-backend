--liquibase formatted sql
--changeset tam.nguyenthanh:identity-019-role-grant-role-index
--comment: The user list filters by role. The unique constraint leads with user_id, so finding the few holders
--comment: of a rare role read every grant; evidence in docs/tasks/TL-210.
CREATE INDEX ix_role_grant_role_user ON role_grant (role_id, user_id);
--rollback DROP INDEX ix_role_grant_role_user;
