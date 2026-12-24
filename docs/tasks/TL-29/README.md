# TL-29 — [UC-017] Start quiz attempt

Jira: [TL-29](https://tama-nguyen.atlassian.net/browse/TL-29). Status on 2026-12-24: backend (plan §8 commits 1-3)
implemented on branch `feat/TL-29-attempts`, not merged; the web (commit 4) is open. Roadmap order 6, after TL-189 (`docs/tasks/TL-207/backend-integration-roadmap.md` §4.5).
Also covers TL-178 (who may read a paper), shrunk by the roadmap to the read decision.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [attempts-plan.md](attempts-plan.md) | Implementation plan, 2026-12-24 | `trellis-assessment`, new feature `attempt`; changesets `assessment/006`, `007`; tables `exam_attempt`, `exam_attempt_answer`, `exam_attempt_event`; `/api/me/assignments/{id}/attempts`, `/api/me/attempts`; `CloseRoundUseCase`, `StudentRounds`, `ParticipantCounts`; `contracts/testdata/attempt-order.json`; web `learn/assignments/[roundId]/take` | `634e6472` start and resume, `70d6b9de` answers and hand-in, then leaves |

Related: TL-189 (rounds), TL-30 + TL-179 (scoring, late, practice release), TL-190 + TL-31 (release, teacher
papers), TL-213 (guests), TL-166 (attempts and sign-in sessions).
