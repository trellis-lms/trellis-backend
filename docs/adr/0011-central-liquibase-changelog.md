# 0011. Keep every Liquibase changeset in trellis-app

- Status: accepted
- Date: 2026-12-13
- Amends: [0010](0010-pre-deployment-changelog-baseline.md) (where changesets live; its conventions stay)

## Context

Each module shipped its own changesets under `<module>/src/main/resources/db/changelog/<module>/`,
while the masters that order them (`db.changelog-{schema,dev,test,prod}.yaml`) lived in `trellis-app`.
Trellis is a modular monolith: one deployable, one database, one Liquibase run. No module migrates a
database on its own, so module-owned changesets bought nothing, and cost a lot:

- the order of migrations was in `trellis-app`, the files in five other modules, so reading the
  schema or reviewing a database change meant opening six modules;
- dev-only seed data was scattered across `<module>/dev/` folders;
- a changeset could be added in a module and forgotten in the master, and only a test run noticed.

A copy of the schema per environment (one folder per DEV/SIT/PRD, each with its own SQL) was
considered and rejected: the copies drift, so a schema tested in one environment proves nothing
about another. Environments must differ only in data.

The schema has never been deployed (ADR 0010), so files can still move and be renamed.

## Decision

Every changeset lives in `trellis-app/src/main/resources/db/changelog/`; no other module has a
`db/changelog` folder.

```text
db/changelog/
  db.changelog-schema.yaml   order of schema/ - shared by every environment
  db.changelog-dev.yaml      schema + data/dev
  db.changelog-test.yaml     schema only
  db.changelog-prod.yaml     schema (+ data/prod when one is needed)
  schema/
    platform/aop/  platform/security/  platform/events/
    identity/  notification/  learning-content/
  data/
    dev/                     seed users and sample rows, never deployed
```

- **One schema for every environment.** Schema files are never copied per environment. A schema
  change reaches an environment when a build containing it is deployed there; the release pipeline,
  not a folder, decides when.
- **Environment differences are data**, in `data/<env>/`, included only by that environment's master.
  A changeset that must run only in some environments may instead carry a Liquibase `context`; prefer
  a `data/<env>/` file.
- Folders under `schema/` are named after the owning module, so ownership stays visible; the entity
  for each table still lives in its owning module (ADR 0004).
- Ids follow ADR 0010 (`<module>-<NNN>-<name>`); dev data files are `data/dev/NNN-<name>.sql` with ids
  `dev-NNN-<name>`.
- ADR 0010's conventions stand: one changeset per file, author, `--comment`, working `--rollback`,
  final-shape tables, frozen once deployed.

## Consequences

- One folder shows the whole database and its order; a database change is always a diff under
  `trellis-app/src/main/resources/db/`.
- Adding a module also edits `trellis-app` (its schema folder and the master); `new-module.sh`
  generates there.
- Splitting a module into its own service later means moving its `schema/<module>/` folder out with it.
- Module tests that need the schema run through `trellis-app`'s changelog (they already use the
  shared test master).
- Local databases built before this change fail validation (changeset paths changed) and must be
  recreated, as for ADR 0010.

## Migration plan (pre-deployment, one PR)

1. `git mv` every module changeset to `trellis-app/src/main/resources/db/changelog/schema/<module>/…`
   (platform keeps `platform/aop|security|events`); dev seeds to `data/dev/001-dev-users.sql` and
   `data/dev/002-transcript-worker-user.sql` with ids `dev-001-…`, `dev-002-…`. Delete the empty
   module `db/` folders. SQL bodies do not change.
2. Rewrite the four masters' include paths; keep the order and section comments.
3. `PersistenceGuardrailTest`: keep scanning the changelog for tables; add a rule that no module
   other than `trellis-app` has `src/main/resources/db/changelog`.
4. `new-module.sh` (`generator.py`, `wiring.py`, templates): write the module's changesets under
   `trellis-app/…/schema/<slug>/` and wire the master as today.
5. Docs: AGENTS.md ("A migration", module map), `docs/guide/new-module.md`,
   `docs/guide/rename-module.md`, `docs/guide/running.md`, module READMEs, `.agent-skills/new-module`,
   `.agent-skills/review/standards/java.md`, ADR 0010 (pointer to this ADR), and an entry in
   `docs/how/breaking-changes.md` (recreate local DB).
6. Verify: `./gradlew spotlessApply`, `./gradlew build`; reset the local `trellis` DB and run the setup
   job; `new-module.sh` dry run.
