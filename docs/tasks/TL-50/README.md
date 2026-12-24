# TL-50 — [UC-038] Save vocabulary and grammar for review

Jira: [TL-50](https://tama-nguyen.atlassian.net/browse/TL-50), together with
[TL-51](https://tama-nguyen.atlassian.net/browse/TL-51) ([UC-039] Review flashcards and reschedule).
Status: In Progress in Jira (both tickets); plan written and accepted 2026-12-24 (all five §13
answers: yes), built, tested in the browser and reviewed 2026-12-24. Roadmap order 4
(`docs/tasks/TL-207/backend-integration-roadmap.md` §4.2). Planned against backend `origin/main`
`b199a785` and web `origin/main` `85bc2a1`.

Branches: trellis-backend `feat/TL-50-review`; trellis-web `feat/TL-50-review-web`, built alongside and
pinned to the backend branch tip until it merges; trellis-ai `feat/TL-50-sdk`, the regenerated client.

Where the build differs from the plan: the card totals also count often-forgotten cards (`forgetful`)
for the word list's tile; a card's history leaves out answers taken back; review controller methods
have unique names, because springdoc derives operation ids from them; the live session links only to
the learner's own videos and shows no practice history on sentence cards yet.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [review-plan.md](review-plan.md) | Implementation plan, 2026-12-24. Written from the roadmap, Jira TL-50/51, the web mock (`entities/learning/review`, `videoPractice`, `features/learning/learner/review`) and `qa-test-cases/07-review-streak`. Five owner questions in §13, all accepted | `trellis-learning-content`, new feature `review` (ADR 0022, FSRS port); changesets `learning-content/011` (cards, sources, log), `012` (drop `video_learner` limits, add sentence card settings), `013` (practice answer outcome); dev `004-dev-review-cards`; `contracts/testdata/fsrs-6.json`; `/api/review/*`; changed `/api/video-study/me[/settings]` (breaking) and `/api/video-practice/answers` (additive); `docs/how/breaking-changes.md`; `NOTICE.txt`; web `learn/review/*`, own video player and practice tab, `MOCK_DOMAIN.REVIEW` | backend `feat/TL-50-review`: FSRS review, saved cards, sentence cards from practice (3 commits on `aec94444`); web `feat/TL-50-review-web`: review on the backend, saving from a video (2 commits); trellis-ai `feat/TL-50-sdk`: regenerated client (1 commit). Commit SHAs are in the Jira handoff comment, since history is squashed before merge |

Left out of the web for now: burying, suspending and deleting a card from inside a session (the card
page and the word list have them). Not tested: shadowing, which needs a microphone.

Related: TL-201 (comes before), TL-184 + TL-187 (next: review home figures, streak, the 04:00 study day
for TL-160 — they reuse this plan's `StudyDay`), TL-197 (lesson decks and lesson word saves), TL-217
(own sets), TL-218 (review games), TL-219 (automatic topics), TL-52 (SM-2/FSRS comparison, superseded by
the roadmap's FSRS choice).
