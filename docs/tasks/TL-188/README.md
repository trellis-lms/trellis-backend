# TL-188 — [R1] Classes: create a class, join with a code, roster

Jira: [TL-188](https://tama-nguyen.atlassian.net/browse/TL-188). Status: In Progress, 2026-12-23.
Repository: trellis-backend branch `feat/TL-188-classes`, trellis-web branch
`feat/TL-188-classes-web`. Planned against backend `origin/main` `fcbce90` and web `origin/main`
`4e3af83`; built on top of the TL-207 caption-sources work (`UserDisplayNames`, the shared test
context).

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [classes-plan.md](classes-plan.md) | Implementation plan, 2026-12-23, written from the roadmap, the web mock and `qa-test-cases/02-classes-members.xlsx`; corrected the same day (uses the existing inbox event, lock order, concurrent codes, rate limits). All questions in §9 are decided | new module `trellis-classroom` (ADR 0020); changesets `classroom/001`, `002`, `003` (existing teachers keep `instructor`), dev `003-dev-teacher`; `class` grant scope (`trellis-app` authorization); `ClassRoster` api; `STUDENT_JOINED` through `notification.inbox-delivery.requested`; `config/rate-limit.yml`; `/api/classes`, `/api/class-invites`, `/api/me/classes`; OpenAPI; web `studio/groups`, `learner/classes` | backend: classes (commit 1), invites and rosters (commit 2), join notice and roster api (commit 3) on `feat/TL-188-classes` |

Related: TL-177 (assessment module, no `class` scope by design), TL-189 (assigning exams), TL-197
(video lessons), TL-190 (figures), TL-182 and TL-216 (home pages), TL-147 (workspaces, backlog).
