# TL-177 — [R1] ADR and module skeleton for trellis-assessment (question sets, attempts, grading)

Jira: [TL-177](https://tama-nguyen.atlassian.net/browse/TL-177), epic TL-173. Blocks every
question-set story (TL-27 next). Status observed 2026-12-22: Jira In Progress; in pull request 21 on
`feat/TL-177-assessment-module`, with `main` merged in. The Jira title still uses the wording from
before the rename to `Question`/`QuestionSet`; the heading above follows the new names.

| Document or area | Purpose/status | Impact | Relevant commits |
| --- | --- | --- | --- |
| [ADR 0015](../../adr/0015-assessment-module.md) | Accepted: `trellis-assessment` is its own module; answers the five T26 questions | module map, learning-content to assessment `api/` direction, `video_practice_answer` stays in learning-content | `7eb9954`, then the `refactor(assessment)` commit |
| `trellis-assessment/` skeleton | `AssessmentModule`, `AssessmentMessages`, empty `AssessmentPermissions`, `AssessmentScopes` | settings, `trellis-app` dependency, auto-configuration imports | `7eb9954`, `9c8fde0`, `refactor(assessment)` |
| Grant scope type `question-set` | Registered through a `GrantResourceLookup` bean in `trellis-app`; no resource exists, so grants answer 404; unknown types still 400 | identity grants, `RoleGrantTargetValidationTest` | `7eb9954`, `refactor(assessment)` |
| Liquibase | Comment-only assessment section in `db.changelog-schema.yaml`; no changeset, no table, no permission row, no DBML change | `db/changelog` | `7eb9954`, `9c8fde0` |
| [Module map](../../architecture/backend.md#13-module-map), [AGENTS.md](../../../AGENTS.md) | Row and diagram node added | docs | `7eb9954`, `refactor(assessment)` |
| [Integration roadmap](../TL-207/backend-integration-roadmap.md) section 3 | Source of the changes made to the pull request before merge | order of the assessment tickets | `refactor(assessment)` |

Differences from the Jira acceptance criteria: the `class` scope is not registered here; TL-188 adds
it with the module that owns classes.

Permissions: none yet. The roadmap row that keeps `question-set:*` on `learner` is superseded by the
owner decision of 2026-12-22 (web plan review, decision 5): authoring permissions go to `instructor`
only, and a student's own practice sets get a separate, owner-scoped permission. The changeset that
first grants one also inserts its `permission` row.

Not done here: permissions, tables, endpoints, the `class` scope. `docs/guide/rename-module.md`
lists no modules, so it is unchanged.
