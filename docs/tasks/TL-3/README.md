# TL-3 — [EPIC-02] Course Authoring & Publishing

Jira: [TL-3](https://tama-nguyen.atlassian.net/browse/TL-3)

Observed 2026-12-02: Jira **To Do**. The owner requested a mock UI plan; this task folder is
**IMPLEMENTATION AUTHORIZED** by the owner on 2026-12-03 after Admin P5; no Jira status change. The plan cross-links related epics;
its storage owner does not transfer any story's business ownership.

| Document | Purpose and status | Affected areas | Relevant commits |
| --- | --- | --- | --- |
| [Instructor Portal mock UI](plan-instructor-mock-ui.md) | **Done (mock UI).** Original plan: 13 verified Jira tickets, source evidence, instructor/TA journeys and phases I0–I6; delivered in trellis-web | trellis-web Studio, course versions/prerequisites/outcomes, revisioned questions, cohort assignments, delegated submissions/manual grading, document approval, QTI/LTI previews, unpublish/access simulation; Astryx/Trellis tokens, mobile Menu, vi/en/zh; no backend or contract change | Evidence baseline backend `5bf7a12`, web `8692930`; no implementation commit |

Related plans: [Admin mock phases](../TL-124/plan-admin-mock-ui.md),
[AI/data UI extensions](../TL-124/plan-ai-data-mock-ui.md).
The owner authorized phased mock implementation and passing phase commits/pushes. Runtime integration, issue creation and Jira writes remain outside this scope.

Sequence: finish Admin P5 → Instructor I0–I6. Admin P6 is deferred.

**2026-12-22 — historical.** The instructor mock plan above is delivered and superseded by the web
TL-203 plan: courses, course assignments and course exams are retired there (D1); teaching is classes,
exams, rounds and video lessons. Backend work follows the
[integration roadmap](../TL-207/backend-integration-roadmap.md). The `course` module stays as it is.
