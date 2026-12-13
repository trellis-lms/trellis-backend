# 13 — Unified Learning and Teaching Account Audit

Jira owner: [TL-147 — [IAL-001] Workspace-scoped membership and private tutoring classes](https://tama-nguyen.atlassian.net/browse/TL-147).

Audit date: **2026-12-05**. Status: **audit complete; product requirement not implemented**.
The owner clarified that reports 01–12 and the earlier summary/matrix/handoff do not yet exist, and
authorized this session to create this audit package. The number 13 preserves the requested filename;
it does not imply twelve previous audits. No application source, database schema, generated contract,
Jira or Confluence content was changed. No branch, commit or deployment was created for this audit.

**Decision:** use one identity with Learning and Teaching as UI contexts. Every active, eligible
registered user should have personal teaching access without administrator approval. This can extend
TL-147 and the existing authorization infrastructure. **The checked-out implementation does not yet
satisfy that decision end to end.** Do not fix the gap by granting global `course:manage` or a global
instructor role to everybody.

## Audit baseline and evidence method

| Repository/source    | Inspected revision                                                                                                         | Working state at start                                                                       |
| -------------------- | -------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------- |
| trellis-backend      | `5bf7a12407a5baaba6e9456accb4e4f789836b02`                                                                                 | Existing untracked task folders TL-124, TL-3 and TL-9 preserved                              |
| trellis-web          | `3dfabeeb240af6fbce1bfc7ec17dff6ee57e9009`                                                                                 | Clean; includes recently delivered Student L2–L5 mock                                        |
| trellis-ai           | `8646ea354589aaad0904f6e6ea96c05b2b004f07`                                                                                 | Clean                                                                                        |
| Current SRS          | [Confluence page 65955](https://tama-nguyen.atlassian.net/wiki/spaces/TRELLIS/pages/65955), version **4**, read 2026-12-05 | Read only; reconstructed register plus IAL addendum, not a recovered original standalone SRS |
| Historical local SRS | `/Users/tam/Documents/projects/trellis/docs/srs/Trellis_LMS_SRS_Standard_v0.3.md`                                          | Historical draft inspected; not silently updated or treated as the latest IAL scope          |

E01–E60 below identify repository files and verified line ranges at these commits. J-prefixed references
in section 11 are Jira reads. Findings distinguish production source, fixture-only UI, tests actually
executed and existing test assertions inspected. The local frontend server was not listening at audit
time; this audit uses source review for desktop/mobile/account flows and does not claim a new browser
or real registration-to-private-class end-to-end pass.

Existing tests executed with JDK 21:

```text
./gradlew :trellis-identity:test --tests '*NativeTokenAuthenticationProviderTest' \
  --tests '*GetCurrentUserUseCaseTest' --tests '*RegisterUseCaseTest'
```

Result: **6 tests, 0 failures, 0 errors, 0 skipped**. These are existing mocked unit tests: registration
2, current-user projection 3, native-token rejection 1. No feature tests were added. Database-backed
HTTP/concurrency tests are cited as inspected assertions, **not rerun**. No database or migration was
started or altered by this audit. Prior XML results were not reused as proof of the current requirement.

## 1. Current account and authorization model

- Native `User` stores identity/profile/status, not a permanent Student/Teacher type. `Actor` holds sets
  of roles and permissions, so there is no mutual-exclusion rule between learner and educator in the
  identity representation. This is structural support, not implemented personal teaching. E01, E07, E57.
- Native bearer authentication checks the active session and current account status, then assigns the
  configured default role, `learner` by default. It is an authentication-time role assignment, not a
  persistent account-type field chosen during registration. E03–E04.
- The backend system-role migration seeds `learner`, `platform-admin` and notification-related roles.
  It does not seed `teacher`, `instructor` or `student`. `learner` is a global system role mapped to
  `course:read`; the platform admin also receives `course:manage`. External JWT role strings can differ
  because mapping accepts a set of claims. E05–E07, E19.
- The **frontend Admin mock** does have an `instructor` catalogue role with `createCourses`; its sample
  instructor grant is scoped to the academy. This is neither a backend global instructor definition nor
  proof that Studio uses the authenticated user's grants. Its recipient summary flattens grant
  capabilities without a resource-context parameter, so it must not become a workspace authorizer.
  E37–E39.
- `role_grant` already identifies subject, role, resource type/ID, grantor and expiry. A subject may hold
  multiple grants. The current resolver joins system roles (`tenant_id IS NULL`) and applies global or
  **exact** resource grants. The `role.tenant_id` column is not an implemented organization membership
  system, and workspace/organization grants do not automatically authorize descendant courses. E12–E14.
- Current-user data exposes global permissions only; it does not enumerate workspace membership,
  ownership, scoped roles, effective resource capabilities or teaching eligibility. E18, E60.
- `course.owner_id` is actor-derived and independent of a permanent instructor account type. However,
  ownership currently assists visibility; write authority still requires `course:manage`. Owner alone
  is not sufficient to edit a course. E08, E10–E11, E59.
- Only course has a concrete registered grant-resource lookup in the inspected app. Adding a workspace
  scope name alone would fail new-grant validation and would not create membership semantics. E15–E16.

**Finding F1 — creation policy blocks the target.** `CreateCourseUseCase` requires `course:manage`;
the annotation checks the global scope. The default learner lacks it. Existing tests deliberately
assert reader-create denial and global-manager creation. Granting that broad permission to all users
would also open unrelated course-management paths. Separate personal creation eligibility and ownership
from global management before enabling self-service. E06, E08–E10, E20.

## 2. Current registration and onboarding flow

The form and wire payload use email, display name and password; no permanent learner/teacher selector
is required. Registration creates `PENDING_VERIFICATION` and issues the verification workflow. Native
protected access subsequently requires `ACTIVE`. Email verification/account eligibility is compatible
with the new requirement; administrator approval for ordinary personal teaching is not. E01–E04, E24.

There is no personal-class/workspace provision, owner membership or teacher-access request in the
registration use case. No inspected registration data provides an age/guardian eligibility decision.
A newly registered but unverified account is therefore not yet an active eligible account. E02, E57.

**Finding F2 — first Teaching entry is a fixture demo, not onboarding.** Studio initializes existing
sample courses and a sample instructor persona. The dashboard has a generic empty state and create
course CTA that can be reused, but does not provision the signed-in user's personal teaching context.
The mock create form writes its preview provider and does not call a backend create API when that
provider is absent. E29, E44–E45.

Target onboarding should welcome an eligible active user, show an empty personal workspace, and offer
create private class, create/import questions and prepare homework. Verification, suspension or an
unresolved minor-eligibility policy may produce specific next steps; do not show a generic "ask an
administrator to become a teacher" gate. Public publishing/institution membership approval remains a
separate action and must not prevent private drafting/teaching.

## 3. Current learner and instructor UI boundaries

The common protected layout requires sign-in. Studio selects the instructor shell and optionally the
mock provider; it does not require a global instructor role. Shell role is presentation vocabulary,
not a security credential. Existing `useCan` and `RequirePermission` are UI helpers over the current
profile; backend authorization is still required. E25, E27–E28, E41.

| Surface              | Verified source behavior                                                      | Required change                                                                              |
| -------------------- | ----------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------- |
| Desktop header       | Learning/Teaching are links; current account identity stays the same          | Retain URL contexts and add the requested account-menu entry                                 |
| Account menu         | Avatar/name is currently a link to account, not a mode-switching dropdown     | Add accessible account menu with context-aware switch; no VIP or role-renunciation item      |
| Mobile               | Area switch uses `hidden ... sm:flex`; drawer lists area navigation only      | Supply the switch in the account menu/mobile menu at phone widths                            |
| Sidebar/dashboard    | Context selects separate navigation; display subtitle says Learner/Instructor | Describe active area, not a permanent user type; show selected personal/organization context |
| Learning preview     | Separate provider mounted below `/learner-preview`; auth-mock-only            | Keep a clear preview boundary and use one authenticated identity in a unified mock           |
| Return from Teaching | Header's Learning link points to `/learn`, not `/learner-preview`             | Resolve the correct Learning destination and retain each area's state                        |
| Mode persistence     | Links do not remember last mode/context or guard unsaved area exit            | Remember only UX context safely; preserve drafts or confirm departure                        |

Evidence: E25–E31. **Finding F3:** current links preserve sign-in, but the full account-menu/mobile/state
continuity requirement is missing. Independent area providers initialize local state on mount; leaving
the area unmounts that provider, so returning may recreate fixtures rather than retain user changes.
This follows the source lifecycle; it was not newly reproduced in a browser in this audit.

## 4. Existing teacher approval requirements

No compulsory native registration approval form or "request global instructor" endpoint was found in
the inspected authentication/Studio code. Do not label a nonexistent teacher-approval workflow as an
implemented feature. The practical production barrier is F1's broad creation permission. E01–E08.

There **is** explicit Admin-only group creation/membership/instructor-assignment wording in the Teaching
Groups UI. It is appropriate for organization-admin cohorts but conflicts with private-class creation
if applied to every context. Existing Teaching group command types only cover course assignment; they
do not implement self-service class creation. E32–E33, E46.

Jira TL-127/TL-128 describe admin provision/invite/assign-instructor workflows. These can remain for
institutional or delegated access; they must no longer be interpreted as prerequisites for everyone's
personal teaching capabilities. TL-37's Organization Admin policy also remains valid in that context.
Content/source review, official-exam variant approval and public-course publication approval are
separate from becoming eligible to run a private class. See section 11.

## 5. Verified support for simultaneous learning and teaching

| Property                                                                           | Assessment                                                                                          |
| ---------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------- |
| One identity can represent multiple roles/grants                                   | Supported structurally: sets and independent grants; E07, E12                                       |
| Switching URLs needs another login, user ID or role-specific JWT                   | No such switch is implemented: links do not call login/logout/token mutation; E25, E58              |
| Same account can already register without selecting permanent Student/Teacher type | Supported by current form/payload; E01, E24                                                         |
| Every eligible user can create a private class immediately                         | Not implemented: default creation policy blocks it and no durable class/membership lifecycle exists |
| Same identity learns in organization A and teaches in B                            | Required by TL-147/SRS, not verified by current runtime                                             |
| Learning/Teaching changes survive mode switch                                      | Not established; separate mounted in-memory mock stores are insufficient                            |
| Losing institutional membership preserves personal teaching                        | Not implemented as a lifecycle or tested invariant                                                  |

**Finding F4 — reusable foundations are not a completed workspace domain.** Organizations, cohorts and
enrollments exist as frontend read-model fixtures. The backend's inspected migrations/contracts contain
identity, grants and skeleton courses, not durable organization/cohort membership or private-class
invitation APIs. Reuse the concepts and grant engine; do not claim these are already implemented
backend entities. E11–E16, E40, E46. A repository-wide source/migration/contract inventory supports this
negative finding; entity/package names and imported mock types alone are not implementation evidence.

## 6. Missing or incorrect mock UI interactions

| Expected interaction                    | Current support and gap                                                                                                                                          |
| --------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Switch from account menu without logout | Header links only; account-menu action and phone switch missing; E25–E26                                                                                         |
| First Teaching visit                    | Seeded instructor persona instead of an empty personal context; E29, E44                                                                                         |
| Personal question bank                  | Course-linked revisioned authoring exists; independent personal ownership/workspace selection missing; E35–E36                                                   |
| Create private class                    | Assigned group list/detail exists; self-service create absent and Admin-only message unconditional; E32–E33                                                      |
| Invite learners into owned class        | Existing course/cohort invitation mock validates scope; no independent class invite/accept/expiry lifecycle; E34                                                 |
| Create/assign homework                  | Course-version assignment and assessment session mocks exist for supplied cohorts; not a personal-class workflow; E33, E46                                       |
| Assess/grade owned resources            | Demo capabilities and resource relationships support sample grading; they are not authenticated personal ownership; E36–E47                                      |
| View learner progress                   | Demo learner detail filters supplied course/cohort/submission relationships; needs real personal-class authority; E47                                            |
| Generate/assign variants                | Admin family comparison is available; educator template/generation/validation/assignment flow is not. Keep core ownership in TL-150, not a second bank; E43, J20 |
| Return to Learning                      | Existing token identity stays; preview learning destination and cross-area state retention unresolved; E25, E28–E31, E58                                         |
| Remember context, handle unsaved edits  | No account-scoped last-mode/workspace selection or cross-area draft-retention contract in shell links                                                            |

These are mock-product gaps, not evidence that a deployed backend leaks real exam keys. Test fixtures,
Admin preview grants and developer persona switches must not become production authorization rules.

## 7. Security implications and scenario evaluation

**Finding F5 — UI mode cannot confer authority.** Studio's demo persona can expose fixture teaching
capabilities independently of the authenticated account. That is an explicit mock mechanism; promoting
it to real authorization would be unsafe. Backend calls must derive actor from validated credentials,
look up the actual resource's context, and check membership/ownership/capability and current restrictions.
Client mode, persona, workspace IDs and hidden controls are untrusted inputs. E25–E29, E36, E41–E42.

**Finding F6 — revocation is not subtraction from all permission sources.** Stored permissions union
with direct token rights and token-role mappings. Existing tests explicitly preserve those independent
rights after a DB grant is revoked. An institutional teacher role encoded as global token authority
could therefore defeat membership revocation. Parent membership validity must gate institutional child
resource access; current exact-scope resolution does not do that automatically. E13–E14, E21–E22.

| Scenario                                            | Current evidence/status                                                                                                                             | Required invariant and QA                                                                                                                                                                                           |
| --------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| A — new active user creates private class           | **Missing.** Role-free registration supported; personal-class API absent; learner course-create denial in inspected test source; E01–E08, E20       | Verified/eligible active user enters an empty personal context and creates privately, without admin role/grant                                                                                                      |
| B — university learner tutors privately             | **Not verified.** One identity can hold grants, but no durable dual-context membership/enrollment workflow; E07, E12, E40                           | Preserve enrollment, pinned attempts and history while private class ownership is added                                                                                                                             |
| C — instructor in A, learner in B                   | **Not verified.** Exact resource grants exist; organization membership hierarchy does not; E12–E16                                                  | Role is contextual; institution A authority never applies to B                                                                                                                                                      |
| D — private owner requests another teacher's class  | **Partial foundation only.** Course-scope denial assertions exist; no private-class endpoint; E10, E20                                              | Deny list/detail/commands/uploads/exports/jobs consistently and return no unrelated learner data                                                                                                                    |
| E — learner switches mode to fetch active-exam keys | **Not demonstrated as secure for a connected exam.** Only fixture persona/key rules and separated mocks; E35–E36                                    | Candidate participation and disclosure policy must deny its active-exam keys regardless of UI mode, personal ownership elsewhere or variant-family access; define genuine author/candidate conflicts before rollout |
| F — institutional membership removed                | **Not implemented.** DB grant revocation foundation plus independent token-right caveat; E13–E14, E21–E22                                           | Deny new institutional access/jobs immediately after authoritative revocation; keep unrelated personal ownership and learner records                                                                                |
| G — frontend role/workspace/route tampered          | **Partial foundation.** Backend scope checks/registered targets exist; BFF strips internal principal headers; E10, E15–E17, E42, E56                | Server resolves resource-to-context association; rejects forged/mismatched IDs, cross-context joins and user-supplied worker scope                                                                                  |
| H — suspended account/restricted teaching           | **Partial.** Native ACTIVE check exists and HTTP test assertion inspected; teaching-specific restriction/admin production workflow absent; E03, E23 | Native and OIDC paths, both UI contexts, existing sessions and queued jobs honor applicable authoritative restrictions                                                                                              |

The six unit tests run here do not establish any scenario A–H end to end. E20–E23/E56 are existing
integration-test source evidence only; no new private-class/security test suite was written.

**Finding F7 — account eligibility/minor safeguards are not implemented.** Registration/schema has no
age/guardian eligibility reference and the current SRS explicitly gates minors/consent before rollout.
Do not infer adulthood from university membership or allow a mode toggle to bypass safeguarding.
Product/privacy/legal owners must approve eligibility, guardian/invitation/contact rules, child roster
visibility, reporting/moderation, retention and data-minimization policy before a real minor-user pilot.
This audit specifies no legal age threshold, jurisdictional consent rule or unsupported compliance claim.

**Finding F8 — AI is still infrastructure, not a scoped teaching/tutoring service.** The generic RAG
retriever accepts a query and ranks loaded chunks without authenticated workspace/enrollment input;
JSON metadata is not proof of permission. The SDK authenticates with its configured token and the
sample worker handles notifications. This is not evidence of an exposed product exploit, but it is
insufficient for A–H. Future workers need backend-derived job/resource context, current eligibility
checks at execution and result retrieval, authorization before citation/excerpt delivery, and active-exam
key exclusion. Never accept a browser's Teaching flag or a forged workspace as worker authority.
E48–E52. Existing trusted system actors must not become a way to bypass a user-bound job's checks.

## 8. Proposed target authorization model

This is a recommendation, not an implemented migration or an approved final domain layout.

| Concept                       | Source of truth / rule                                                                                                                          |
| ----------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| Identity                      | Existing native ID or issuer-qualified OIDC principal; one account, no email-based identity merge                                               |
| Active UI mode                | Learning/Teaching presentation state and destination; never stored as an authorization claim                                                    |
| Personal teaching eligibility | Server policy over active/verified/eligible account and applicable teaching restrictions; no administrator approval for ordinary personal use   |
| Personal context ownership    | Canonical owner relationship grants control only within that personal context and its explicitly associated resources                           |
| Organization membership       | Independent lifecycle for user + organization/context, status, validity and organization-approved role                                          |
| Workspace roles               | Owner/instructor/learner/delegate scoped to the selected authoritative context; multiple concurrent memberships allowed                         |
| Resource permissions          | Backend authorization against actual resource, ownership/delegation, parent relationship, effective membership, lifecycle and disclosure policy |
| Platform administration       | Separately assigned privileged capabilities; personal teacher never inherits grant/user/platform-management authority                           |

Evaluate each operation against the authenticated actor, current account restrictions, the resource's
actual context, current membership/ownership, required capability and content/assessment lifecycle.
Treat resource-to-parent scope relationships as server-owned associations. A workspace ID in the URL
is a selector that must match those associations, not a grant. Teacher access to a personal class must
not authorize institutional data, peer submissions, other teachers' banks or active-exam answer keys.

**Reuse decision:** retain `AuthorizationService`, `PermissionResolver`, registered grant targets,
resource scopes, identity provenance and existing audit/idempotency facilities. Reuse organization,
cohort and membership concepts from TL-37/TL-147 and frontend read models. Their durable backend
lifecycle must still be implemented; `role.tenant_id` and UI fixture types cannot substitute for it.

Before adding a new Workspace entity/module, compare (a) personal context represented by an extension
of the canonical organization/context plus cohort/membership model and (b) resource-owner relationships
with one canonical context reference where sufficient. Choose the smallest model that supports private
classes, invitations, revocation and retained history. This audit **does not mandate a parallel
Workspace aggregate, a new identity provider, new microservice or second authorization engine**. A
short ADR is needed if the chosen implementation changes module ownership or cross-module interaction.

Separate self-service creation from broad management. An eligible user may create a private draft
resource with server-derived ownership; creating it atomically establishes its narrowly scoped owner
relationship/authority. A nominal baseline `course:create` capability, if adopted, must not grant
unrelated read/edit, organization administration, public publication, grants or answer-key access.
Published institutional content may still require assigned authority. Public publishing may have a
separate approval policy; neither policy should block ordinary private activities.

## 9. Migration and backward compatibility considerations

1. Preserve native IDs, OIDC issuer/subject encoding, sessions and the existing role/permission catalogue.
   Do not convert accounts permanently from learner to instructor, duplicate users, or merge by email.
2. Inventory existing global/direct-token rights and grants before any rollout. Classify institutional
   privileges explicitly; never reinterpret every global grant as personal ownership. Plan remediation
   of broad legacy grants without deleting legitimate platform administration or silent mass escalation.
3. Reconcile durable course owners to canonical context/membership associations with reviewed provenance.
   Do not infer missing organization or guardian consent from an owner string. Keep course/version,
   enrollment, assessment, grade, audit and event IDs and pinned references intact.
4. If new context/membership persistence is required, use a separately reviewed compatible migration.
   Historical deployed migrations remain immutable; no baseline reset or schema change is authorized
   by this audit. Decide uniqueness, expiry, rejoin and history retention before designing DDL.
5. Specify whether parent membership is evaluated live or derived resource grants are maintained.
   Exact-scope grants currently provide no inheritance. Revocation must converge across API reads,
   writes, search/media/AI jobs and existing sessions without depending on WebSocket delivery.
6. Retain current public contracts until an additive capability/membership projection is reviewed.
   Flat `/me` permissions cannot stand in for arbitrary resource capability. Version event/contract
   changes in backend, regenerate clients through the normal pipeline and update consumers together.
7. Partition frontend cache/drafts by authenticated identity and context; preserve each mode's work,
   reconcile revocation, cancel stale requests and clear private state on logout/account change.
   Remembering last mode is a preference, not an account permission. Do not use private browser data
   retention as a substitute for real persistence.
8. Existing broad course-create denial tests remain valid for unauthenticated/ineligible/unrelated
   institutional targets. Add the personal eligible-user success case and retain cross-resource
   denial; do not weaken the suite merely to make global create succeed for everyone.

## 10. Recommended frontend, backend and QA changes

### Frontend

- Add account-menu mode switching on desktop and phone, selected context labeling, direct URL/back/
  forward support, last-mode preference and unsaved-work handling. No VIP/paid gate, upgrade UI,
  duplicate account, permanent role choice or "give up teacher rights" requirement.
- Add first-personal-entry empty/onboarding screens and private-class create/detail/invite flows.
  Keep institutional membership/assignment screens separate and explicitly scoped.
- Use one authenticated identity across an eventual unified mock lifecycle; stop defaulting a real
  user's Teaching access to a developer persona. Preserve Student/Teaching data across navigation.
- Add personal bank/variants/homework entry points by reusing revisioned questions, assessment delivery,
  grading and progress components. Treat Admin variant comparison as partial presentation only.
- Render actual scoped capabilities and eligibility reasons supplied by backend; refetch on access
  change/reconnect/rejection. Do not flatten all grants into global teaching access.

### Backend and AI boundaries

- Refine personal-create eligibility, membership/owner/invitation lifecycle and context associations
  through TL-147/TL-70 with existing grants. Invitation acceptance must be idempotent, expiring,
  revocable, identity-bound and concurrency-safe; a role grant is not an invitation token.
- Authorize all implemented REST/GraphQL/application/worker paths with equivalent resource policy.
  For owner creation/invite acceptance/grant changes, keep required audit/outbox consistency in one
  transaction; publish after commit. Do not let notification failure roll back committed business truth.
- Add authoritative account/teaching restrictions and contextual revocation semantics, including OIDC
  account linkage/policy where necessary; existing native status checks do not prove OIDC parity.
- Keep private draft creation separate from public publication and institutional permissions. Ensure
  list predicates and detail/mutation guards enforce the same context relations.
- Reuse revisioned bank/variant/scoring pipelines; freeze assigned variants and protect keys and
  solutions from participants, RAG, exports and alternate-family endpoints during active examinations.

### QA acceptance additions — recommendations, not tests added in this audit

Exercise A–H with the **same user** across both modes and two organizations plus a personal context.
Include list/detail/commands, browser routes, direct REST, any existing GraphQL adapters and applicable
workers; do not create duplicate transports just for test symmetry. Cover invitation replay/concurrent
acceptance/expiry/revocation, membership removal during in-flight requests, independent sessions,
forged identifiers, global-token-right interactions, suspension, active-exam keys/variants and
cross-context cache contamination. Include first-use empty states, retained drafts/history, 375px
mobile account menu, keyboard/focus, vi/en/zh and separate privileged admin controls. Run real integration
checks only in an authorized disposable test environment. Mock-only checks do not complete runtime DoD.

## 11. Jira and SRS reconciliation recommendations

All issues below were read on 2026-12-05. These are proposed reconciliations only; no external issue,
status, parent, estimate or Confluence page was edited.

| Ref / existing issue                                                                                                                    | Observed status | Reconciliation                                                                                                                                                                                                                                                                                                         |
| --------------------------------------------------------------------------------------------------------------------------------------- | --------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| J01 [TL-147](https://tama-nguyen.atlassian.net/browse/TL-147) — [IAL-001] Workspace-scoped membership and private tutoring classes      | To Do           | Extend in place: active eligible account gets personal teaching without admin approval; account-menu/mobile contexts; personal bank/private class/invite/homework lifecycle; A–H and non-loss of data. Existing goal already covers learner in university A/private tutor B. Do not duplicate membership/auth systems. |
| J02 [TL-2](https://tama-nguyen.atlassian.net/browse/TL-2) — [EPIC-01] Identity & Access Management                                      | To Do           | Record UI-mode versus scoped-role distinction and reconcile native authentication wording with implementation.                                                                                                                                                                                                         |
| J03 [TL-14](https://tama-nguyen.atlassian.net/browse/TL-14) — [UC-002] Manage assigned courses                                          | To Do           | Include personal owned resources and explicit institutional delegation; maintain unrelated-resource denial.                                                                                                                                                                                                            |
| J04 [TL-16](https://tama-nguyen.atlassian.net/browse/TL-16) — [UC-004] Create subject-aware draft course                                | To Do           | Replace universal authorized-instructor/active-organization prerequisite for personal drafts with eligible owner context; preserve institutional and subject validation.                                                                                                                                               |
| J05 [TL-37](https://tama-nguyen.atlassian.net/browse/TL-37) — [UC-025] Create cohort and assign instructor                              | To Do           | Keep Organization Admin authority for institutional cohorts; cross-link self-owned private classes in TL-147.                                                                                                                                                                                                          |
| J06 [TL-38](https://tama-nguyen.atlassian.net/browse/TL-38) — [UC-026] Assign course to cohort                                          | To Do           | Resolve owner/instructor capability within actual class context; preserve frozen edition/due-date and membership checks.                                                                                                                                                                                               |
| J07 [TL-112](https://tama-nguyen.atlassian.net/browse/TL-112) — [DOCS] Reconcile native authentication with SRS v0.3                    | In Progress     | Make one identity/two UI contexts explicit without changing native versus external identity provenance.                                                                                                                                                                                                                |
| J08 [TL-113](https://tama-nguyen.atlassian.net/browse/TL-113) — [BE] Verify native identity and session lifecycle                       | In Review       | Preserve active-status, session rotation/revocation and verification prerequisites. Audit does not mark it complete.                                                                                                                                                                                                   |
| J09 [TL-114](https://tama-nguyen.atlassian.net/browse/TL-114) — [FE] Connect native sign-in UI to backend session APIs                  | In Progress     | No second login or role-specific credentials on mode switch; reconcile effective contextual access.                                                                                                                                                                                                                    |
| J10 [TL-115](https://tama-nguyen.atlassian.net/browse/TL-115) — [QA] Validate native sign-in integration end to end                     | In Progress     | Add shared-identity navigation/persistence checks after personal teaching exists; existing identity-only tests are insufficient.                                                                                                                                                                                       |
| J11 [TL-116](https://tama-nguyen.atlassian.net/browse/TL-116) — [BE] Investigate role grant subject/resource integrity                  | To Do           | Extend registered targets and membership/resource invariants only when canonical context model is chosen.                                                                                                                                                                                                              |
| J12 [TL-117](https://tama-nguyen.atlassian.net/browse/TL-117) — [BE] Verify security audit and permission resolution                    | To Do           | Verify parent membership revocation and independent token rights; separate institutional revocation from personal ownership.                                                                                                                                                                                           |
| J13 [TL-118](https://tama-nguyen.atlassian.net/browse/TL-118) — [BE] Investigate transactional SMTP reliability                         | To Do           | Reuse delivery guarantees for later invites; do not confuse invitation delivery with membership authorization or add a second mail lifecycle.                                                                                                                                                                          |
| J14 [TL-125](https://tama-nguyen.atlassian.net/browse/TL-125) — [ADM-001] Admin access and permission-aware navigation                  | To Do           | Preserve one login and live access reconciliation; personal Teaching never implies admin portal access.                                                                                                                                                                                                                |
| J15 [TL-126](https://tama-nguyen.atlassian.net/browse/TL-126) — [ADM-002] Build platform overview and actionable dashboard              | To Do           | Scope institutional/personal indicators and privacy aggregation; no cross-owner dashboard leakage.                                                                                                                                                                                                                     |
| J16 [TL-127](https://tama-nguyen.atlassian.net/browse/TL-127) — [ADM-003] Manage user directory and session lifecycle                   | To Do           | Admin-created/invited institutional instructor is optional provisioning, not the only path to personal teaching; retain suspension/recovery constraints.                                                                                                                                                               |
| J17 [TL-128](https://tama-nguyen.atlassian.net/browse/TL-128) — [ADM-004] Manage roles, grants and scoped access                        | To Do           | Keep explicit institutional delegation and current grants; no global instructor grant for every account. Access-change delivery cannot become revocation truth.                                                                                                                                                        |
| J18 [TL-129](https://tama-nguyen.atlassian.net/browse/TL-129) — [ADM-005] Govern courses, enrollment access and organization operations | To Do           | Distinguish account suspension, teaching restriction, membership removal, enrollment suspension and course withdrawal; preserve history.                                                                                                                                                                               |
| J19 [TL-70](https://tama-nguyen.atlassian.net/browse/TL-70) — [BE] Complete draft course metadata and creation policy                   | To Do           | Own the create-versus-global-manage split; coordinate TL-16/TL-147.                                                                                                                                                                                                                                                    |
| J20 [TL-150](https://tama-nguyen.atlassian.net/browse/TL-150) — [IAL-004] Question family, template and validated exercise variants     | To Do           | Keep deterministic generation/validation, teacher review and frozen assigned variants here; TL-147 supplies personal context access.                                                                                                                                                                                   |
| J21 [TL-153](https://tama-nguyen.atlassian.net/browse/TL-153) — [IAL-007] Guided practice, evidence and adaptive homework               | To Do           | Reuse private-class ownership and homework capability; do not duplicate scoring or learner recommendation systems.                                                                                                                                                                                                     |
| J22 [TL-119](https://tama-nguyen.atlassian.net/browse/TL-119) — [DOCS] Resolve course publication and asset policy                      | To Do           | Explicitly distinguish personal private creation from public/institutional approval and asset review.                                                                                                                                                                                                                  |

The current Confluence SRS v4 already maps **FR-IAL-001 / UC-IAL-001 → TL-147** and requires one account
for university learning/private teaching with scope isolation. Expand that requirement with the owner's
universal active-eligible personal-access decision. Reconcile **FR-002/FR-003**, **UC-002/UC-004**, and
**FR-019/UC-025/026**: words like Instructor describe the role in an activity, not a permanent account
type. Institutional-admin assignment remains scoped to institutions. Do not remove source review,
public publishing approvals, minor privacy gates or active-exam secrecy. FR-IAL-004/007 remain the
variant/homework owners. The local v0.3 draft and reconstructed historical Jira rows are not evidence
that the new self-service requirement is already implemented.

## 12. Source evidence with repository, commit, file and line references

Each path below is bound to the full repository commit in the baseline table. Line numbers refer to
that checked-out source, not an assumed latest remote branch. Local links are relative to this report;
these local commits, including the web mock checkpoint, are not claimed to be published remotely.

| Ref | Repository / baseline commit above | File / verified line range                                                                                                                                                                                                                                                                | Evidence                                                                                                             |
| --- | ---------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------- |
| E01 | `trellis-backend`                  | [trellis-identity/src/main/java/io/trellis/identity/web/rest/dto/registration/RegisterRequest.java](../../../trellis-identity/src/main/java/io/trellis/identity/web/rest/dto/registration/RegisterRequest.java) · lines 8–11                                                              | Registration has email/password/displayName; no permanent account type or age/guardian field.                        |
| E02 | `trellis-backend`                  | [trellis-identity/src/main/java/io/trellis/identity/application/usecase/registration/RegisterUseCase.java](../../../trellis-identity/src/main/java/io/trellis/identity/application/usecase/registration/RegisterUseCase.java) · lines 45–80                                               | Creates pending native user and verification flow, not teaching membership.                                          |
| E03 | `trellis-backend`                  | [trellis-identity/src/main/java/io/trellis/identity/infrastructure/security/NativeTokenAuthenticationProvider.java](../../../trellis-identity/src/main/java/io/trellis/identity/infrastructure/security/NativeTokenAuthenticationProvider.java) · lines 40–55                             | Checks active account on native bearer authentication and supplies configured default role.                          |
| E04 | `trellis-backend`                  | [trellis-app/src/main/resources/config/identity.yml](../../../trellis-app/src/main/resources/config/identity.yml) · lines 11–16                                                                                                                                                           | Default native role is learner.                                                                                      |
| E05 | `trellis-backend`                  | [trellis-platform/src/main/resources/db/changelog/platform/security/002-platform-roles.sql](../../../trellis-platform/src/main/resources/db/changelog/platform/security/002-platform-roles.sql) · lines 3–23                                                                              | Seeds system roles including learner/platform-admin; no teacher/instructor system role in this migration.            |
| E06 | `trellis-backend`                  | [trellis-learning-content/src/main/resources/db/changelog/learning-content/002-course-roles.sql](../../../trellis-learning-content/src/main/resources/db/changelog/learning-content/002-course-roles.sql) · lines 3–10                                                                    | Learner receives course:read; platform-admin also receives course:manage.                                            |
| E07 | `trellis-backend`                  | [trellis-common/src/main/java/io/trellis/common/context/Actor.java](../../../trellis-common/src/main/java/io/trellis/common/context/Actor.java) · lines 21–34                                                                                                                             | Actor roles and permissions are sets; no mutually exclusive learner/teacher account enum.                            |
| E08 | `trellis-backend`                  | [trellis-learning-content/src/main/java/io/trellis/learningcontent/application/course/usecase/authoring/CreateCourseUseCase.java](../../../trellis-learning-content/src/main/java/io/trellis/learningcontent/application/course/usecase/authoring/CreateCourseUseCase.java) · lines 35–52 | Creation requires course:manage; owner ID is taken from authenticated actor.                                         |
| E09 | `trellis-backend`                  | [trellis-platform/src/main/java/io/trellis/platform/aspect/authz/RequiresPermissionAspect.java](../../../trellis-platform/src/main/java/io/trellis/platform/aspect/authz/RequiresPermissionAspect.java) · lines 26–33                                                                     | Operation annotation checks ResourceScope.global().                                                                  |
| E10 | `trellis-backend`                  | [trellis-learning-content/src/main/java/io/trellis/learningcontent/application/course/support/CourseAccess.java](../../../trellis-learning-content/src/main/java/io/trellis/learningcontent/application/course/support/CourseAccess.java) · lines 40–78                                   | Course mutations require scoped manage; ownership is used for visibility, not a blanket mutation grant.              |
| E11 | `trellis-backend`                  | [trellis-learning-content/src/main/resources/db/changelog/learning-content/001-course.sql](../../../trellis-learning-content/src/main/resources/db/changelog/learning-content/001-course.sql) · lines 6–24                                                                                | Durable course has owner_id; no organization/workspace association here.                                             |
| E12 | `trellis-backend`                  | [trellis-platform/src/main/resources/db/changelog/platform/security/001-access-grant.sql](../../../trellis-platform/src/main/resources/db/changelog/platform/security/001-access-grant.sql) · lines 7–40                                                                                  | Role tenant slot plus subject/role/scope grants, uniqueness and expiry.                                              |
| E13 | `trellis-backend`                  | [trellis-platform/src/main/java/io/trellis/platform/security/authz/JdbcRoleGrantStore.java](../../../trellis-platform/src/main/java/io/trellis/platform/security/authz/JdbcRoleGrantStore.java) · lines 27–49                                                                             | Only system-role rows are resolved; global or exact resource scopes, no ancestor membership traversal.               |
| E14 | `trellis-backend`                  | [trellis-platform/src/main/java/io/trellis/platform/security/authz/StoredPermissionResolver.java](../../../trellis-platform/src/main/java/io/trellis/platform/security/authz/StoredPermissionResolver.java) · lines 31–38                                                                 | Effective permissions union direct token, token-role and stored-grant permissions.                                   |
| E15 | `trellis-backend`                  | [trellis-app/src/main/java/io/trellis/app/platform/application/support/GrantTargetValidator.java](../../../trellis-app/src/main/java/io/trellis/app/platform/application/support/GrantTargetValidator.java) · lines 40–76                                                                 | Native/external subject validation and registered resource lookup; unsupported scopes rejected.                      |
| E16 | `trellis-backend`                  | [trellis-app/src/main/java/io/trellis/app/platform/infrastructure/authorization/CourseGrantResourceLookup.java](../../../trellis-app/src/main/java/io/trellis/app/platform/infrastructure/authorization/CourseGrantResourceLookup.java) · lines 13–29                                     | Current concrete resource registration is course with canonical decimal Long ID.                                     |
| E17 | `trellis-backend`                  | [trellis-app/src/main/java/io/trellis/app/platform/application/usecase/rolegrant/GrantRoleUseCase.java](../../../trellis-app/src/main/java/io/trellis/app/platform/application/usecase/rolegrant/GrantRoleUseCase.java) · lines 34–54                                                     | Privileged grant command is authorized, idempotent, transactional and audited.                                       |
| E18 | `trellis-backend`                  | [trellis-identity/src/main/java/io/trellis/identity/application/usecase/profile/GetCurrentUserUseCase.java](../../../trellis-identity/src/main/java/io/trellis/identity/application/usecase/profile/GetCurrentUserUseCase.java) · lines 30–50                                             | Current-user projection resolves global permissions, not workspace memberships.                                      |
| E19 | `trellis-backend`                  | [trellis-platform/src/main/java/io/trellis/platform/security/jwt/JwtActorMapper.java](../../../trellis-platform/src/main/java/io/trellis/platform/security/jwt/JwtActorMapper.java) · lines 37–59                                                                                         | OIDC uses issuer-qualified identity and sets of claims, not UI mode or a native status lookup.                       |
| E20 | `trellis-backend`                  | [trellis-app/src/test/java/io/trellis/app/course/CourseAuthorizationTest.java](../../../trellis-app/src/test/java/io/trellis/app/course/CourseAuthorizationTest.java) · lines 60–135                                                                                                      | Existing test assertions deny reader create and unrelated-course mutation; global create and scoped update allowed.  |
| E21 | `trellis-backend`                  | [trellis-app/src/test/java/io/trellis/app/security/RoleGrantTest.java](../../../trellis-app/src/test/java/io/trellis/app/security/RoleGrantTest.java) · lines 57–75                                                                                                                       | Existing test asserts committed DB revocation visible to independent resolvers.                                      |
| E22 | `trellis-backend`                  | [trellis-app/src/test/java/io/trellis/app/security/RoleGrantTest.java](../../../trellis-app/src/test/java/io/trellis/app/security/RoleGrantTest.java) · lines 138–156                                                                                                                     | Existing test explicitly preserves independent token rights after DB grant revocation.                               |
| E23 | `trellis-backend`                  | [trellis-app/src/test/java/io/trellis/app/identity/NativeAuthenticationTest.java](../../../trellis-app/src/test/java/io/trellis/app/identity/NativeAuthenticationTest.java) · lines 107–118                                                                                               | Existing HTTP test asserts native bearer access requires ACTIVE account.                                             |
| E24 | `trellis-web`                      | [src/features/auth/forms/RegisterForm.tsx](../../../../trellis-web/src/features/auth/forms/RegisterForm.tsx) · lines 11–59                                                                                                                                                                | Registration UI sends no Student/Teacher choice and ends with verification-oriented result.                          |
| E25 | `trellis-web`                      | [src/features/learning/shell/LearningShell.tsx](../../../../trellis-web/src/features/learning/shell/LearningShell.tsx) · lines 357–431                                                                                                                                                    | Header identity is authenticated user; account is a link; mode links hidden below sm and Learning returns to /learn. |
| E26 | `trellis-web`                      | [src/features/learning/shell/LearningMobileNav.tsx](../../../../trellis-web/src/features/learning/shell/LearningMobileNav.tsx) · lines 41–80                                                                                                                                              | Mobile drawer lists provided area navigation, without an independent mode switch.                                    |
| E27 | `trellis-web`                      | [src/app/[locale]/(protected)/layout.tsx](<../../../../trellis-web/src/app/[locale]/(protected)/layout.tsx>) · lines 5–12                                                                                                                                                                 | Common protected layout requires authentication, not an instructor role.                                             |
| E28 | `trellis-web`                      | [src/app/[locale]/(protected)/studio/layout.tsx](<../../../../trellis-web/src/app/[locale]/(protected)/studio/layout.tsx>) · lines 9–20                                                                                                                                                   | Studio chooses shell context and fixture provider; no global instructor gate here.                                   |
| E29 | `trellis-web`                      | [src/features/learning/studio/shared/preview/useInstructorModel.ts](../../../../trellis-web/src/features/learning/studio/shared/preview/useInstructorModel.ts) · lines 19–28                                                                                                              | Teaching mock initializes prefilled model and instructor persona independently of authenticated identity.            |
| E30 | `trellis-web`                      | [src/features/learning/learner/shared/LearnerPreviewProvider.tsx](../../../../trellis-web/src/features/learning/learner/shared/LearnerPreviewProvider.tsx) · lines 29–43                                                                                                                  | Learning preview owns a separate local model/persona, not shared durable account state.                              |
| E31 | `trellis-web`                      | [src/app/[locale]/(protected)/(learner-preview)/learner-preview/layout.tsx](<../../../../trellis-web/src/app/[locale]/(protected)/(learner-preview)/learner-preview/layout.tsx>) · lines 6–12                                                                                             | Learner preview is auth-mock-only and separately mounted.                                                            |
| E32 | `trellis-web`                      | [src/features/learning/studio/groups/TeachingGroupsPage.tsx](../../../../trellis-web/src/features/learning/studio/groups/TeachingGroupsPage.tsx) · lines 12–40                                                                                                                            | Assigned group view explicitly says creation/membership/instructor assignment are admin managed.                     |
| E33 | `trellis-web`                      | [src/entities/instructor/groups/teachingGroups.constants.ts](../../../../trellis-web/src/entities/instructor/groups/teachingGroups.constants.ts) · lines 1–11                                                                                                                             | Teaching group command vocabulary covers assignments, not self-service private-class creation.                       |
| E34 | `trellis-web`                      | [src/entities/instructor/learners/learnerManagement.preview.ts](../../../../trellis-web/src/entities/instructor/learners/learnerManagement.preview.ts) · lines 49–84                                                                                                                      | Learner invitation is a scoped mock command over an existing course/cohort, not a real invite acceptance service.    |
| E35 | `trellis-web`                      | [src/entities/instructor/questions/questionAuthoring.types.ts](../../../../trellis-web/src/entities/instructor/questions/questionAuthoring.types.ts) · lines 6–34                                                                                                                         | Question revisions include keys; banks are keyed to courseSlug, not personal workspace ownership.                    |
| E36 | `trellis-web`                      | [src/entities/instructor/model/instructor.preview.ts](../../../../trellis-web/src/entities/instructor/model/instructor.preview.ts) · lines 26–91                                                                                                                                          | Demo persona capabilities and fixed academy/lab scopes control fixture access.                                       |
| E37 | `trellis-web`                      | [src/entities/identityAdmin/identityAdmin.fixtures.ts](../../../../trellis-web/src/entities/identityAdmin/identityAdmin.fixtures.ts) · lines 12–21                                                                                                                                        | Admin mock role catalogue has an instructor role with createCourses, distinct from backend seeded roles.             |
| E38 | `trellis-web`                      | [src/entities/identityAdmin/identityAdmin.fixtures.ts](../../../../trellis-web/src/entities/identityAdmin/identityAdmin.fixtures.ts) · lines 114–121                                                                                                                                      | Example instructor grant is academy scoped, not evidence of a backend global instructor role.                        |
| E39 | `trellis-web`                      | [src/entities/identityAdmin/identityAdmin.preview.ts](../../../../trellis-web/src/entities/identityAdmin/identityAdmin.preview.ts) · lines 44–54                                                                                                                                          | Mock recipient capability summary flattens active grants without a resource-context argument.                        |
| E40 | `trellis-web`                      | [src/entities/adminWorkspace/adminWorkspace.types.ts](../../../../trellis-web/src/entities/adminWorkspace/adminWorkspace.types.ts) · lines 25–51                                                                                                                                          | Organization/cohort/enrollment shapes exist in UI fixtures; this is not durable backend membership.                  |
| E41 | `trellis-web`                      | [src/entities/auth/auth.queries.ts](../../../../trellis-web/src/entities/auth/auth.queries.ts) · lines 57–68                                                                                                                                                                              | UI useCan reads flat current-user permissions and is explicitly not backend authorization.                           |
| E42 | `trellis-web`                      | [src/app/api/[...path]/route.ts](../../../../trellis-web/src/app/api/[...path]/route.ts) · lines 29–38                                                                                                                                                                                    | BFF drops browser-supplied internal principal headers; upstream bearer auth remains authoritative.                   |
| E43 | `trellis-web`                      | [src/features/admin/content/AdminQuestionFamilyPage.tsx](../../../../trellis-web/src/features/admin/content/AdminQuestionFamilyPage.tsx) · lines 21–41                                                                                                                                    | Admin-scoped family/variant comparison exists, not an educator variant-generation/assignment workflow.               |
| E44 | `trellis-web`                      | [src/features/learning/studio/course/StudioCoursesPage.tsx](../../../../trellis-web/src/features/learning/studio/course/StudioCoursesPage.tsx) · lines 19–55                                                                                                                              | Seeded teaching dashboard has a reusable generic empty state but not first-user onboarding.                          |
| E45 | `trellis-web`                      | [src/features/learning/studio/course/CourseDraftForm.tsx](../../../../trellis-web/src/features/learning/studio/course/CourseDraftForm.tsx) · lines 62–79                                                                                                                                  | Course form writes fixture provider; outside preview no backend create is called by this submission handler.         |
| E46 | `trellis-web`                      | [src/entities/instructor/groups/teachingGroups.types.ts](../../../../trellis-web/src/entities/instructor/groups/teachingGroups.types.ts) · lines 10–29                                                                                                                                    | Cohort relationship/revision and assignment snapshot vocabulary can be reused in later adapters.                     |
| E47 | `trellis-web`                      | [src/features/learning/studio/students/InstructorLearnerDetail.tsx](../../../../trellis-web/src/features/learning/studio/students/InstructorLearnerDetail.tsx) · lines 24–41                                                                                                              | Learner/progress view is demo-resource filtered; not personal-workspace authority.                                   |
| E48 | `trellis-ai`                       | [packages/trellis-rag/src/trellis_rag/retrieval.py](../../../../trellis-ai/packages/trellis-rag/src/trellis_rag/retrieval.py) · lines 22–44                                                                                                                                               | Retriever interface takes query/top_k, not an authenticated workspace or enrollment scope.                           |
| E49 | `trellis-ai`                       | [packages/trellis-rag/src/trellis_rag/store.py](../../../../trellis-ai/packages/trellis-rag/src/trellis_rag/store.py) · lines 105–114                                                                                                                                                     | In-memory search ranks all loaded chunks; it is a generic seam, not a product ACL implementation.                    |
| E50 | `trellis-ai`                       | [packages/trellis-rag/src/trellis_rag/model.py](../../../../trellis-ai/packages/trellis-rag/src/trellis_rag/model.py) · lines 18–43                                                                                                                                                       | Document/chunk metadata is arbitrary JSON, not a validated authorization grant.                                      |
| E51 | `trellis-ai`                       | [packages/trellis-sdk/src/trellis_sdk/client.py](../../../../trellis-ai/packages/trellis-sdk/src/trellis_sdk/client.py) · lines 22–37                                                                                                                                                     | Worker SDK uses configured bearer token; UI mode is not a credential.                                                |
| E52 | `trellis-ai`                       | [apps/notification-stats/src/trellis_notification_stats/action.py](../../../../trellis-ai/apps/notification-stats/src/trellis_notification_stats/action.py) · lines 19–39                                                                                                                 | Current sample worker counts notification events; no tutoring/membership authorization workflow.                     |
| E53 | `trellis-backend`                  | [trellis-identity/src/test/java/io/trellis/identity/application/usecase/registration/RegisterUseCaseTest.java](../../../trellis-identity/src/test/java/io/trellis/identity/application/usecase/registration/RegisterUseCaseTest.java) · lines 54–105                                      | Two existing registration unit cases rerun successfully.                                                             |
| E54 | `trellis-backend`                  | [trellis-identity/src/test/java/io/trellis/identity/application/usecase/profile/GetCurrentUserUseCaseTest.java](../../../trellis-identity/src/test/java/io/trellis/identity/application/usecase/profile/GetCurrentUserUseCaseTest.java) · lines 38–89                                     | Three existing current-user unit cases rerun successfully.                                                           |
| E55 | `trellis-backend`                  | [trellis-identity/src/test/java/io/trellis/identity/infrastructure/security/NativeTokenAuthenticationProviderTest.java](../../../trellis-identity/src/test/java/io/trellis/identity/infrastructure/security/NativeTokenAuthenticationProviderTest.java) · lines 26–49                     | One existing native-token rejection unit case rerun successfully.                                                    |
| E56 | `trellis-backend`                  | [trellis-app/src/test/java/io/trellis/app/security/RoleGrantTargetValidationTest.java](../../../trellis-app/src/test/java/io/trellis/app/security/RoleGrantTargetValidationTest.java) · lines 179–212                                                                                     | Existing HTTP test asserts unsupported/partial global scopes rejected and caller authorized first.                   |
| E57 | `trellis-backend`                  | [trellis-identity/src/main/resources/db/changelog/identity/001-native-identity.sql](../../../trellis-identity/src/main/resources/db/changelog/identity/001-native-identity.sql) · lines 6–16                                                                                              | Native user schema stores account status, not permanent teacher/student type, age or guardian eligibility.           |
| E58 | `trellis-web`                      | [src/entities/auth/auth.session.ts](../../../../trellis-web/src/entities/auth/auth.session.ts) · lines 44–65                                                                                                                                                                              | Session mutation is explicit token handling; simple area links do not call it.                                       |
| E59 | `trellis-backend`                  | [trellis-learning-content/src/main/java/io/trellis/learningcontent/infrastructure/persistence/CourseListQuery.java](../../../trellis-learning-content/src/main/java/io/trellis/learningcontent/infrastructure/persistence/CourseListQuery.java) · lines 45–59                             | List visibility uses explicit owner/status/grant predicates, not browser mode.                                       |
| E60 | `trellis-backend`                  | [trellis-identity/src/main/java/io/trellis/identity/application/view/AuthenticatedUser.java](../../../trellis-identity/src/main/java/io/trellis/identity/application/view/AuthenticatedUser.java) · lines 7–11                                                                            | Wire profile has ID/email/displayName/flat permissions, no scoped membership list.                                   |
