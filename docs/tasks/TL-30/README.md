# TL-30 — [UC-018] Submit quiz and grade safely

Jira: [TL-30](https://tama-nguyen.atlassian.net/browse/TL-30), with
[TL-179](https://tama-nguyen.atlassian.net/browse/TL-179) (results at once). Status on 2026-12-24: backend in progress. Roadmap order 7 (`docs/tasks/TL-207/backend-integration-roadmap.md` §4.6). Built on
TL-29's branch until that is merged.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [scoring-plan.md](scoring-plan.md) | Implementation plan, 2026-12-24 | `trellis-assessment`, new feature `grading`; changeset `assessment/008`; tables `exam_grade`, `exam_grade_item`, `exam_release`; `AttemptSettling`, `RoundNotices`, `StudentRounds`; `GET /api/me/attempts/{id}/result`; `contracts/testdata/short-answer.json`; web `learn/results/[attemptId]` | — |

Related: TL-29 (attempts), TL-190 + TL-31 (grading by hand, release, results), TL-218 (review games),
TL-185 (mistakes notebook, after Release 1).
