# TL-27 — [UC-015] Create revisioned question bank

Jira: [TL-27](https://tama-nguyen.atlassian.net/browse/TL-27), epic TL-173. Backend part only, as
rescoped for Release 1: the item set and the item model of `trellis-assessment`, draft state only.
Status observed 2026-12-16: implemented locally on `feat/TL-27-item-set-model`, not pushed; no Jira
write made.

**Branch is stacked on `feat/TL-177-assessment-module` (PR #21, not merged).** After PR #21 merges,
rebase this branch onto `main` before opening its own PR.

| Document or area | Purpose/status | Impact | Relevant commits |
| --- | --- | --- | --- |
| `trellis-assessment` item sets | Create, update, delete, list mine, get with items; owner-only (404 for anyone else); versioned with `If-Match`, audited | `/api/item-sets`, `item-set:read`, `item-set:manage`, `SecurityAction.ITEM_SET_ACCESS` | `feat(assessment): add item sets with draft items of six types` |
| Items | Six types (single/multiple choice, true/false, short answer, cloze, pair); stable ids; add, update, delete, reorder in one statement; answer key kept in a separate view and column | tables `item_set`, `item_set_item`; `ItemView` (learner-safe) vs `ItemWithAnswerKeyView` (owner) | same commit |
| Liquibase `assessment/001`, `002` | Tables and indexes; `item-set:*` permissions seeded to `learner` (every native account has it, with `instructor`) | `db.changelog-schema.yaml`, `docs/architecture/database.dbml` | same commit |
| `ItemSetGrantResourceLookup` | Now checks the set exists (as `CourseGrantResourceLookup`); `class` scope still finds nothing | `RoleGrantTargetValidationTest` | same commit |
| Contracts | OpenAPI, npm and Python packages regenerated | `contracts/` | same commit |
| trellis-web | **Pending**: the item-set UI is a separate step | web | none yet |

Not done here: versions and publishing (TL-28), sharing (TL-178), GraphQL, learner reads of items.
A stale `If-Match` answers 412 like the other modules; 409 is a concurrent writer.
