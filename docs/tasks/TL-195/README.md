# TL-195 — [ADM-014a] Platform maintenance mode end to end

Jira: [TL-195](https://tama-nguyen.atlassian.net/browse/TL-195) (Sprint 01, split from TL-138).
Repository status: backend implemented on `feat/TL-195-maintenance-mode` for owner review; not committed, not pushed. No Jira write was made. The web part (plan "Web") and the E2E run are separate changes in trellis-web.

| Document | Purpose and status | Affected modules or contracts | Relevant commits |
| --- | --- | --- | --- |
| [Maintenance mode plan](plan-maintenance-mode.md) | Backend sections 1-8, web and E2E sections for the other repo | table `platform_maintenance`, permission `platform.maintenance:manage`, REST `/api/platform/maintenance`, servlet filter `MaintenanceModeFilter`, config `trellis.maintenance.cache-ttl`, OpenAPI and client packages | none yet |

## Deviations from the plan

- Paths are `/api/platform/maintenance`, not `/api/v1/...`: this backend has no `/api/v1` prefix. The gate's allowlist follows the real paths (`/api/auth`, `/api/me`) and also opens `/api/app-config`, which the sign-in screen reads before anyone is authenticated.
- The three audit actions (`maintenance.enabled`, `maintenance.disabled`, `maintenance.updated`) are recorded through `AuditRecorder` inside the `@Transactional` use case, not `@Audited`: that annotation fixes one action per method. The row still commits with the change.
- The permission changeset is `identity/017-maintenance-permission.sql` (it inserts into `role_permission`, so it sits after the identity roles, like 016); the table changeset is `platform/maintenance/001-maintenance-setting.sql`.
- The cache of the node that wrote is evicted after commit, not at write time, so a concurrent request cannot re-cache the old row. Other nodes catch up within `cache-ttl`. The cache itself absorbs a database failure (see the performance review fixes below).

## Performance review fixes

- The public status read goes through `MaintenanceStateCache` and answers `Cache-Control: public, max-age=<cache-ttl>`. No `@RateLimited` on it: the aspect's default key would put every anonymous caller in one shared bucket, and a per-address key needs a new policy for a read that no longer touches the database; the per-address baseline quota already covers the route.
- The gate blocks an anonymous caller at once; an authenticated actor's manage decision is cached per actor in a Caffeine cache (10k entries, expiry = `cache-ttl`). `trellis-app` now declares `libs.caffeine` itself (already in the version catalog).
- The cache reloads single-flight (`tryLock`; others serve the stale entry, or wait when nothing is loaded). On a failed reload it keeps the last known state for another TTL, or reports "open" if nothing was ever loaded, and logs one WARN per outage.
- Validation: Bean Validation on the request (`@Min(1)` on `expectedVersion` is new in OpenAPI); the validator and pipeline bean are gone. "A message is required while enabled" is the domain value `MaintenanceSetting`, which also trims. The command uses primitives, the port takes the domain value, and the early version check is dropped (the guarded UPDATE answers the conflict).
- Authentication runs before the gate, so an anonymous call to a protected path answers 401, not 503; the gate's anonymous branch is covered by `MaintenanceModeFilterTest`.

## Evidence

See the final report of the implementing session: focused `MaintenanceModeTest` (7 tests), guardrail tests, `./gradlew build`, `exportApiContracts`, `generate.sh --check`, npm package build.
