# TL-195 — [ADM-014a] Platform maintenance mode end to end

Jira: https://tama-nguyen.atlassian.net/browse/TL-195 (Sprint 01, split from TL-138).

## Goal
An admin turns maintenance mode on or off at runtime. While it is on:
- visitors and ordinary users see the maintenance page, and the API answers 503 `MAINTENANCE_MODE`;
- admins (permission `platform.maintenance:manage`) keep full access.

## Backend (branch `feat/TL-195-maintenance-mode` from origin/main)
1. **Table `platform_maintenance`:** a singleton row with
   - `id` (always 1), `enabled`, `title` (≤120), `message` (≤1000, required when enabled),
   - `version` (optimistic), `updated_at`, `updated_by` (BIGINT, no FK).

   Add it as changeset `schema/platform/maintenance/001-maintenance-setting.sql`, with a seed row that is disabled. Include the file at the end of the platform section of `db.changelog-schema.yaml`. Add the table to `database.dbml`.
2. **Permission `platform.maintenance:manage`:** add it to `PlatformPermissions` and grant it to the admin role through a new changeset (copy how 016 `audit-export-permission` did it).
3. **Application layer**, placed per the module map (platform module): one JPA entity and a native repository; `GetMaintenanceStatusUseCase`, which is public and needs no auth; `UpdateMaintenanceUseCase`, which has these properties:
   - it carries `@RequiresPermission(MAINTENANCE_MANAGE)`, `@Transactional` and `@Audited`;
   - it validates through a `ValidationPipeline`;
   - it uses the guarded `version` update, answering 409 on a stale version;
   - it uses audit actions `maintenance.enabled`, `maintenance.disabled` and `maintenance.updated`.
   Mappers follow the house rules (no MapStruct, no `of`/`from`).
4. **REST:**
   - `GET /api/v1/platform/maintenance` returns `{enabled, title, message, version, updatedAt}`. It is `@PublicEndpoint` and exposes no `updatedBy`.
   - `PUT /api/v1/platform/maintenance` takes `{enabled, title, message, expectedVersion}`.
   - The admin history is the existing audit search filtered by action; add no new endpoint.
5. **Gate:** a servlet filter in the web edge that runs after authentication. While the mode is on, it answers the problem `503 MAINTENANCE_MODE` with `Retry-After`, unless one of these holds:
   - the caller has the permission;
   - the path is health/actuator, `/api/v1/auth/**`, `GET /api/v1/platform/maintenance`, or `/api/v1/me`.

   The filter reads the state through a small in-memory cache with a TTL (default 5 s, config key `trellis.maintenance.cache-ttl`, classified in `SensitiveProperties`), so it does not hit the database on every request. A write evicts the local cache. Add the `ErrorCode`, and put the messages in the catalogue.
6. **Tests** (authorized for this ticket):
   - non-admin is blocked with 503 while the mode is on, and an admin passes;
   - the allowlisted paths pass;
   - a stale version answers 409;
   - a write without the permission answers 403;
   - each change writes an audit row;
   - turning the mode off restores access.
7. **Contracts:** export them, run `generate.sh`, and build the npm package.
8. **Docs:** write `docs/tasks/TL-195/README.md` (the impact index) and put this plan beside it.

## Web (branch `feat/TL-195-maintenance-mode` from origin/main, in a **git worktree**)
The main checkout has uncommitted work that must not be touched.
1. **Pin contracts** to the backend commit and regenerate.
2. **Add `entities/maintenance/maintenance.api.ts` and `.queries.ts`** using the generated client and a key factory. The query polls slowly (60 s) and refetches on window focus.
3. **Remove the localStorage preview** (`maintenance.preview.ts`, `MAINTENANCE_STORAGE_KEY`, `isMaintenanceAdmin`).
   - The admin check becomes `useCan().can(PERMISSIONS.MAINTENANCE_MANAGE)`.
   - Saving uses a mutation that sends `expectedVersion`, maps a 409 to the existing conflict message, and invalidates the key.
   - The history list comes from the audit search filtered by the `maintenance.*` actions, or is dropped if that is too costly. Keep the UI as it is.
4. **`MaintenanceGate`** reads the query. Also, `http.ts` treats a 503 `MAINTENANCE_MODE` as "show the maintenance page": invalidate the maintenance query, with no toast storm.
5. **Mock mode:** add an MSW handler for the two endpoints, keeping state in memory, so a bare `npm run dev` still works. The admin is decided by permission, not by user id.
6. **Keep i18n parity**, and run the full gate from AGENTS.md.

## E2E (after both build)
Run on an isolated compose project `tl195-e2e` with its own ports. Do not run gradle at the same time as Docker work. Steps: an admin turns the mode on; a visitor sees the maintenance page and the API answers 503; the admin still navigates; the admin turns it off; the visitor is back. Record the evidence in the web `docs/tasks/TL-195/README.md`, then tear the stack down.

## Out of scope
Scheduled windows or a planned end time, and per-module maintenance; both stay in TL-138.
