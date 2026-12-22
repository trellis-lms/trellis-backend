# TL-9 — [EPIC-08] Practice, Personalization & Analytics

Jira: [TL-9](https://tama-nguyen.atlassian.net/browse/TL-9)

Observed 2026-12-02: Jira **To Do**. The owner requested a mock UI plan; this task folder is
**Learner plan only**, with a separately authorized Chat implementation after Admin P4; no Jira status change. The plan cross-links related epics;
its storage owner does not transfer any story's business ownership.

| Document | Purpose and status | Affected areas | Relevant commits |
| --- | --- | --- | --- |
| [Learner Portal mock UI](plan-learner-mock-ui.md) | **Done (mock UI).** Original plan: 10 verified learner stories, source evidence and phases L0–L5; delivered in trellis-web | trellis-web learner/shell, tutor, library, review, personalization, pronunciation and privacy fixtures; isolated learner preview routes; Astryx/Trellis tokens, mobile Menu, vi/en/zh; no backend or contract change | Evidence baseline backend `5bf7a12`, web `8692930`; no implementation commit |
| [Human messaging rebuild](plan-messaging-mock-ui.md) | **Done (mock UI).** Owner amendment: implement immediately after Admin P4, before P5; distinct from AI Tutor | trellis-web messaging fixtures, learn/messages, media assets, Astryx Chat and vi/en/zh; no runtime contracts | Web baseline `d1f5c1c`; Chat C0–C3 passed and pushed: `9b038d1` |

Related plans: [Admin mock phases](../TL-124/plan-admin-mock-ui.md),
[AI/data UI extensions](../TL-124/plan-ai-data-mock-ui.md).
No runtime integration, issue creation or Jira write is implied. The owner separately authorized Chat implementation, commit and push.

Owner sequence: Admin P4 `d1f5c1c` → Chat C0–C3 → Admin P5. General Learner L0–L5 remains plan only.

**2026-12-22 — historical.** Both mock plans above are delivered and no longer describe the product:
the web TL-203 plan retired courses (D1) and the student extras (D3), and messaging is hidden until
after go-live. Backend work for the learner screens follows the
[integration roadmap](../TL-207/backend-integration-roadmap.md).
