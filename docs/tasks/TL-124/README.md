# TL-124 — [EPIC-10] Admin Control Center & AI/Data Governance

Jira: [TL-124](https://tama-nguyen.atlassian.net/browse/TL-124)

Observed 2026-12-01: Jira epic and TL-125–TL-138 were **To Do**. TL-131 was re-read on
2026-12-02 and remains **To Do**. The owner authorized P1, P2 and P3 mock UI and commits after
passing verification. P1 is `51f49b0`; the owner committed P2 as `a656dcf` in `trellis-web` on
`feat/TL-124-admin-access-mock`. P3 and the owner-requested business-oriented UX review passed FE verification and were committed as `8692930`.
Runtime functionality remains separate; no Jira status change or API implementation is implied.

The original planning baseline was backend `5bf7a12`, web `a6771e3`. Backend planning files remain
in this task folder; code and per-phase evidence live in the FE task index linked below. The existing
identity/access runtime plan still owns runtime transport and policy decisions.

## Impact index

| Document | Purpose and status | Affected areas | Relevant commits |
| --- | --- | --- | --- |
| [Admin users, instructor grants and WebSocket notifications](plan-admin-instructor-realtime.md) | Owner-requested journeys and phased acceptance; transport/session decisions pending | identity account creation/invitation, current-user roles, platform role grants, audit/outbox, private WebSocket delivery, Next.js BFF/gateway, admin UI, course-create policy | Baselines: backend `8781af1`, web `9361ac9`, AI `51cf947`; planning branch above |
| [Full admin mock UI plan](plan-admin-mock-ui.md) | **P0-P5 done; P6 deferred.** Current mock UI plan for all 14 stories; Design System, screen/route coverage, fixture scenarios, seven phases and review gates; complements the runtime plan above | trellis-web AdminShell, admin preview routes, user/session/access UI, governance, audit/privacy, operations, AI usage/runs/evaluations, question review, datasets/lineage, analytics, settings/announcements; Astryx/Trellis tokens, i18n; no contract change | Inspected backend `5bf7a12`, web `a6771e3`; P1 `51f49b0`; P2 `a656dcf`; P3 `8692930` |
| [AI & Data Engineering mock UI extensions](plan-ai-data-mock-ui.md) | Proposed supplementary plan; reuses P3/P4/P5/P6, adds specialist trace/index/ingestion views and evaluation profiles; TL-139 collector UI deferred | trellis-web adminOperations/adminAi, source/license/lineage fixtures, diagnostics, AI/search/RAG/retrieval/FSRS evaluation, scoped access, Astryx, vi/en/zh; no runtime or contract change | Inspected backend `5bf7a12`, web `8692930`; P4 worktree observed uncommitted |

Related execution owners: TL-125 (admin access), TL-127 (users), TL-128 (grants); the course draft
handoff is TL-16. The broader epic retains its existing operations/AI-governance boundaries.

Mock UI coverage additionally includes TL-126 and TL-129–TL-138. Mock completion is tracked separately
from delivered business functionality; full Jira acceptance still requires the owning APIs,
authorization, audit and other runtime prerequisites. No earlier document is superseded.

Execution and UX evidence: [FE phase index](../../../../trellis-web/docs/tasks/TL-124/README.md),
[content audit](../../../../trellis-web/docs/tasks/TL-124/review-admin-product-language.md),
[reusable content guideline](../../../../trellis-web/docs/guide/admin-ui-content.md).
The business-first UX requirement applies to all remaining mock phases. No earlier runtime plan
is superseded, and no Jira write is authorized by these document updates.

Related owner-requested plans: [Instructor Portal](../TL-3/README.md), [Learner Portal](../TL-9/README.md). Each remains plan only, outside the currently authorized Admin P4/P5 implementation.

Owner amendment 2026-12-02: P4 passed/pushed in `trellis-web` at `d1f5c1c`.
Build [human messaging](../TL-9/plan-messaging-mock-ui.md) immediately next; resume P5 afterward.

Sequence checkpoint: Chat C0–C3 passed and pushed as `9b038d1` on `feat/TL-9-messaging-mock`.
P5 resumes from that source checkpoint on `feat/TL-124-admin-content-mock`.

Owner amendment 2026-12-03: P5 passed and pushed as `166abcc` on `feat/TL-124-admin-content-mock`.
Admin P6 is deferred, not complete. Instructor I0–I6 is authorized immediately after P5.
See [P5 verification](../../../../trellis-web/docs/tasks/TL-124/verification-admin-content-mock.md).
