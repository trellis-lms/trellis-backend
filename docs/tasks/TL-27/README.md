# TL-27 — [UC-015] Create revisioned question bank

Jira: [TL-27](https://tama-nguyen.atlassian.net/browse/TL-27), To Do on 2026-12-23. Planned together
with [TL-28](https://tama-nguyen.atlassian.net/browse/TL-28) ([UC-016] Author and publish quiz
version) and [TL-212](https://tama-nguyen.atlassian.net/browse/TL-212) ([BE] Exams owned by the
teacher with no class needed; copy questions between exams), both To Do. Step 2A of the
[backend roadmap](../TL-207/backend-integration-roadmap.md). Base: PR 27
(`feat/TL-209-notification-inbox`, `d7881fa`).

| Document | Purpose/status | Affected areas | Commits |
| --- | --- | --- | --- |
| [Question bank and exam plan](question-bank-and-exam-plan.md) | Approved 2026-12-23; implemented on `feat/TL-27-question-bank-exams`, not pushed or merged | `trellis-assessment`; tables `question_bank`, `question*`, `question_set*`; `/api/question-banks`, `/api/questions`, `/api/question-sets`; `question-set:*`; Liquibase `assessment/001`–`003`; contracts | `feat(assessment): add question banks and revisioned questions`, `feat(assessment): add exams saved as immutable revisions`, `feat(assessment): copy questions between exams`, `feat(assessment): list the saved versions of a question`, `feat(assessment): encrypt stored answer keys` |

Superseded by this plan (neither is on the base branch): the item-set model on
`feat/TL-27-item-set-model` (`011b744`), its unpushed local squash `d07b2a8`, and the TL-201 builder
plan inside that squash (its phases 2 and 4, images and practice, stay later work).
