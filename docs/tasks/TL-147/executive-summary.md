# Unified learning and teaching account — executive summary

Audit date: 2026-12-05. Owner: [TL-147](https://tama-nguyen.atlassian.net/browse/TL-147),
observed **To Do**. This is a new companion to
[report 13](13-unified-learning-teaching-account-audit.md); earlier reports were
not available. The [task index](README.md) records source commits and document status.

**The product decision fits TL-147 and the current identity foundations. It is not
implemented end to end.** One active eligible account should support Learning and
Teaching as UI contexts, with personal teaching available without administrator
approval. Institutional delegation, public publication, administration and minor
eligibility retain their separate policies. There is no VIP/paid-access requirement.

Registration already avoids a permanent Student/Teacher choice. The actor model
supports multiple roles and scoped grants; existing area links keep the same login.
However, backend course creation requires global `course:manage`, which the default
learner lacks. Giving that permission to every account would expand unrelated
management access. Self-service creation needs server-derived ownership and narrow
authority within the canonical personal context. Evidence: E01–E10, E20 in report 13.

The main gaps are:

- **Personal teaching lifecycle:** durable organization/cohort membership, private
  classes and invitation acceptance are not implemented in the inspected backend.
  Frontend fixture types and `role.tenant_id` are reusable vocabulary, not completed
  membership. Evaluate the smallest extension before introducing Workspace entities
  or modules. E11–E16, E40, E46.
- **Unified UX:** account-menu switching, mobile switching, personal first-use
  onboarding and retained cross-area data are missing. Studio and Student previews
  initialize separate in-memory fixture models. Existing bank, grading and progress
  screens need actual personal context/ownership; educator variants are incomplete.
  E25–E36, E43–E47.
- **Revocation and secrecy:** exact grants do not provide parent-membership
  inheritance. Independent token permissions survive DB grant revocation. Active
  exam keys, candidate/author conflicts, account suspension, OIDC parity and
  teaching-only restrictions need explicit authoritative policies across APIs/jobs.
  E13–E14, E19–E23, E35–E36.
- **Eligibility and AI:** minor/guardian safeguards require owner decisions before
  real rollout. Generic RAG and the sample worker are not scoped product services;
  future retrieval/jobs must honor current resource and exam restrictions.
  E48–E52, E57; SRS v4 BR-IAL-04.

Extend TL-147 rather than create another authorization system. Reconcile TL-16/TL-70
creation policy, retain TL-37 institutional administration, and clarify that
TL-127/TL-128 admin provisioning is optional institutional access rather than a
universal personal-teaching prerequisite. Keep variant generation in TL-150 and
guided homework in TL-153. The current SRS v4 already links FR-IAL-001 to TL-147;
it needs the explicit universal active-eligible personal-access acceptance criteria.
The full reconciliation includes TL-2, TL-14, TL-38, TL-112–118 and TL-125–129.

Recommended order: agree on eligibility, personal creation, context ownership,
revocation and exam disclosure rules; complete a unified mock lifecycle with the
same identity and consistent instructor/learner components; implement the canonical
backend lifecycle and additive contracts through existing infrastructure; validate
scenarios A–H across direct APIs, UI and applicable workers before real rollout.
These are recommendations, not an implementation or release approval.

Verification was deliberately limited: **6 existing identity unit tests passed**.
Existing integration assertions were inspected, not rerun; desktop/mobile were
reviewed from source with no new browser pass. No A–H scenario is claimed as a
successful end-to-end test. Only this audit package was written; application code,
schemas, generated contracts, Jira and Confluence remain unchanged. No audit commit
or push was made.
