# TL-127 — [ADM-003] Manage user directory and session lifecycle

Jira: [TL-127](https://tama-nguyen.atlassian.net/browse/TL-127). Sprint 01. Repository status
(2026-12-15): **backend implemented on `feat/TL-127-user-directory` (not pushed);
web part not started**. No Jira or Confluence change was made.

| Document | Purpose and status | Affected modules or contracts | Relevant commits |
| --- | --- | --- | --- |
| [User directory plan](plan-user-directory.md) | Planned 2026-12-15: list, detail, suspend, restore and session revocation for administrators, with `user:read` and `user:manage` permissions, a permanent `user_admin_action` history and last-administrator protection. Invite and provision moved to ADM-003b. Web (section 5) is a separate task | `trellis-identity` (`users`, `user_session`, `user_session_history`, `preview_session`, `role_grant`), Liquibase `identity/012` onward, OpenAPI `/api/admin/users`, `docs/architecture/database.dbml`; trellis-web `admin/users`; trellis-ai SDK | `857a031` plan, `fe36905` schema and permissions, `3e2e4b0` read side, `477a5b2` actions and tests, `3a9e170` contracts; deviations are in section 8 of the plan |
