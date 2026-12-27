# TL-184 — [R1] Review today: due cards and recent mistakes in one 5-10 minute session

Jira: [TL-184](https://tama-nguyen.atlassian.net/browse/TL-184), together with
[TL-187](https://tama-nguyen.atlassian.net/browse/TL-187) ([R1] Light progress: streak, cards learned and
daily minutes goal). Status: To Do; plan written and accepted 2026-12-24, in progress on branch
`feat/TL-184-streak`, stacked on `feat/TL-50-review` until that merges. Roadmap order 5
(`docs/tasks/TL-207/backend-integration-roadmap.md` §4.3). Merges after TL-50 + TL-51.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [streak-plan.md](streak-plan.md) | Implementation plan, 2026-12-24, read from the TL-50 branch. Owner decisions of the same day in §8 | `trellis-learning-content` (review overview, practice answers); changeset `learning-content/014`; `/api/review/progress`, `/api/review/days`; web `learn/review` home and session end | this branch |

Related: TL-50 + TL-51 (`StudyDay`, `review_log`), TL-160 (the midnight study date this replaces),
TL-182 (student home), TL-185 (mistakes notebook), TL-217 (own sets join the streak).

2026-12-27: the learner's zone is now resolved in one place (`VideoLearner.zone()` / `studyDayAt`, fallback `UTC`)
and the SQL takes the 04:00 boundary from `StudyDay` through `StudyDaySql`. No contract or schema change. The
web now adopts the browser's zone on every signed-in screen, not only under video study.
