# TL-147 — [IAL-001] Workspace-scoped membership and private tutoring classes

Jira: [TL-147](https://tama-nguyen.atlassian.net/browse/TL-147). Observed Jira status:
**To Do**, read 2026-12-05. Repository status: **unified-account audit complete;
personal teaching lifecycle not implemented**. Jira and Confluence remain unchanged.

The owner requested an audit of one account supporting both learning and personal
teaching, with no administrator approval for an active eligible user's private
teaching activities. This package records findings and recommendations only.
It does not authorize application, schema or contract changes.

Reports 01–12 and an earlier matrix/summary/handoff were not available. The owner
authorized creating the package in this session. Report 13 retains the explicitly
requested filename; the companion documents are new, not updates to unseen reports.

| Document                                                               | Purpose and status                                                                                        | Affected areas                                                                                                                                              | Relevant source commits                                                                                                                           |
| ---------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------- |
| [Unified account audit](13-unified-learning-teaching-account-audit.md) | Current audit; twelve requested sections, scenarios A–H, 60 source references and Jira/SRS reconciliation | Backend identity, platform authorization, course authoring; web authentication, Learning/Studio/Admin mocks; AI retrieval/SDK/workers; future API contracts | Backend `5bf7a12407a5baaba6e9456accb4e4f789836b02`; web `3dfabeeb240af6fbce1bfc7ec17dff6ee57e9009`; AI `8646ea354589aaad0904f6e6ea96c05b2b004f07` |
| [Traceability matrix](traceability-matrix.md)                          | Current requirement-to-evidence, gap, Jira owner and verification mapping                                 | Same areas; distinguishes fixture behavior from runtime authorization                                                                                       | Same three inspected commits; no implementation commit for this audit                                                                             |
| [Executive summary](executive-summary.md)                              | Current decision, main gaps and recommended order                                                         | Product, security, identity, UX and delivery boundaries                                                                                                     | Same three inspected commits                                                                                                                      |
| [ChatGPT review handoff](chatgpt-review-handoff.md)                    | Current review scope, evidence limits and unresolved decisions                                            | Independent review across all three repositories                                                                                                            | Same three inspected commits                                                                                                                      |

No document is superseded in this package. There is no implementation plan here.
Future implementation planning must reconcile TL-147 and the linked ticket owners
before changing the domain model, persistence or public contracts.

Verification: six existing identity unit tests passed. Integration-test assertions
were inspected but not rerun; no new browser or scenario A–H end-to-end pass is
claimed. All application source, schemas and generated contracts were left intact.
The audit files are uncommitted; no new branch, push or external update was made.

**2026-12-13 — changelog consolidated (ADR 0010):** evidence rows E05, E06, E12 and E57 cite changeset files that were consolidated into one pre-deployment baseline per module: now `platform/security/004-platform-roles.sql`, `learning-content/005-learning-content-roles.sql`, `platform/security/001-role.sql` + `002-role-grant.sql`, and `identity/001-user.sql`. The audited content is unchanged.

**2026-12-22 — classes settled by the mock.** The approved web mock (TL-203 C1, D8) makes a private
class owned by its teacher, joined with a single-use invite code, with no workspace and no admin
approval. That is the scope of TL-188 in the
[integration roadmap](../TL-207/backend-integration-roadmap.md); workspace-scoped membership stays
outside it. The audit documents above are unchanged.
