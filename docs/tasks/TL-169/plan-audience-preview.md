# Audience preview: view as learner, view as instructor, and dual-role accounts

Jira: [TL-169 — [IAM] Instructor Preview as Student — safe learner view switching](https://tama-nguyen.atlassian.net/browse/TL-169)

Status: **P0/P1 and W1/O1 implementation authorized, 2026-12-14; uncommitted review**.
Owner requested backend P0/P1 together with W1/O1 on web mocks, with no commits until review.
Decisions are recorded in [ADR 0012](../../adr/0012-audience-preview-and-resource-roles.md).
No Jira change is authorized. Inspected baselines: backend `8dce327` (branch `refactor/central-liquibase-changelog`),
web `5326b7f`. Owner scope added in the planning request: every successfully registered user holds
both the Learner and the Instructor role; an instructor of one course can be a learner of another;
an administrator can preview both other audiences.

## 1. Decision in one paragraph

Roles say **what a person may do in general**; the resource says **who they are here**. A user is an
instructor *of course A* and a learner *of course B*; there is no account-wide "mode". Preview is a
**server-side, audited, downscoping lens** over the caller's own identity: it never adds a
permission, never borrows another user's identity, and never writes to real learner data. A preview
is a short-lived `preview_session` row that the browser references on each request; the backend
intersects the caller's real permissions with the previewed audience, renders the same learner (or
instructor) projection real users get, and sends any learner-style writes to an isolated sandbox
that emits no events, grades, progress or notifications.

## 2. What exists today (verified in source)

| Area | Current behaviour | Consequence for this plan |
| --- | --- | --- |
| Native actor | `NativeActors.of` gives every native user exactly one role, `trellis.identity.default-role` (`learner`), in `config/identity.yml` | Dual roles need a list, not a second hard-coded role |
| System roles | `identity/008-platform-roles.sql` seeds `platform-admin`, `learner`, notification roles; **no `instructor`** | A new `instructor` system role is a new changeset |
| Course permissions | `CoursePermissions` has `course:read` and `course:manage` only; `learner` holds `course:read`; `platform-admin` holds both | No "create my own course" or "preview" capability exists |
| Course create | `CreateCourseUseCase` requires global `course:manage` | A self-service instructor cannot create a course without being given platform-wide management (TL-147 finding F1) |
| Course write | `CourseAccess.requireManageable` checks `course:manage` at `course:<id>` scope; owner alone is only a visibility rule (`CourseVisibility`) | Scoped grants already work: an owner grant at `course:<id>` is enough to manage that course and no other |
| Grants | `role_grant` supports subject, role, resource type/id, grantor, expiry; resolver applies global or exact-resource grants | Per-course instructor roles need no new engine |
| Request context | `RequestContext(actor, correlationId, traceId, locale, tenantId, requestTime)`; all use cases take `ctx` first | The lens fits as one more context value, visible to every use case and to GraphQL |
| Learning domain | Backend has `Course` (draft/active/archived) and video study; lessons, enrolment, attempts and grading are **not** in the backend yet (TL-151 owns attempts) | Learner preview of lessons/assessments lands when those projections exist; the lens and sandbox seams are built first |
| Web | `/learner-preview`, `/admin-preview` and the Studio `InstructorPreviewEnvironment` are **mock-data environments** gated by `MOCK_DOMAIN.AUTH`; `studio/assessments/[id]/preview` is a fixture-only response preview | The word "preview" is already taken by mocks. The runtime feature needs its own route and name, and the mock pages are reused as UI, not as the mechanism |

## 3. Role model for dual-role accounts

### 3.1 Three layers, kept separate

| Layer | Example | Stored as | Answers |
| --- | --- | --- | --- |
| Baseline capability (every active account) | `learner`, `instructor` | configured default roles of the native actor | "may I enrol in public courses?", "may I create a course of my own?" |
| Resource relationship | owner/co-instructor of course 42; learner enrolled in course 7 | scoped `role_grant` for teaching; enrolment row for learning (TL-151 roster) | "what am I in *this* course?" |
| Platform authority | `platform-admin` | stored global grant | "may I operate everything?" |

The UI's Learning / Teaching areas are navigation over these layers (TL-147), never a credential.

### 3.2 Concrete changes

1. **Default roles become a list.** Rename the property to `trellis.identity.default-roles`
   (`${TRELLIS_IDENTITY_DEFAULT_ROLES:learner,instructor}`), typed `List<String>`, classified in
   `SensitiveProperties`; `NativeActors` puts every entry in `Actor.roles`. Because native bearer
   authentication already requires `ACTIVE`, "registered successfully" means **email verified and
   active**: a pending account holds neither role. No row per user, so nothing to backfill and
   nothing to forget for accounts created by admin invitation (TL-127).
2. **New system role `instructor`** (changeset in `identity/` next to 008) with only
   `course:create`. It deliberately does **not** hold `course:manage`.
3. **New permissions** in `CoursePermissions`: `course:create` (global: may create a course owned by
   oneself) and `course:preview` (scoped: may open an audience preview of that course).
   `CreateCourseUseCase` requires `course:create` instead of `course:manage`; `platform-admin` keeps
   working because it receives `course:create` too.
4. **Owner grant on create.** In the same transaction as the insert, `CreateCourseUseCase` grants the
   new scoped role `course-owner` (`course:read`, `course:manage`, `course:preview`) at
   `course:<id>` to the creator, grantor = system. Reuse the identity grant port that `GrantRoleUseCase`
   uses (through `trellis-identity`'s published API or an app-facing port; no cross-module
   infrastructure access). A later `course-instructor` role (co-teacher, without archive/transfer)
   fits the same shape and is out of scope here.
5. **Visibility.** `CourseVisibility` keeps "owner sees own drafts"; write authority now comes from
   the scoped grant, so an owner can finally edit their own course without global management.
6. **Enrolling in a course you teach is refused** (`COURSE_ENROL_OWN_COURSE`, 409) once enrolment
   exists (TL-151). The instructor uses preview instead; this keeps rosters, statistics and exam
   integrity clean (TL-147 scenario E: a candidate must never hold key-reading permissions on the
   same assessment).
7. **Current user contract.** `GET /api/auth/me` stays the global view. Add
   `GET /api/me/capabilities?scope=course:<id>` (additive) returning the caller's effective
   permissions at that scope plus `relationship` (`OWNER`, `INSTRUCTOR`, `LEARNER`, `NONE`). The UI
   decides which buttons to show from this; the backend still checks every call.

### 3.3 Walkthrough: one account teaches and learns

The owner's target scenario, end to end, with who decides each step:

| Step | Action | Authority checked | Result |
| --- | --- | --- | --- |
| 1 | Lan registers and verifies email | account `ACTIVE` | baseline roles `learner` + `instructor`; no admin approval |
| 2 | Lan creates course A | `course:create` (global, from `instructor`) | A is a draft owned by Lan; `course-owner` grant at `course:A` |
| 3 | Lan edits and previews A as a learner | `course:manage`, `course:preview` at `course:A` | only A; no power over any other course |
| 4 | Lan publishes A and shares it (public catalogue, link or invite code, per section 8) | `course:manage` at `course:A` | A becomes visible to learners under its enrolment policy |
| 5 | Minh and Hoa enrol in A | `learner` + A's enrolment policy | enrolment rows; relationship `LEARNER` in A; Lan sees them on A's roster |
| 6 | Lan enrols in course B, taught by Minh | `learner` + B's enrolment policy | Lan is `LEARNER` in B, `OWNER` in A, at the same time and with the same login |
| 7 | Lan opens B's lessons and A's Studio in two tabs | per-request scope check | in B she sees only the learner projection (no keys, no roster); in A she keeps full owner rights |
| 8 | Minh tries to open A's Studio or B's answer keys as a learner | scope check | 404: being an instructor elsewhere gives nothing here |
| 9 | Lan tries to enrol in A | enrolment rule | refused (`COURSE_ENROL_OWN_COURSE`); she uses preview |

The role list answers "may this person create courses / enrol at all"; the relationship in each
course answers everything else. That is what lets the same account sit on both sides without a mode
switch.

### 3.4 Reference product: Azota

Azota (azota.vn) is a Vietnamese assessment platform whose users can be teacher and student on one
account, which is the owner's target. Observed on 2026-12-14 from two owner-supplied screenshots of
the same account and from the public guide (docs.azota.vn). We take its business workflow and
navigation, not its look: Trellis keeps its own design system.

| Azota behaviour | Evidence | Trellis decision |
| --- | --- | --- |
| One login, two screens: the account menu shows "Vào màn giáo viên" on the student screen and "Vào màn học sinh" on the teacher screen; the name in the header carries a "Học sinh" / "Giáo viên" subtitle; the student screen lives under `/student/...` | screenshots | Same pattern already exists in `LearningAccountMenu` (Learn / Teach plus current-area subtitle). Keep it as **area navigation**, never as an authorization mode |
| Teacher menu also offers "Bỏ quyền giáo viên" (give up teacher rights) | screenshot | **Not adopted.** TL-147 rejects a role-renunciation item. Offer "hide the Teaching area" as a personal preference later if wanted; rights stay with the account |
| Student home is task-first: greeting and "Bạn có N bài cần làm"; a "Cần làm" list (title, kind, class/teacher, deadline, "Làm bài"); self-practice generator "Tự học thôi!"; class feed "Bảng tin mới"; "Tiếp tục học" for courses | screenshot | Learning dashboard leads with due work across every class and course (see 5.1) |
| Teacher home groups tools: "Quản lý học tập" (Bài tập, Đề thi, Quản lý lớp, Quản lý giáo viên), "Nội dung & Công cụ" (Kho nội dung, Ngân hàng câu hỏi, Khóa học), "Tiện ích", "Truy cập nhanh" | screenshot | Teaching sidebar regrouped the same way (see 5.1); teacher management appears only in an organization context |
| Students join a class by link or QR from "Quản lý lớp"; a class toggle "Cho phép tự báo danh" lets unlisted students self-register, otherwise the teacher builds the roster first; an Azota account is required | guide | Owner decision 8: invite link/QR (+ code) per class, with an "open self-join" toggle; roster-only when off |
| An exam must be "Xuất bản" before use, then assigned to everyone with the link, to a class, or to selected students | guide | Assignment audience = public link / class / selected students, owned by TL-151 |
| Answer release "Cho xem đề thi và đáp án": Không / Khi làm bài xong / Khi tất cả thi xong; score visibility is a separate switch | guide | Release policy belongs to TL-151; preview offers "simulate results released" instead of changing it |
| Organization package: admins, teachers added by the admin, "Phân quyền cho giáo viên theo lớp" (teacher permissions per class); shared question banks with Owner / Editor / Viewer | guide | Confirms per-resource roles: our scoped grants per course/class, not account-wide roles |
| No teacher "preview as student" found in the guide; with one account a teacher can only see the student side through the student screen, as a real participant | guide (absence), screenshot | **Trellis improvement:** "Preview as student" on each course, class assignment and assessment, sandboxed (section 4) so a teacher's own try-out never lands in real results |

Preview scope therefore covers the resources a teacher actually checks: `course` first, then
`assessment` and `class assignment` once TL-151 owns them (the same `resource_type` column).

Why not a "learner mode / instructor mode" switch on the account or the token: it would either
grant teaching powers inside courses you study (unsafe), or force a logout/new token to switch
(the ticket and TL-147 reject both). Per-resource relationships make "instructor of A, learner of B"
fall out naturally.

## 4. Audience preview mechanism

### 4.1 Options considered

| Option | Verdict |
| --- | --- |
| **A. Fake "test student" account per course** (the Canvas approach) | Rejected. Reuses learner code paths, but the fake user is a real enrolment: every roster, statistic, leaderboard, notification and export must remember to exclude it, and one forgotten filter leaks into real grades. The ticket forbids affecting enrolment. |
| **B. Reduced-role token / account-wide role switch** | Rejected. Needs token re-issue, is not scoped to a course, and an admin "becoming" an instructor blurs audit. |
| **C. Client-only rendering of learner pages from instructor data** | Rejected. The instructor payload contains answer keys and drafts; hiding them in the browser is not authorization. |
| **D. Server-side preview session + downscoping lens + learner projection + sandbox** | **Chosen.** One identity, one session, scope-checked on every request, same projection as real learners, structurally isolated writes. |

### 4.2 Preview session

Table `preview_session` (identity module changeset; entity in
`trellis-identity/.../infrastructure/persistence/preview/`), Long id from its own sequence:

| Column | Meaning |
| --- | --- |
| `id` | Long, wire as decimal string |
| `user_id`, `user_session_id` | the real caller and their login session (plain ids, no FK; the session id is set from P2b); logout or single-session replacement (ADR 0009) ends the preview |
| `audience` | `LEARNER` or `INSTRUCTOR` (enum, `EnumType.STRING`) |
| `resource_type`, `resource_id` | the previewed scope, e.g. `course`, `42`; validated through the registered grant-resource lookup |
| `content_version` | `PUBLISHED` or `DRAFT` (see 4.5) |
| `started_at`, `expires_at`, `ended_at` | sliding TTL, default 2 h (`trellis.preview.ttl`), ended explicitly or by expiry |

Use cases (identity, `application/usecase/preview/`): `StartPreviewUseCase`, `EndPreviewUseCase`,
`GetPreviewUseCase`, `PurgeExpiredPreviewsUseCase` (scheduled, like session purge). Start and end are
`@Audited` (`preview.started`, `preview.ended`) and `@SecurityAudited`; start is `@RateLimited` per
actor. REST: `POST /api/previews`, `GET /api/previews/{id}`, `DELETE /api/previews/{id}`.

### 4.3 Who may start which preview

| Caller | `LEARNER` audience | `INSTRUCTOR` audience |
| --- | --- | --- |
| Course owner / co-instructor | own course: yes (`course:preview` at scope) | not needed (they are the instructor) |
| Learner enrolled in the course | no | no |
| Any other user | no; answers 404, never 403 | no |
| `platform-admin` | any course (`course:preview` via global grant) | any course, **read-only** |

### 4.4 The lens on every request

- The browser sends `Trellis-Preview` (`HttpHeaderNames.PREVIEW_SESSION`) with the preview id. A
  platform-web filter resolves it through a new platform SPI `PreviewLensResolver` (implemented by
  identity, the same seam style as `PermissionResolver`) and puts an immutable `PreviewLens`
  (`id`, `audience`, `scope`, `contentVersion`) into `RequestContext` (`ctx.preview()`; new field,
  `Optional`-returning accessor, builder support). GraphQL gets it through the existing context
  wiring.
- Resolution fails closed: unknown, expired, ended, other user's, or other login session's preview →
  `PREVIEW_NOT_ACTIVE` (410) and the UI leaves preview. The resolver also re-checks
  `course:preview`, so a removed co-instructor loses preview on the next request.
- `DefaultAuthorizationService.decide` under a lens returns
  `real permissions(scope) ∩ audience permissions`, and denies any scope outside the previewed
  resource. Intersection only: a lens can never grant what the caller lacks.
- Defence in depth: `OutboxWriter.append` and learner-side audit/notification writers throw
  `PREVIEW_SIDE_EFFECT_FORBIDDEN` when `ctx.preview()` is present, so a forgotten branch fails loudly
  instead of emailing real learners or moving a leaderboard.
- Responses under a lens carry `Cache-Control: private, no-store`.

### 4.5 What the learner sees

- **One learner projection.** Learner reads (`GetLearnerCourseUseCase`, later lesson/assessment
  delivery from TL-151) build `Learner*View` records through the `application/mapper` of the
  aggregate. These records have **no answer-key, rubric or instructor-note fields at all**, so a
  preview cannot leak them by construction. Real learners and preview call the same use case; only
  the authorization path differs (enrolment for real learners, lens for preview).
- **Version selector.** `PUBLISHED` shows exactly what enrolled learners see; `DRAFT` lets the
  owner check unpublished changes before publishing. Real learners only ever get `PUBLISHED`.
- **Results.** Preview attempts follow the assessment's release policy; the banner offers
  "simulate results released" so the instructor can check feedback without changing the policy.

### 4.6 Sandbox for learner-style writes

Attempts, answers, progress and practice in preview go through the **same domain model and grader**
(pure domain, TL-151: no duplicate engine) but a different port adapter chosen by the use case when
`ctx.preview()` is present:

- `preview_attempt` / `preview_progress` tables keyed by `preview_session_id`, deleted with the
  session (`ON DELETE CASCADE`) and by the purge job.
- The preview adapters do not depend on `OutboxWriter`, notification, leaderboard or gradebook ports
  (ArchUnit rule: `..persistence.preview..` must not depend on outbox/notification packages).
- Real queries never read preview tables, so no "exclude test data" filter is needed anywhere.
- "Reset preview" deletes the sandbox rows of that session.

### 4.7 Admin "view as instructor"

The `INSTRUCTOR` audience for an administrator renders the instructor workspace of that course with
the permissions of `course-owner` intersected with the admin's own. It is **read-only**: under an
`INSTRUCTOR` lens every non-safe method answers `PREVIEW_READ_ONLY` (403). An administrator who
needs to change the course does so as themself, outside preview, so the audit trail says who acted.
Previewing **a specific real user's** account (impersonation) is out of scope; if it is ever needed
it is a separate break-glass feature with consent, reason and time box.

## 5. Web (trellis-web)

- **Name and route.** Runtime preview lives at `/[locale]/preview/[previewId]/...` and reuses the
  learner (or Studio) page components inside a `PreviewViewerProvider`. It is distinct from the
  mock environments `/learner-preview` and `/admin-preview`, which stay fixture-only.
- **Data.** `entities/preview/` (`preview.api.ts`, `preview.queries.ts`, `preview.constants.ts`).
  Learner entity hooks read the viewer from context, include `previewId` in their query keys (no
  cache mixing with the user's own learning) and pass it to `http.ts`, which sets the
  `Trellis-Preview` header. No new fetch client.
- **Entry points.** Studio course header: "Preview as learner" (version selector). Admin course
  detail: "Preview as learner", "Preview as instructor". Shown from `/api/me/capabilities`; hiding
  is UX only.
- **Banner.** Sticky, `z-sticky`, not dismissible: audience, course, version, "Reset", "Exit
  preview". Exit calls `DELETE /api/previews/{id}` and returns to the stored origin. On 410 the
  banner says the preview ended and offers the way back.
- **Navigation safety.** Refresh keeps the preview (id in the URL, session on the server). Back
  navigation out of `/preview/...` leaves the screen but the session lives until exit or TTL; a
  link to a resource outside the previewed course is not rendered and would 404. Logout ends every
  preview server-side.
- **Area switch vs preview.** The Learning / Teaching switch (TL-147) goes to the user's *own*
  dashboards; preview is always about *one course* and always shows the banner. They never mix.
- **States and copy.** Five screen states; vi/en/zh; mock handlers for `/api/previews` so the flow
  works with `NEXT_PUBLIC_MOCK_DOMAINS`.

### 5.1 Navigation of the two areas (Azota-informed)

The current `LearningShell` instructor sidebar lists sixteen entries, several pointing at fixed demo
records (`STUDIO_COURSE`, `ASSESSMENT_DRAFT`). Regroup both areas by the job the user is doing:

| Area | Group | Entries (existing route where one exists) |
| --- | --- | --- |
| Learning | – | Home: due work ("Cần làm") across classes and courses, continue learning, class feed · My courses · My classes (+ "Join a class" by link/QR/code) · Assignments & tests · Catalog · Messages |
| Learning | Self-study | Practice (practice modes, study packs: the "Tự học" equivalent) · Progress · Notes & bookmarks · Study plan |
| Teaching | – | Home: grading waiting, sessions today, quick create (course, class, test) · Messages |
| Teaching | Teaching management | Classes (roster, invite link/QR, self-join toggle) · Assignments · Tests & sessions · Grading · Learners |
| Teaching | Content & tools | Courses (Studio) · Question bank · Resources · Workbooks |
| Teaching | Reports | Analytics · Certificates |
| Teaching | Organization (only in an organization context) | Teachers · Organization classes |

- Every Teaching list row (course, assignment, test) gets a "Preview as learner" action; the
  Studio course header keeps the primary one.
- The account menu keeps Learn / Teach with the current-area subtitle and gains no role-renunciation
  item. On phones the same switch sits in the account menu (TL-147 finding F3).
- First Teaching visit shows an empty personal state with the three quick-create actions, not a
  seeded demo persona.
- This regrouping is web-only work. It belongs with the TL-147 shell changes; listed here so the
  preview entry points land in the right places.

### 5.2 "My overview": one dashboard for both sides of the account

**Gap.** Today each area has its own home and nothing shows both: `/learn` renders
`LearningDashboardPage` (continue learning, stats, recommendations, achievements; learner only), and
`/studio` renders `StudioCoursesPage`, which is a course list rather than a dashboard. A user who
teaches course A and studies course B has no single place that says "this is what you study, this
is what you teach, this is what needs you today". Azota also stops at two separate homes.

**Decision: add one new screen, keep the two area homes.** The area dashboards answer "what next in
this area"; the new screen answers "where am I what". Merging teaching widgets into `/learn` would
blur the area boundary this plan relies on, so they stay separate and link to each other.

| Item | Decision |
| --- | --- |
| Route and name | `/[locale]/(protected)/home`, title "Tổng quan" / "My overview"; feature `features/overview/pages/OverviewPage` with `sections/` |
| Who lands here | Default destination after login and the logo link for signed-in users. The account menu gets "Tổng quan" above Learn / Teach. The sidebar "Home" of each area still opens that area's dashboard |
| Admin | Same screen plus a third "Administration" card linking the admin portal when the caller holds the admin portal permission (TL-125). No admin data on this screen |

Sections, top to bottom (one column on phones, 375 px first):

1. **Greeting and status line.** Name, date in `APP_TIME_ZONE`, one sentence built from counts:
   "N việc cần làm hôm nay: X bài cần nộp, Y bài chờ chấm".
2. **Today ("Cần làm").** One agenda merging both sides, sorted by deadline, each row tagged
   **Học** or **Dạy**: assignments/tests due as a learner; submissions waiting for grading, sessions
   starting today and drafts with failed publish preflight as an instructor. A row opens its own area
   screen. Capped at a few rows with "See all" per side.
3. **Two side-by-side cards, "Học tập" and "Giảng dạy".**
   - Học tập: course to continue (progress), due count, classes joined, weekly progress; actions
     "Join a class" (link/QR/code) and "Open Learning".
   - Giảng dạy: my courses by status (draft / published / archived), classes and active learners,
     waiting grading; quick create course, class or test; "Preview as learner" on the most recent
     course; "Open Teaching".
4. **"My roles" list.** Every course or class the user is attached to, with the relationship:
   Owner, Instructor, Learner, or Organization member, plus status and last activity. This is the
   direct answer to "which parts am I a learner in and which am I a teacher in". Filter by
   relationship; keyset paged.
5. **Empty states that onboard.** Nothing taught yet: "Create your first course or class" (no admin
   approval, TL-147). Nothing studied yet: "Join a class with a code" and "Browse the catalogue".
   Both empty: one welcome block offering both paths.

Data and contracts:

- GraphQL, because it is a composed UI read model (AGENTS.md, decision T12), sent as **one
  document** with fields each owned by its module, so no module composes another's data:
  `myLearningOverview`, `myTeachingOverview`, `myAgenda(first, after)` and
  `myRelationships(relationship, first, after)`, all in `trellis-learning-content` (it owns courses,
  and later classes/enrolment with TL-151). Each resolver calls a read use case
  (`GetMyTeachingOverviewUseCase` and so on) with `@Transactional(readOnly = true)`.
- Every value is about the caller only: summaries are counts and the caller's own items; no other
  learner's name appears except in grading rows the instructor may already open. Counts are SQL
  aggregates and the agenda/relationships are keyset pages in the database, never loaded whole or
  looked up per row.
- Teaching ownership comes from the `course-owner` grants of 3.2 (joined through
  `GrantScopeSql`), learning from enrolment once TL-151 exists. Until then the learning card, the
  agenda's learner rows and the Learner relationships come from the web mock only.
- The overview is never rendered under a preview lens; `ctx.preview()` present → the fields answer
  `PREVIEW_NOT_ALLOWED`.

Web build order (mock first, per the web mock-ui skill): fixtures for a user who teaches two courses
and studies one, a brand-new user, and an admin; five screen states per section; vi/en/zh; then
swap to the generated GraphQL documents when the backend fields exist.

## 6. Delivery phases

### 6.0 Rules for every phase

- **Nothing starts until the owner says "implement phase X".** Approving decisions in section 8
  only updates this plan.
- **Current owner override (2026-12-14)**: implement P0/P1 and W1/O1 together, verify their exit
  criteria, then leave all changes uncommitted for review. Other phases remain unauthorized.
- **Commits**: one theme each, roughly 5–20 files, each one compiles; docs (this plan, ADR, task
  README, `docs/how/breaking-changes.md`) go into the code commit they describe. The commit lists
  below are the intended grouping, not a promise of exact file counts.
- **Branches**: one per repository, named after the owning ticket, e.g.
  `feat/TL-169-audience-preview` in trellis-backend and trellis-web. A phase moved to another
  ticket (P1 to TL-147, O1–O3 to a new ticket) moves to that ticket's branch.
- **Verification order** (AGENTS.md): `./gradlew spotlessApply`, then the targeted tests, then
  `./gradlew build`. Web: the full gate in trellis-web AGENTS.md. Contract changes: export, then
  `pnpm codegen` in web and the Python SDK generator, committed together.
- **Tests**: the cases in section 7 are written only if the owner authorizes them (decision 6).
  Without that, the exit criteria are checked by the existing guardrail suites plus the manual
  checks listed per phase, and the report says what was not covered.

### 6.1 Dependency map and tracks

```text
P0 decisions + ADR
 ├─ Track A (backend roles)   P1a ─ P1b ─ P1c
 │                                         │
 ├─ Track B (preview)                P2a ─ P2b ─ P3a ─────────────── P4 (after TL-151) ─ P5b
 │                                                  │                                     │
 ├─ Track C (web, mock first)  W1 nav ─ O1 overview mock ─ P3b preview UI mock ─ P3c runtime ─ P5a admin mock
 │                                                                     │
 └─ Track D (overview runtime)                               O2 (after P1c) ─ O3 (after TL-151)
                                                                                      │
                                                                         V release verification
```

Track C can run beside Tracks A and B from day one because it uses the web mock backend. Track B
starts after P1b because the preview permission and owner grant come from it.

### 6.2 Phase cards

#### P0 — Decisions and ADR (docs, 2 h)

- **Goal:** freeze the choices that code depends on.
- **Work:** owner answers section 8; write ADR 0012 "Audience preview and per-resource roles"
  (amends ADR 0002): baseline roles from configuration, scoped owner grants, preview as a
  downscoping lens, sandbox isolation, no impersonation. Update this plan and the README.
- **Exit:** ADR status Accepted; no open decision blocks P1 or P2.
- **Commit:** folded into the first P1 commit (docs are never a commit of their own).

#### P1a — Every active account is learner + instructor (backend, 3–4 h)

- **Goal:** a verified account holds both baseline roles; nothing else changes yet.
- **Work:**
  - `IdentityProperties`: `defaultRole` → `defaultRoles` (`List<String>`, comma-separated);
    `config/identity.yml` key `default-roles: ${TRELLIS_IDENTITY_DEFAULT_ROLES:learner,instructor}`
    with a comment; `SensitiveProperties` classification; `NativeActors.of` puts every entry in
    `Actor.roles`.
  - Changeset `identity/010-instructor-role.sql`: system role `instructor`, no permission yet.
  - Comments that name `default-role` (learning-content 005, dev seed 001) stay as applied history;
    new text goes in the new changeset only (applied changesets are immutable).
  - `docs/how/breaking-changes.md`: the environment variable is renamed; operators who set
    `TRELLIS_IDENTITY_DEFAULT_ROLE` must switch.
- **Exit:** a dev user signing in natively carries both roles; a `PENDING_VERIFICATION` account is
  still refused; `ConfigClassificationTest` and `ContextLoadTest` pass.
- **Check:** sign in as `reader@example.test`, call `GET /api/auth/me`, roles include `instructor`.
- **Commit:** `feat(identity)!: give every active account the learner and instructor roles` (with
  ADR 0012, plan and README).

#### P1b — Self-service course creation and ownership (backend, 4–6 h)

- **Goal:** an instructor creates a course and manages only that course.
- **Work:**
  - `CoursePermissions`: add `CREATE = "course:create"`, `PREVIEW = "course:preview"`.
  - Changeset `learning-content/006-course-owner-role.sql`: system role `course-owner`
    (`course:read`, `course:manage`, `course:preview`); `instructor` → `course:create`;
    `platform-admin` → `course:create`, `course:preview`.
  - Platform SPI `io.trellis.platform.security.authz.ResourceGrantWriter`
    (`grantSystemRole(ctx, subject, role, scope)`, `Propagation.MANDATORY`), implemented in identity
    over `RoleGrantStore`; learning-content depends only on the platform interface (no access to
    identity's application layer, ArchUnit stays green).
  - `CreateCourseUseCase`: `@RequiresPermission(anyOf = CoursePermissions.CREATE)`; after
    `courseRepository.create`, grant `course-owner` at `course:<id>` in the same transaction;
    audit action unchanged.
  - Existing rows: if the first deployment has happened, a changeset grants `course-owner` to every
    `course.owner_id` (explicit `INSERT ... SELECT`, idempotent); otherwise only dev seed data needs it.
- **Exit:** user X creates course A → can update/activate/archive A, gets 404 on B's draft and 403
  on B's writes; a failure in the grant rolls back the course; global `platform-admin` behaviour
  unchanged.
- **Check:** `ArchitectureTest`, `AspectOrderingTest`, course authorization suites already
  authorized (TL-117) still pass after updating their create expectation.
- **Commit:** `feat(learning-content): let instructors create and own their courses`.

#### P1c — Capabilities and relationships for the UI (backend + contracts, 2–3 h)

- **Goal:** the web can ask "what am I in this course" instead of guessing.
- **Work:** `GetMyCapabilitiesUseCase` (identity, read-only): effective permissions at a scope
  through `PermissionResolver`, plus `relationship` derived from the role granted at that scope
  (`course-owner` → `OWNER`; `LEARNER` arrives with enrolment). `GET /api/me/capabilities?scope=`;
  scope parsed with `EntityIds`. Export contracts; `pnpm codegen`; Python SDK regeneration.
- **Exit:** owner of A gets `OWNER` + `course:manage` at A and `NONE` at B; unknown scope type → 400.
- **Commit:** `feat(identity): expose the caller's capabilities at a resource scope` (contracts,
  generated web and SDK files included).

#### P2a — Preview session store and API (backend, 5–7 h)

- **Prerequisite:** the [linked principals plan](plan-linked-principals.md) (L0–L3), so `user_id`
  references one `users` row for every kind of account.
- **Goal:** a preview can be started, read, ended and expires, with audit.
- **Work:**
  - Changeset `identity/011-preview-session.sql`: table, own sequence, **no foreign keys** (owner
    rule, ADR 0004/0013; `user_id` and `user_session_id` are plain ids, the latter NULL for an OIDC
    caller and not set yet), index on `(user_id) WHERE ended_at IS NULL`, working rollback. Nothing
    cascades: logout and single-session replacement end previews, the purge job deletes finished rows.
  - Domain `identity/domain/preview/PreviewSession` (immutable, `end(now)`, `isActive(now)`,
    `slide(now, ttl)`), enums `PreviewAudience`, `PreviewContentVersion` in `api/dto`.
  - Entity, repository and adapter in `infrastructure/persistence/preview/`.
  - Use cases in `application/usecase/preview/`: `StartPreviewUseCase` (`@RateLimited` on the
    controller, `@RequiresPermission` on `course:preview` at the target scope through an explicit
    `authorizationService.require`, `@Audited preview.started`), `GetPreviewUseCase`,
    `EndPreviewUseCase` (`preview.ended`), `PurgeExpiredPreviewsUseCase` (scheduled, like session
    purge).
  - Errors in `IdentityErrorCode`: `PREVIEW_NOT_ACTIVE` (410), `PREVIEW_SCOPE_INVALID` (400),
    `PREVIEW_NOT_ALLOWED` (409). `PREVIEW_READ_ONLY` and `PREVIEW_SIDE_EFFECT_FORBIDDEN` belong to
    P2b, where the platform modules raise them.
  - Only `LEARNER` can be started; `INSTRUCTOR` answers `PREVIEW_NOT_ALLOWED` until P5b. Starting
    the same audience, resource and content version again returns the active preview; with
    `max-active-per-user` other previews open, a new start is `PREVIEW_NOT_ALLOWED`. A caller without
    the scope's preview permission, or a missing resource, gets 404.
  - Config `trellis.preview.ttl` (PT2H) and `trellis.preview.max-active-per-user` (3), classified.
  - `PreviewController`: `POST /api/previews`, `GET /api/previews/{id}`, `DELETE /api/previews/{id}`.
  - `LogoutUseCase` and the single-session replacement end the caller's previews explicitly (there
    is no cascade).
- **Exit:** start/get/end round trip; another user's id answers 404; expired answers 410; logout
  ends previews; audit rows for start and end.
- **Commit:** `feat(identity): add audience preview sessions` (this commit).

#### P2b — The lens on every request (common, platform, platform-web, events; 5–7 h)

- **Goal:** a request carrying a preview id is authorized through the lens, and side effects are
  impossible.
- **Work (as built; owner-approved decisions of 2026-12-15 override the first draft of this card):**
  - `trellis-common`: `PreviewLens` record (`id`, `audience`, `scope`, `contentVersion`);
    `PreviewAudience` and `PreviewContentVersion` moved here from identity `api/dto` so identity, the
    platform and the web edge share one vocabulary (wire names unchanged); `RequestContext` carries
    the lens (`preview()` returns an `Optional`, builder support, `withPreview`);
    `HttpHeaderNames.PREVIEW_SESSION = "Trellis-Preview"`. A context without a lens behaves as before.
  - Session binding (fixes the P2a gap): bearer authentication finds the live `user_session` first
    and then its user, and the native `Actor.UserActor` carries `loginSessionId` (null for OIDC).
    `StartPreviewUseCase` records it, and the resolver rejects a preview whose `user_session_id` is
    set and differs from the caller's current login.
  - `trellis-platform`: SPI `PreviewLensResolver` (takes the raw header value and returns the lens or
    throws, no `Optional`), SPI `AudiencePermissionResolver`. `DefaultAuthorizationService.decide`
    under a lens denies every scope other than the lens scope (the global scope included) and, at the
    lens scope, returns the caller's real permissions intersected with the audience's. A lens never
    adds a permission.
  - `trellis-identity`: `ResolvePreviewLensUseCase` fails closed with `PREVIEW_NOT_ACTIVE` (410) when
    the preview is malformed, unknown, another user's, ended, expired, bound to another login, owned
    by an account that is no longer `ACTIVE`, or its owner no longer holds the scope's preview
    permission (re-checked through `PreviewScopes`). The sliding expiry is written only when less than
    `ttl` minus one minute remains. `RoleAudiencePermissions` gives `LEARNER` the permissions
    `role_permission` holds for the `learner` role (read per decision, not memoised per request);
    `INSTRUCTOR` holds nothing until P5b.
  - `trellis-platform-web`: the header is resolved where `RequestContext` is built (REST factory and
    the GraphQL interceptor, which reuses it); a request without the header never calls the resolver.
    Under any lens every unsafe HTTP method is `PREVIEW_READ_ONLY` (403) except `/api/previews` (so a
    preview can be ended) and `/api/graphql`, where a `PreviewReadOnlyInstrumentation` refuses every
    mutation field. P4 will relax this for its sandbox endpoints. Responses carry
    `Cache-Control: private, no-store`; counter `trellis.preview.lens.requests{audience}`.
  - `trellis-platform-events` and `trellis-platform`: `OutboxWriter.append` and `AuditRecorder` throw
    `PREVIEW_SIDE_EFFECT_FORBIDDEN` (500) under a lens; audit actions starting `preview.` are exempt.
    Both new codes are in `PlatformErrorCode`; GraphQL maps them through their category.
  - `trellis-learning-content`: the course list ignores the caller's grants under a lens, so a list
    shows nothing (the list is SQL and never asks the authorization service per row).
  - No contract change: the OpenAPI document and generated clients are unchanged.
- **Exit:** with a valid lens, a scope outside it is 404; a lens never adds a permission the
  caller lacks; an outbox append under a lens fails; requests without the header behave exactly as
  before (all existing suites green, `NotificationFlowTest` included). Covered by `PreviewLensTest`.
- **Commits:** `aa355a6` `feat(common): carry an audience preview lens in the request context`;
  `09a2d22` `feat(platform): authorize requests through an audience preview lens`; `test(app)` for
  `PreviewLensTest` and these docs (this commit).

#### P3a — Learner course projection (learning-content, 4–5 h)

- **Goal:** one read model for real learners and learner preview.
- **Lens facts from P2b:** `Trellis-Preview: <id>` makes every unsafe method 403 `PREVIEW_READ_ONLY`
  (except `/api/previews`); every scope other than the lens scope is denied, global included, so
  `GET /api/courses` is empty and a global `@RequiresPermission` (for example `video-study:use`)
  is denied. At the lens scope the permissions are the caller's own intersected with the
  `learner` role's rows in `role_permission`. A preview is bound to the native login session
  that started it; logout ends it.
- **Check first:** which permission reads a course at course scope and whether `learner` holds it
  in `role_permission`. If not, add a learner read permission, seeded to `learner` by a new
  changeset; never widen the lens. A seed is data: the DBML changes only with the schema.
- **Findings (built):** `course:read` already reads a course at course scope and `learner` holds it
  in `role_permission` (`learning-content-005`), so no permission or seed was added and the lens
  stays as it is. A course has no separate published snapshot (`version` is only the optimistic
  concurrency counter), so `PUBLISHED` means status `ACTIVE`, else 404; `DRAFT` returns the current
  row in any status. Without a lens the projection is `ACTIVE` only, even for the owner.
- **Work:** `LearnerCourseView` (learner-visible fields only: no owner, grants or manage-only
  fields), `CourseMapper.toLearnerCourseView`, `GetLearnerCourseUseCase`
  (`@Transactional(readOnly = true)`) authorizing at course scope with an explicit decision (404,
  never 403). Without a lens a real learner sees `ACTIVE` only (a draft is 404). A `LEARNER` lens
  on the course: `PUBLISHED` returns the published state, 404 if never published; `DRAFT`
  returns the current draft. A lens on another course is 404 (P2b). `GET /api/learn/courses/{code}`.
  Export contracts, regenerate the npm and Python packages; the web snapshot and the ai SDK
  follow in their own commits.
- **Exit:** owner with a DRAFT lens reads the draft; owner with a PUBLISHED lens on a never-published
  course gets 404; a real learner gets 404 on a draft and 200 on an active course; a lens on
  another course gets 404; the response field set has no manage-only field (JSON assertion).
- **Commit:** `feat(learning-content): add the learner course projection used by preview`.

#### P3b — Preview UI on the mock backend (web, 5–6 h)

- **Goal:** the whole preview journey works with `NEXT_PUBLIC_MOCK_DOMAINS`.
- **Start after TL-114 is merged:** it rewrites `http.ts`, the BFF proxy and the auth session, so
  P3b builds on that.
- **Work:** `entities/preview/` (types from generated contracts, `preview.constants.ts`,
  `preview.api.ts`, `preview.queries.ts`); the `Trellis-Preview` header is set per request
  through an `http.ts` option, never global state, so the user's own requests never carry it;
  query keys under a separate `previewKeys(previewId)` root, so nothing lands in `/learn`
  caches; `PreviewViewerProvider`; route group
  `app/[locale]/(protected)/preview/[previewId]/` rendering learner course pages that call only
  lens-compatible endpoints (P3a's `GET /api/learn/courses/{code}`); sections that need a
  global-scope endpoint (video study) show "not available in preview", not an error;
  `PreviewBanner` (audience, course, version, exit; the 410 state means ended or expired and
  links back to Studio; exit is `DELETE /api/previews/{id}` then the Studio course page); mock
  domain `preview` per the mock-ui skill (fixtures, constants, 404 not 403 for another user's
  preview); i18n namespace in vi/en/zh.
- **Exit:** enter → refresh → back → exit works; the user's own `/learn` cache is untouched; 375 px
  width holds; lint rules (`no-raw-fetch`, i18n, colours) pass.
- **Commit:** `feat(preview): add the learner preview journey on the mock backend`.

#### P3c — Preview UI on the real backend (web, 2–3 h)

- **Goal:** the same journey against P2/P3a. After P3a and P3b.
- **Work:** switch to generated REST functions; entry points "Preview as learner" in the Studio
  course header and the `StudioCoursesPage` row menu, shown when `/api/me/capabilities` for
  `course:<id>` includes the preview capability (if the capabilities contract lacks it, add it in
  the backend first as a contract change); contract version check; bundle budget.
- **Exit (e2e on an isolated stack, in the browser):** the owner previews their own draft; another
  user has no entry point and the direct URL ends on 404/410; refresh and back keep or end the
  preview correctly; logout ends it; no request outside preview carries the header.
- **Commit:** `feat(preview): connect learner preview to the backend`.

#### P4 — Preview sandbox for attempts and progress (backend + web, 6–10 h, after TL-151)

- **Goal:** trying an assessment in preview never touches real data.
- **Work:** `preview_attempt` / `preview_progress` tables keyed by `preview_session_id` with
  cascade; ports with a real and a preview adapter, chosen in the use case from `ctx.preview()`;
  the same domain grader; `POST /api/previews/{id}/reset`; ArchUnit rule that preview persistence
  does not depend on outbox, notification, gradebook or leaderboard packages; preview scope types
  `assessment` and `class-assignment`; "simulate results released" flag on the lens; web banner
  reset and result view.
- **Exit:** a preview attempt leaves real attempt, grade, progress, enrolment, outbox and
  notification tables unchanged; reset empties the sandbox; double submit in preview gives one
  result.
- **Commits:** backend `feat(learning-content): isolate preview attempts in a sandbox`; web
  `feat(preview): try assessments in learner preview`.

#### P5a — Admin entry points on the mock (web, 2 h)

- **Goal:** admin course detail offers "Preview as learner" and "Preview as instructor".
- **Work:** admin mock course detail actions; `INSTRUCTOR` audience renders Studio pages with
  every action disabled and a read-only banner.
- **Commit:** grouped with P5b's web part if under five files.

#### P5b — Admin instructor lens on the backend (backend + web, 2–4 h, after TL-125)

- **Goal:** the read-only instructor view works for real administrators.
- **Work:** start-preview rule for `INSTRUCTOR` audience (admin only); Studio read endpoints honour
  the lens; web switches the admin actions to the runtime API.
- **Exit:** admin reads any course's Studio view; every write answers `PREVIEW_READ_ONLY`; a
  non-admin asking for the `INSTRUCTOR` audience gets 404.
- **Commit:** `feat(preview): let administrators view a course as its instructor`.

#### W1 — Navigation regroup (web, 4–6 h, with TL-147)

- **Goal:** the sidebars of 5.1 and the account menu entry for the overview.
- **Work:** `LearningShell` nav groups for both areas, organization group only in an organization
  context, no fixed demo-record links; `LearningAccountMenu` adds "Tổng quan"; mobile drawer and
  account menu carry the area switch; empty first Teaching visit.
- **Exit:** every nav entry reaches a screen; phone and desktop; i18n parity.
- **Commit:** `feat(learning): regroup learning and teaching navigation`.

#### O1 — "My overview" on the mock (web, 6–8 h)

- **Goal:** the `/home` screen of 5.2 with fixtures.
- **Work:** `features/overview/pages/OverviewPage` and `sections/` (status line, today agenda,
  learning card, teaching card, my roles, onboarding empty states, admin card); fixtures for a
  teacher-and-learner, a brand-new user and an admin; post-login redirect to `/home`; logo link.
- **Exit:** the three fixture users each read correctly; five screen states per section; 375 px.
- **Commit:** `feat(overview): add the my-overview dashboard on the mock backend`.

#### O2 — Overview, teaching side, on the backend (backend + web, 6–10 h, after P1c)

- **Goal:** real data for the teaching half and the Owner/Instructor relationships.
- **Work:** GraphQL schema `graphql/learning-content/overview.graphqls`; use cases
  `GetMyTeachingOverviewUseCase`, `ListMyAgendaUseCase` (teaching rows), `ListMyRelationshipsUseCase`;
  SQL aggregates and keyset pages through `GrantScopeSql`; resolvers refuse a lens
  (`PREVIEW_NOT_ALLOWED`); export contracts; web GraphQL document and codegen.
- **Exit:** counts match the course table for the owner; no N+1 (one query per field); the
  learning half still shows mock data behind a clear flag.
- **Commits:** backend `feat(learning-content): expose the caller's teaching overview`; web
  `feat(overview): load the teaching overview from the backend`.

#### O3 — Overview, learning side (backend + web, 4–6 h, after TL-151)

- **Goal:** learning overview, due rows and Learner relationships from enrolment and attempts.
- **Commit:** `feat(learning-content): expose the caller's learning overview` and the matching web
  switch.

#### V — Release verification (all repos, 3–4 h)

- **Goal:** prove the security properties end to end before the feature flag opens.
- **Work:** run the section 7 matrix (or the manual equivalent); e2e on web: enter, refresh, back,
  logout during preview, expired preview, admin read-only; check audit rows; update the task README
  with commit SHAs; Jira comment with branch and PR only if the owner authorizes it.
- **Exit:** every acceptance criterion of TL-169 mapped to evidence in the README.

### 6.3 Estimates by track

| Track | Phases | Estimate |
| --- | --- | --- |
| Decisions | P0 | 2 h |
| Roles (A) | P1a–P1c | 9–13 h |
| Preview core and learner preview (B, C) | P2a–P3c | 21–28 h |
| Sandbox (after TL-151) | P4 | 6–10 h |
| Admin lens | P5a–P5b | 4–6 h |
| Navigation | W1 | 4–6 h |
| Overview | O1–O3 | 16–24 h |
| Verification | V | 3–4 h |

TL-169's own 12–20 h covers roughly P2a–P3c (it underestimates them). P1 also unblocks TL-147
personal teaching and may move there; W1 belongs with TL-147; O1–O3 are owner scope beyond TL-169's
acceptance and may get their own ticket. No Jira change is made by this plan.

### 6.4 Suggested order

1. P0, then P1a + P1b (backend) while W1 and O1 run on the web mock.
2. P1c, P2a, P2b (backend), with P3a in parallel; P3b waits for TL-114, then P3c.
3. P3a, then P3c: learner preview of courses is usable end to end.
4. O2 and P5a/P5b as capacity allows.
5. P4 and O3 once TL-151 lands; V before opening the feature.

## 7. Verification

The ticket's acceptance requires positive and negative tests across web and backend. AGENTS.md
(decision T5) forbids new feature tests unless the owner asks, so the owner must confirm before
these are written. Proposed backend cases (one behaviour each, real Postgres):

- A new active user can create a course and manage only that course; a pending user cannot.
- User X owns course A and is enrolled in course B: manages A, cannot manage B, cannot enrol in A.
- Owner starts a learner preview of A: gets the learner projection with no key fields; preview of B
  answers 404; a request with the lens to another course answers 404.
- A preview attempt changes no real progress, grade, enrolment, outbox row or notification.
- Expired, ended, foreign-user or foreign-session preview ids answer 410; logout ends previews.
- Admin instructor lens: reads succeed, every write answers `PREVIEW_READ_ONLY`.
- Removing the co-instructor grant ends their preview on the next request.

Web: e2e enter → refresh → back → exit, and logout during preview; phone width 375 px.

## 8. Decision record for the current implementation

The implementation request adopts the recommended choices for P0: configured native baseline
roles; published-by-default plus draft preview; read-only administrator instructor lens; two-hour
sliding preview TTL and session-owned sandbox retention; no enrolment in courses one teaches;
private/invite-first access; regrouped navigation; `/home` as landing. Preview/enrolment decisions
are architectural direction for later phases, not features shipped in P1. P1 and W1/O1 stay indexed
under TL-169 without moving Jira issues. Existing authorized tests are maintained; the request does
not add authorization for the proposed new section 7 feature suites.

Original decision prompts (retained for review):

1. Default roles from configuration for every active account (recommended), or stored grants per
   user so teaching can be revoked individually? Recommendation: configuration now; add an account
   restriction later if a user must lose teaching.
2. Allow `DRAFT` preview, or published only? Recommendation: both, published by default.
3. Admin instructor lens read-only (recommended) or allowed to act?
4. Preview TTL (recommended 2 h sliding) and sandbox retention (deleted with the session).
5. Forbid enrolling in a course you teach (recommended).
6. Authorize the test cases in section 7.
7. Keep P1 in TL-169 or move it to TL-147 / a new ticket.
8. How other users join a user-created course (step 4 of 3.3). Recommendation, following Azota
   (3.4): **private by default**, joined through a class invite link/QR/code; a per-class "open
   self-join" toggle (Azota's "Cho phép tự báo danh") lets anyone with the link join, otherwise only
   the teacher's roster may; listing in the public catalogue is a later opt-in that may need
   content review. The enrolment table and invite lifecycle belong to TL-151/TL-147, not to this
   ticket.
9. Adopt the regrouped navigation of 5.1 (web, with TL-147).
10. "My overview" (5.2): confirm a new `/home` screen as the post-login landing (recommended) rather
    than adding teaching widgets to the existing `/learn` dashboard, and which ticket owns O1–O3.

## References

- [ADR 0002 authorization model](../../adr/0002-authorization-model.md),
  [ADR 0004 persistence](../../adr/0004-persistence-jpa.md),
  [ADR 0009 single active session](../../adr/0009-single-active-session.md),
  [ADR 0011 central changelog](../../adr/0011-central-liquibase-changelog.md)
- [TL-147 unified account audit](../TL-147/13-unified-learning-teaching-account-audit.md) (findings F1, F3, F5; scenario E)
- [TL-124 admin and instructor grants](../TL-124/plan-admin-instructor-realtime.md) (authorization contract)
- Jira: [TL-125](https://tama-nguyen.atlassian.net/browse/TL-125) admin access,
  [TL-151](https://tama-nguyen.atlassian.net/browse/TL-151) assessment runtime and attempts

## Naming rule (owner, 2026-12-14)

Do not use the word "summary" in new type, method, field or schema names. A list row is a
`<Aggregate>ListItemView` built by `to<Aggregate>ListItemView` (TL-169 renamed `CourseSummary`
and `NotificationSummary`, the latter also in the GraphQL schema as `NotificationListItem`);
composed read models are "overview".
