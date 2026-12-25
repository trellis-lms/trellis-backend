# TL-190 — [R1] Teacher results: assignment results, release and aggregate flashcard stats

Jira: [TL-190](https://tama-nguyen.atlassian.net/browse/TL-190), with
[TL-31](https://tama-nguyen.atlassian.net/browse/TL-31) (the student's result and feedback). Status on
2026-12-25: backend hand scoring, release, voiding and gradebook and the flashcard figures of a class done; web of the figures open. Roadmap order 9 (`docs/tasks/TL-207/backend-integration-roadmap.md` §4.8).

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [results-plan.md](results-plan.md) | Implementation plan, 2026-12-25 | `trellis-assessment` features `grading`, `round` and new `gradebook`; changesets `assessment/009`; `trellis-identity` and `trellis-notification` `api`; `/api/exam-attempts`, `/api/exam-rounds/{id}/releases`, `/api/gradebook`; `trellis-learning-content` `/api/video-assignments/card-figures` (§8); web `studio/results`, round results, paper page | `feat(assessment): score papers by hand`, release and void, gradebook, `feat(video-lesson): flashcard figures of a class` |

Related: TL-30 (automatic scoring), TL-189 (rounds), TL-151 (score appeals, exam operations; backlog).
