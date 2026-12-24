# TL-29 — [UC-017] Start quiz attempt

Jira: [TL-29](https://tama-nguyen.atlassian.net/browse/TL-29). Status on 2026-12-24: To Do; plan written, branch
`feat/TL-29-attempts`. Roadmap order 6, after TL-189 (`docs/tasks/TL-207/backend-integration-roadmap.md` §4.5).
Also covers TL-178 (who may read a paper), shrunk by the roadmap to the read decision.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [attempts-plan.md](attempts-plan.md) | Implementation plan, 2026-12-24 | `trellis-assessment`, new feature `attempt`; changesets `assessment/006`, `007`; tables `exam_attempt`, `exam_attempt_answer`, `exam_attempt_event`; `/api/me/assignments/{id}/attempts`, `/api/me/attempts`; `CloseRoundUseCase`, `StudentRounds`, `ParticipantCounts`; `contracts/testdata/attempt-order.json`; web `learn/assignments/[roundId]/take` | — |

Related: TL-189 (rounds), TL-30 + TL-179 (scoring, late, practice release), TL-190 + TL-31 (release, teacher
papers), TL-213 (guests), TL-166 (attempts and sign-in sessions).
