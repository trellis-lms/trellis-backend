# TL-218 — [BE] Review games from a student's released exam papers

Jira: TL-218. Observed 2026-12-27, in progress.

| Document | Purpose / status | Affected | Commits |
| --- | --- | --- | --- |
| This index | Current | table `review_game_best`, index `ix_mistake_paper_learner`; `/api/me/review-games`; permission `review-game:use` | the branch commit |

## Decisions

- What a game may show is read through `MistakeSql.SEEN`, the notebook's view of `mistake_paper` and
  `mistake_event`; `ResultDisclosure` stays the only statement of the rule.
- One deck per round: the newest hand-in that still shows a question. Matching, ordering and essay
  questions are never asked; a multiple-answer question is a flip card only.
- Only the best race score per learner and round is kept. It is a game score, not a mark: the
  browser counts it and the server only bounds it (0 to 3000, steps of 10).
- A partial deck says so without counting what it withholds.
