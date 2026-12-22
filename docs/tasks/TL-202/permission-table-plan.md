# TL-202: a Liquibase-owned permission table, verified against code at startup

Jira: [TL-202](https://tama-nguyen.atlassian.net/browse/TL-202).

## Decision — owner, 2026-12-19

The `permission` table is the **source of truth for which permissions exist**. Rows are written only
by Liquibase changesets, like the role seeds. The code still declares the same codes in
`@PermissionCatalog` classes, because only code can enforce a permission (`@RequiresPermission`); a
row no code checks grants nothing. At startup a verifier compares the two and refuses to start when
they disagree in a way that is a bug.

This supersedes the 2026-12-18 registry-only revision (no table) and the original "sync from code"
draft. Nothing from either is kept beyond what is listed below.

Not adopted:

- Sync from code at setup: makes code the source again, which the owner rejected.
- A foreign key from `role_permission.permission`: ADR 0004. The application checks it instead.
- Name/description columns: labels belong to web i18n.
- `retired_at`: removing a permission is a changeset that deletes its `role_permission` rows, then
  its `permission` row. History lives in the changelog.

## Schema

New `trellis-app/src/main/resources/db/changelog/schema/identity/018-permission.sql`, changeset
`identity-018-permission`, included after `017` in `db.changelog-schema.yaml`:

```sql
CREATE TABLE permission (
  code       VARCHAR(150) PRIMARY KEY,   -- same width as role_permission.permission
  module     VARCHAR(60)  NOT NULL,
  created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
INSERT INTO permission (code, module) VALUES (...);  -- every code the catalogs declare today
```

Rollback: `DROP TABLE permission;`. The insert lists all 19 current codes with their module slug
(`platform`, `identity`, `learning-content`, `notification`). From now on a module
that adds a permission inserts its `permission` row in the same changeset that grants it to roles.
The new-module generator's `002-__SLUG__-roles.sql.tmpl` does that too.

DBML: add `Table permission` with a note (source file, "rows are written only by Liquibase,
verified against @PermissionCatalog at startup"); replace the "there is no permission table" sentence
in `role_permission` with "permission names a row of `permission`; checked by the application, no
FK (ADR 0004)".

## Startup verification

`PermissionCatalogVerifier` in `identity/infrastructure/security`, a `SmartInitializingSingleton`
beside `RolePermissionVerifier`, wired in `IdentityModule`. It reads `permission` once
(`PermissionRepository.findAll()`), compares it with `PermissionRegistry.modules()`, and:

| Mismatch | Result | Why |
| --- | --- | --- |
| Code declares a code that has no row | **fail startup** | a migration is missing; the admin screen would hide a live permission |
| Row and code disagree on `module` | **fail startup** | one of the two was edited by hand |
| Row exists that no catalog declares | warn | a rollback to an older build legitimately meets newer rows, and must not become an outage |
| Table not readable | skip (debug log) | setup mode runs before the schema exists; same rule as `RolePermissionVerifier` |

Every Spring test that boots on `PostgresTestcontainer` runs the migrations and this verifier, so a
missing changeset fails the build with no new test. The failure message lists every mismatched code,
from `IdentityMessages`.

`RolePermissionVerifier` stays as it is.

## API

`GET /api/permissions` reads from the table, not from the registry:

- `PermissionEntity` (`@Table(name = "permission")`) and `PermissionRepository` in
  `infrastructure/persistence/authorization`.
- One native query, ordered and counted in the database. System roles only (`tenant_id IS NULL`), as
  every other role query:

  ```sql
  SELECT p.code, p.module, COUNT(r.id) AS "roleCount"
    FROM permission p
    LEFT JOIN role_permission rp ON rp.permission = p.code
    LEFT JOIN role r ON r.id = rp.role_id AND r.tenant_id IS NULL
   GROUP BY p.code, p.module
   ORDER BY p.module, p.code
  ```

- `PermissionQueries.list()` returns `List<PermissionView>` through a package-private
  `PermissionEntityMapper` (or the projection directly); `countRolesByPermission()` on
  `RolePermissionRepository` and `PermissionMapper`'s registry merge are removed.
- `ListPermissionsUseCase` keeps `PlatformPermissions.ROLE_GRANTS_MANAGE`; its Javadoc says this is
  the role administrator's read.
- `PermissionView(code, module, roleCount)` unchanged on the wire.

## Kept from the current branch

`@PermissionCatalog(module = …)`, `<Module>.NAME` constants, `PermissionRegistry.modules()`, the
scanner's duplicate and slug checks, and the generator template. Clean-ups:

- `MAX_MODULE_LENGTH = 60`: comment that it matches `permission.module`.
- `moduleOf`: drop the unreachable `annotation == null` / `module == null` branch.
- Same-catalog duplicate gets its own message instead of naming one catalog twice.
- `@NotNull` on the primitive `roleCount`: keep only if removing it drops `roleCount` from the
  OpenAPI `required` list.

## Breaking change

`@PermissionCatalog` now requires `module`, and `PermissionRegistry`'s single method is `modules()`.
Add an entry to `docs/how/breaking-changes.md` for someone who does not read code; the commit carries `!`.

## Later, not here

The role-permission assignment use case (TL-128) must refuse a code with no `permission` row, with an
`IdentityErrors` code. Web admin UI, tenant permissions and grant expiry are out of scope.

## Done when

JDK 21: `./gradlew spotlessApply`, `:trellis-app:exportApiContracts`, contracts `generate.sh`, npm
`pnpm build`, then `./gradlew build` pass. On a fresh database `SELECT * FROM permission` lists all
19 codes; deleting one row and restarting fails startup naming it; inserting an unknown row only
warns. No new feature tests (T5). No AI attribution.

Assessment follow-up: the assessment PR (TL-177/TL-27) must give its catalog `module = AssessmentModule.NAME` and add a migration inserting `question-set:read` and `question-set:manage` into `permission`, else startup fails.
