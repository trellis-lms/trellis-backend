# TL-189 — [R1] Assign item sets to a class with a due date and take them in the assignment context

Jira: [TL-189](https://tama-nguyen.atlassian.net/browse/TL-189). Status: In Progress; backend (plan commits 1-4) done on
`feat/TL-189-rounds`, web (commit 5) not started. Roadmap order 6 (`docs/tasks/TL-207/backend-integration-roadmap.md` §4.4). Starts after
TL-184 + TL-187 merge; TL-29 + TL-178 (taking the exam) follow directly.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [rounds-plan.md](rounds-plan.md) | Implementation plan, 2026-12-24, from the roadmap, the web mock and `qa-test-cases/04-rounds-attempts`. Owner decisions of the same day in §10 | `trellis-assessment`, new feature `round`; changesets `assessment/004`, `005`; dependency on classroom and notification `api`; `/api/exam-rounds`, `/api/me/assignments`; `ROUND_OPENED` and `REMINDER` notices; web `studio/assessment-sessions`, `learn/assignments`, `MOCK_DOMAIN.ROUNDS` | `8b519c26`, `1104f6c4`, `1927f948`, `9daeb707`, and the follow-up for `closedAt`, a closing time on an open round and alias removal (this one) |

Related: TL-188 (`ClassRoster`, `ClassArchiveBlockers`), TL-29 + TL-178 (attempts), TL-30 + TL-179 (scoring),
TL-190 + TL-31 (release), TL-197 (videos join the to-do list), TL-213 (public link and guests).
