# ChatGPT review handoff — unified learning and teaching account

Prepared 2026-12-05 for independent review of an **audit-only** package owned by
[TL-147](https://tama-nguyen.atlassian.net/browse/TL-147), observed **To Do**.
Reports 01–12 and earlier companion documents were not available. The owner
authorized creating these documents in this session. This handoff does not grant
permission to implement changes or write to Jira/Confluence.

## Read order and baseline

Read the [executive summary](executive-summary.md),
[audit](13-unified-learning-teaching-account-audit.md), then
[traceability matrix](traceability-matrix.md). The [README](README.md) is the impact
index. Report section 12 binds E01–E60 to repository paths and line ranges; section
11 records exact Jira titles/statuses and proposed reconciliation J01–J22.

| Source          | Inspected revision                                                                                                                 |
| --------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| trellis-backend | `5bf7a12407a5baaba6e9456accb4e4f789836b02`                                                                                         |
| trellis-web     | `3dfabeeb240af6fbce1bfc7ec17dff6ee57e9009`                                                                                         |
| trellis-ai      | `8646ea354589aaad0904f6e6ea96c05b2b004f07`                                                                                         |
| Current SRS     | [Software Requirements, page 65955](https://tama-nguyen.atlassian.net/wiki/spaces/TRELLIS/pages/65955), version 4, read 2026-12-05 |

Local source links refer to these checked-out revisions; no remote publication of
the web mock checkpoint or this audit is claimed. Recheck source drift before using
the findings for implementation. The SRS is a reconstructed register with an IAL
addendum, not a recovered original standalone v0.3 document.

## Owner decision and current verdict

One identity may learn and teach simultaneously. Learning/Teaching are UX contexts,
not exclusive account types. Every active eligible registered user gets personal
teaching without administrator approval or VIP. This must not confer institutional,
unrelated-resource, active-exam-key or platform-admin access. Public publication and
institutional assignment may retain separate approval rules. Minor eligibility and
privacy must be resolved before rollout.

The audit recommends extending TL-147 and reusing identity/grants/domain concepts.
It does not mandate a new Workspace entity, module, identity provider or second
authorization engine. The current implementation does not meet the full requirement.

## Findings to challenge against source

1. Registration does not select a permanent account type; native authentication
   requires ACTIVE and supplies the configured default learner role. Actor roles
   are sets. Do not confuse pending verification with administrator approval.
   E01–E07, E24, E57.
2. Default learners cannot create courses because the use case checks global
   `course:manage`. Owner identity is assigned on create but does not by itself
   authorize later writes. A global instructor/manage grant for everybody is not an
   acceptable resolution. E08–E10, E20, E59.
3. Grants are exact-scope/global and resolve system roles; `tenant_id` is not an
   organization-membership implementation. Only course has a concrete registered
   grant lookup. `/me` projects flat global permissions. E12–E18, E60.
4. UI account is currently a link, mobile area switch is hidden, and independent
   preview providers may reset on unmount. Studio's sample persona is not the
   authenticated user's scoped authority. E25–E31, E36, E58.
5. Backend durable organizations/cohorts/enrollments/private classes are absent in
   the inspected inventory. Frontend mock models and conceptual Jira scope cannot
   establish implemented persistence or ownership. E11–E16, E40, E46.
6. Revoking DB grants does not remove independent token rights; existing test source
   explicitly preserves them. Institutional revocation needs a parent-membership
   gate rather than an assumed subtractive permission resolver. E13–E14, E21–E22.
7. Scenario E is not demonstrated secure for a connected exam. Fixture keys in a
   mock are not proof of a deployed exploit. Require server-side candidate/disclosure
   rules on every key/solution/variant/export/retrieval boundary and decide genuine
   author/candidate conflicts. E35–E36, E43, E48–E50.
8. Native account-status checking does not prove OIDC suspension parity or a
   teaching-only restriction. Institutional membership removal must preserve
   independent personal ownership, while applicable account restrictions span both
   modes. E03, E19, E23.
9. Generic RAG accepts query/top_k and loaded chunks; arbitrary metadata is not ACL.
   Configured worker credentials do not authorize a user-selected context. Current
   notification infrastructure is not an exposed tutoring service. E48–E52.
10. No age/guardian eligibility policy is implemented in registration/schema.
    SRS BR-IAL-04 is a rollout gate. This audit gives no legal age threshold or
    jurisdictional compliance conclusion. E01–E02, E57.

## Review questions and unresolved decisions

- Does the target model separate identity, mode, eligibility, ownership, contextual
  membership, resource capability and administration without unnecessary entities?
- Does the proposed personal-create policy avoid broad unrelated management and
  atomically establish only the creator's narrow ownership/authority?
- Which canonical context/membership representation supports private classes,
  institutional delegation, invites, expiry, revocation and retained history?
- What are the authoritative candidate/author conflict, account restriction,
  institutional revocation, minor/guardian and privacy rules?
- Are mode/context cache keys, retained drafts/history, mobile navigation and
  capability projections consistent with both instructor and learner features?
- Does TL-147 remain the context owner while TL-70 handles creation policy,
  TL-150 variants and TL-153 guided homework, with no duplicated bank/scoring/auth?

Record disagreements with repository/commit/path/line evidence, distinguish a
current defect from a future design gap, and identify the existing Jira owner.
Resolve specification ambiguity before treating recommendations as executable
implementation requirements. No Jira issue creation or modification is requested.

## Validation limits and review readiness

Six existing mocked identity unit tests passed under JDK 21: RegisterUseCaseTest 2,
GetCurrentUserUseCaseTest 3, NativeTokenAuthenticationProviderTest 1. Existing HTTP
authorization/revocation/target-validation assertions were read, not rerun. No new
feature tests, browser session, database run, migration or A–H end-to-end proof was
produced. Report section 7 and the matrix retain that distinction.

Only the five Markdown files in this task folder were created. Existing untracked
task folders were preserved. Application source, schemas, generated contracts and
external Jira/Confluence content were not edited. No branch/commit/push was created
for this audit. The package is ready for review, not a production-release signoff.
