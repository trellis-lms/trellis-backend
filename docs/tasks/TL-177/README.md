# TL-177 — [R1] ADR and module skeleton for trellis-assessment (item sets, attempts, grading)

Jira: [TL-177](https://tama-nguyen.atlassian.net/browse/TL-177), epic TL-173. Blocks every item-set
story (TL-27 next). Status observed 2026-12-16: implemented locally on `feat/TL-177-assessment-module`,
not pushed; no Jira write made.

| Document or area | Purpose/status | Impact | Relevant commits |
| --- | --- | --- | --- |
| [ADR 0015](../../adr/0015-assessment-module.md) | Accepted: `trellis-assessment` is its own module; answers the five T26 questions | module map, learning-content to assessment `api/` direction, `video_practice_answer` stays in learning-content | `docs(adr): record the assessment module boundary` |
| `trellis-assessment/` skeleton | `AssessmentModule`, `AssessmentMessages`, empty `AssessmentPermissions`, `AssessmentScopes` | settings, `trellis-app` dependency, auto-configuration imports | `feat(assessment): add the assessment module skeleton and grant scope types` |
| Grant scope types `class`, `item-set` | Registered through `GrantResourceLookup` beans in `trellis-app`; no resource exists, so grants answer 404; unknown types still 400 | identity grants, `RoleGrantTargetValidationTest` | same feature commit |
| Liquibase | Comment-only assessment section in `db.changelog-schema.yaml`; no changeset, no table, no DBML change | `db/changelog` | same feature commit |
| [Module map](../../architecture/backend.md#13-module-map), [AGENTS.md](../../../AGENTS.md) | Row and diagram node added | docs | same feature commit |

Not done here: permissions, tables, endpoints, the `class` owner module. `docs/guide/rename-module.md`
lists no modules, so it is unchanged.
