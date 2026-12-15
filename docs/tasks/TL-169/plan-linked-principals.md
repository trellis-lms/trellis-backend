# Linked principals: one `users` row per principal, linked by id

- Task: [TL-169](README.md). Branch and PR: `feat/TL-169-audience-preview`, PR 16 (owner decision,
  2026-12-15: no separate task or PR).
- Status: **accepted; implementation authorized by the owner 2026-12-15, implemented** (done: L0, N1, N2, L2, L3, L4; L1
  withdrawn by the owner). Decisions D1–D5 are settled and recorded in
  [ADR 0013](../../adr/0013-linked-principals.md). Owner decision 2026-12-15: **no foreign key
  constraints in the database**; a typed id column is the link and relations are declared in DBML only.
- Inspected baseline: backend `4fd61e1`. Nothing has been deployed, so baseline changesets may be
  edited (ADR 0010).

## 1. Problem and decision

The schema has no foreign keys (ADR 0004, unchanged). The deeper cause is that external principals (OIDC
users and services) have no row at all, only a string such as `oidc-user:<64 hex>`. Every "who" column is
therefore `VARCHAR(200)`, and no id can name a person.

**Decision:** every user or service that can own data or hold a grant has one `users` row.
`user_identity` records how an external principal signs in. "Who" columns become a `BIGINT` id of a
`users` row, with no constraint: the application validates the id and DBML draws the relation.

Alternatives considered: nullable `user_id` + `external_subject_id` on `role_grant` (fixes one table);
database foreign keys (first built as L1, then withdrawn by the owner for a simpler schema); a `principal` supertype (one more table and join, no extra
guarantee we need); one grant table per resource type; a generated `user_id` column. Only the
`principal` supertype also links external principals, at a higher cost.

## 2. What must not change: preview and dual roles

This section is the gate for every phase. The backend preview session, lens and sandbox do not exist
yet (P2 onward); the parts marked "live" do.

| Behaviour | State | How it is preserved |
| --- | --- | --- |
| One account teaches course A and studies course B | live | Roles, permissions and scopes are untouched; only the storage of "who" changes |
| Creating a course grants `course-owner` at `course:<id>` in the same transaction | live | `ResourceGrantWriter` keeps `MANDATORY`; a failed grant still rolls back the course |
| `GET /api/me/capabilities` and the `OWNER` relationship | live | Same response; owner still derives from the exact-scope grant, not from `course.owner_id` |
| `learner` + `instructor` defaults | live | Native accounts only (ADR 0012). Having a `users` row never implies them |
| Preview is a downscoping lens, never impersonation | planned | The caller stays the real user; no "learner" or "instructor" user row is ever created |
| Admin previews both audiences; instructor lens is read-only | planned | `course:preview` and its global grant are untouched |
| Sandbox is isolated from real progress | planned | `preview_*` rows reference `preview_session`, never `video_learner` or other real progress |

Two specific traps:

1. **OIDC users gaining default roles.** `InternalUserResolver` passes any decimal id to
   `NativeActors.of`, which adds the defaults. Once OIDC users have decimal ids, `X-User-Id` would
   silently make them learner + instructor. It must check for a `user_identity` row first.
2. **Owners losing access.** `course.owner_id`, `role_grant.user_id` and `Actor.id()` must change in
   the same commit; a mixed state hides courses from their owners.

Order: finish this plan before P2a, so `preview_session.user_id` is created as the id of a `users` row.
P2a keeps its planned changeset number, `identity/011-preview-session.sql`.

## 3. Target schema

```text
users ──< user_identity            external sign-in (OIDC user or service)
  ├─── user_credential             native password
  ├──< user_session, user_session_history, user_action_token
  ├──< role_grant >── role ──< role_permission
  ├──< course.owner_id
  ├──< notification.author_id, notification.published_by
  └─── video_learner ──< video_practice_answer
```

### 3.1 `users` and `user_identity` (edit `identity/001-user.sql`)

- `users.type VARCHAR(16) NOT NULL`, `CHECK (type IN ('USER', 'SERVICE'))` (D6: `USER` is a person,
  `SERVICE` is an automated program).
- `users.email` becomes nullable and stays unique. Null means "no native login email". An OIDC email
  is stored on the identity only, so a matching email neither collides with nor links to a native
  account (ADR 0003 forbids automatic linking).

```sql
CREATE TABLE user_identity (
    id          BIGINT       DEFAULT nextval('user_identity_id_seq') PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id),
    kind        VARCHAR(16)  NOT NULL,          -- USER or SERVICE
    issuer      VARCHAR(512) NOT NULL,
    external_id VARCHAR(255) NOT NULL,          -- token subject, or client id of a service
    email       VARCHAR(320),
    created_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_user_identity_external UNIQUE (issuer, kind, external_id),
    CONSTRAINT ck_user_identity_kind CHECK (kind IN ('USER', 'SERVICE'))
);
CREATE INDEX ix_user_identity_user ON user_identity (user_id);
```

A claim longer than its column is rejected as invalid credentials; it is never truncated, because
truncation could merge two principals.

### 3.2 `role_grant` (edit `identity/007-role-grant.sql`)

`subject_type` and `subject_id` are replaced by `user_id BIGINT NOT NULL` (the id of a `users` row);
`role_id` is the id of a `role` row. Unique key and upsert target:
`(user_id, role_id, scope_type, scope_id)`. It still leads with the subject, so permission checks
keep an index-backed lookup.

### 3.3 Relation catalogue (DBML only, no constraint)

| Column | Points at | Note |
| --- | --- | --- |
| `user_credential.user_id`, `user_action_token.user_id` | `users` | |
| `user_session.user_id`, `user_session_history.user_id` | `users` | Accounts are disabled, not deleted, so history keeps its user |
| `role_permission.role_id`, `role_grant.role_id` | `role` | |
| `role_grant.user_id` | `users` | |
| `course.owner_id` | `users` | `BIGINT`, nullable: null = created by the system actor, which holds no grant today either |
| `notification.author_id`, `notification.published_by` | `users` | `BIGINT`, nullable for the same reason |
| `video_learner.user_id` | `users` | Replaces `subject`; stays unique |
| `video_transcript.video_source_id` | `video_source` | |
| `video_transcript_translation.transcript_id`, `video_translation_request.transcript_id` | `video_transcript` | |
| `video_transcript_translation.contributed_by_learner_id`, `video_practice_answer.learner_id` | `video_learner` | |
| `video_practice_answer.transcript_id` | `video_transcript` | Already nullable |
| `preview_session.user_id` | `users` | `preview_session.user_session_id` has no relation: live sessions are purged |

None of these is a database constraint. A wrong id is not stopped by the database: the application
validates it (a grant to a missing user is rejected by the API), accounts are disabled rather than
deleted, and no production code deletes a referenced row. The relations are declared in DBML to draw the
diagram.

**Columns that are not an id of one table**, each with a `--comment` saying why:

- `audit_event`, `security_event`, outbox/inbox, idempotency: records that outlive or precede the row.
- `user_session_history.session_id` / `replaced_by_session_id`: live sessions are purged.
- `role_grant.scope_id`: may name any resource type; application validation stays.
- `granted_by`, `updated_by`, `changed_by`: also hold values such as `system` or `liquibase:dev-seed`.
- `notification_stats`: an event projection that can be rebuilt; its counter belongs to Python.

### 3.4 Module boundary

Another module may store the id of a `users` row. Java may not reach into identity: no import of identity
entities or repositories, no JPA `@ManyToOne`, no joins to identity tables outside the published
`GrantScopeSql`. `users.id` becomes a published key of the identity module.

## 4. Runtime behaviour

### 4.1 Actor ids

`Actor.id()` stays a `String` but is the decimal `users.id` for every user and service. Roles,
permissions and `IdentityOrigin` from the token are unchanged. System and anonymous actors have no row.

### 4.2 First external sign-in

1. The JWT is validated exactly as today (signature, issuer, audience, expiry).
2. `JwtActorMapper` passes issuer, kind, external id and display claims to a new platform SPI,
   `ExternalPrincipalResolver`, implemented by identity. No implementation available means the
   request is rejected, as `InternalKeyFilter` already does for its resolver.
3. Known identity: return its user id. `DISABLED` is rejected, which is a new ability for OIDC users.
4. Unknown identity: in one short transaction insert `users` (`ACTIVE`, email null) and
   `user_identity`, and append the audit event `identity.user-provisioned`.
5. Two concurrent first requests: the unique key lets one win; the loser's transaction rolls back
   entirely, then it re-reads. No orphan `users` row remains.

Resolution happens during authentication, before any preview lens, so it is never a preview side
effect. Cost: one indexed read per JWT request, the same class of cost as native bearer today. No
cache, so disabling an account applies to the next request.

### 4.3 Internal key (`X-User-Id`)

Accepts the decimal id. A user with a `user_identity` row resolves with `OIDC` origin and no roles,
as today. A native `USER` keeps the defaults; a `SERVICE` account gets none (D1). The encoded `oidc-user:` form is no longer accepted.

### 4.4 Grants API

Paths and field names stay. `subjectId` is now always a decimal user id; `subjectType` is checked
against `users.type` on create and derived from it on read. An external principal must have signed
in once before it can receive a grant (decision D2).

### 4.5 Locking

`UserJpaRepository.lockById` stays `FOR UPDATE`. Without foreign keys a child insert takes no lock on
`users`, so sign-in, refresh, password reset and token issuance keep serializing on the user row as before.
(The `FOR NO KEY UPDATE` change made for L1 was reverted with the keys.)

## 5. Phases

Commits: one theme, roughly 5–20 files, each compiling and green. L3 may exceed 20 files because the
id switch cannot be split safely.

### L0 — Record the decision

- New `docs/adr/0013-linked-principals.md` (first named `...-and-foreign-keys`), amending 0003 (external
  rows) and 0006 (encoded ids, "no native row"). It does not amend 0004.
- Update AGENTS.md "Grant targets", the database-design skill and the preview plan's P2a note.
- Commit: `docs(adr): link every principal to a users row`.

### N1 — Use `learner` everywhere in the backend

- `ResourceRelationship.STUDENT` becomes `LEARNER`; ADR 0012 wording follows. Name map and
  exceptions: section 9.
- Export contracts; regenerate the npm package and Python SDK sources.
- Exit: full build green; a sweep for `student` finds only the exceptions of 9.2.
- Commit: `refactor(platform)!: name the learning relationship LEARNER`.

### N2 — Use `learner` in trellis-web and trellis-ai

- After N1, on their existing branches (PRs 19 and 8). Web: contract pin and generated types, then
  routes, folders and identifiers, then copy in the three locales. trellis-ai: regenerated SDK only.
- Exit: the full web gate, including `i18n:check` and `budget:check` (two route keys in
  `scripts/budget.json` change name, not size); ai `ruff`, `mypy` and `pytest`.

### L1 — Foreign keys that need no type change (withdrawn)

Built as `9c876c1` (foreign keys inside each module, `FOR NO KEY UPDATE`, `ForeignKeyGuardrailTest`) and
withdrawn by the owner decision of 2026-12-15 in the commit `refactor(app): link tables by id without
foreign key constraints` (this commit, the one after `dca625f`), which removes the constraints, the guardrail
test and the lock change. Nothing of L1 remains in the code.

### L2 — External identities get a row

- `users.type`, nullable email, `user_identity`; entity, repository, resolver and audit event.
  `Actor.id()` still returns the encoded id, so behaviour does not change yet.
- Exit: first sign-in creates one user; a repeat creates none; concurrent first sign-ins create one;
  an OIDC email equal to a native email creates a separate account.
- Commit: `feat(identity): give external principals a users row`.

### L3 — Switch ids and link grants and owners (atomic)

- Schema: `role_grant`, `course.owner_id`, `notification.author_id`/`published_by`,
  `video_learner.user_id` become the typed id of a `users` row, with no constraint; simplify the owner backfill in `learning-content/006`; dev seeds 001/002.
- Code: `JwtActorMapper`, `InternalUserResolver`, `GrantSubject`, `GrantTargetValidator`,
  `GrantScopeSql`, `RoleGrantRepository`, `RolePermissionRepository`, `JpaRoleGrantStore` and entity;
  course, notification and video-learner domain, entities and list queries.
- `notification.published` keeps `publishedBy` as a required string taken from the actor, not from
  the now nullable column, so a system publisher still yields a valid event.
- `SERVICE` accounts resolve without default roles (D1).
- Remove `OidcPrincipalIdEncoder` once unused, and the legacy mapping scripts (D3).
- Test fixtures create real users instead of invented subject strings.
- Exit: section 2 verified; contracts exported and compared; breaking-changes entry written.
- Commit: `feat(identity)!: link grants and ownership to users`.

### L4 — Documentation and final check

- `security-remediation.md`, backend architecture, module READMEs. The untracked
  `docs/architecture/database.dbml` and `database.sql` belong to the owner: regenerate only if asked.
- Full `./gradlew build`; PR 16 description updated when the owner approves it.
- Done: review fixes `ffc0bce` (grant subject type derived once; reader docs), documentation in the
  `docs(identity): describe linked principals` commit.

## 6. Verification

Existing suites keep their current expectations: `CourseAuthorizationTest`, `RoleGrant*Test`,
`OidcIdentityIsolationTest`, `InternalKeySecurityTest`, `SingleActiveSession*`, `NotificationFlowTest`,
`ArchitectureTest`, `PersistenceGuardrailTest`. An assertion changes only where this plan changes the
contract (encoded ids), and the change is listed in the review.

New feature tests, approved through D4:

1. Creating a course yields `OWNER` in capabilities; another instructor gets none.
2. A failing owner grant leaves no course.
3. An OIDC user gets no default roles, by JWT or by `X-User-Id`.
4. Concurrent first sign-ins create one user and one identity.
5. Equal emails on native and OIDC accounts stay separate.
6. A disabled OIDC user is rejected.
7. A grant to a missing user is rejected by the API. The database does not check it, so there is no direct-SQL test.

Also run `EXPLAIN (ANALYZE, BUFFERS)` on the `GrantScopeSql` list query before and after L3 with the
same seeded volume. The global check must stay an InitPlan and the scoped ids a hashed subplan.

## 7. Impact

| Area | Effect |
| --- | --- |
| Local databases | Must be recreated: edited baselines change Liquibase checksums |
| REST/GraphQL shape | N1 renames the capabilities value `STUDENT` to `LEARNER`; the L phases expect no field change; `checkApiContracts` decides |
| REST values | OIDC principals appear as decimal ids instead of `oidc-user:...` (breaking-changes entry) |
| Events | Schemas unchanged; OIDC ids inside payloads become decimal |
| trellis-ai | SDK regenerated by N2; already sends a decimal `X-User-Id` |
| trellis-web | Rename in N2, including `/studio/students`; no change from the L phases |
| PR 16 | Grows considerably; review it commit by commit |

Rollback before deployment: revert L3, L2, then N1 (with N2), and recreate local databases. After the
first deployment this plan's method no longer applies: it would need additive changesets and a
reviewed data migration.

## 8. Decisions

The owner delegated D1–D4 on 2026-12-15 ("choose what fits the business best"). D5 is the owner's
own request from the same message.

| # | Decision | Business reason |
| --- | --- | --- |
| D1 | `SERVICE` accounts get no default roles; the dev transcript worker keeps only `transcript-worker` | A machine neither studies nor teaches, and a leaked internal key should not be able to create courses |
| D2 | An external principal signs in once before it can receive a grant | Nobody knows the OIDC subject before that. Adding instructors or learners by email belongs to the later invitation/enrolment work |
| D3 | Remove the legacy principal mapping scripts, `OidcPrincipalMigrationTest` and `PrincipalMigrationFixtures` | They map string ids that no longer exist, and nothing was deployed |
| D4 | Write the seven tests of section 6 | They protect course ownership, which preview depends on |
| D5 | One word for a person who studies: `learner`, replacing `student` in all three repositories (section 9) | Every account can study on its own (video, library, review) without joining a class; `learner` covers both cases and pairs with `instructor` |
| D6 | `users.type` values are `USER` and `SERVICE`, not `HUMAN` | One vocabulary with `ActorType`, `GrantSubjectType`, `user_identity.kind` and the API's `subjectType`; done before L3 as its own commit |

## 9. Vocabulary: `student` becomes `learner`

Owner decision, 2026-12-15. Both words are in use: the role, tables and most code say `learner`,
while the capabilities contract says `STUDENT` and Studio says `/studio/students`.

### 9.1 Size

Counted case-insensitively in tracked files on 2026-12-15:

| Repository | Files with `student` | Lines | Notes |
| --- | --- | --- | --- |
| trellis-backend | 13 | 73 | Code: one enum value; the rest is generated contracts and docs |
| trellis-web | 66 | 195 | 13 of the files are docs |
| trellis-ai | 1 | 1 | Generated SDK |

The opposite direction would touch 329 web files and rename the role, the tables and configuration.
This is a rename only: no permission, rule or screen behaviour changes in these commits.

### 9.2 Name map

| Today | Becomes |
| --- | --- |
| `ResourceRelationship.STUDENT`, `relationship: "STUDENT"` | `LEARNER` |
| Preview audience `STUDENT` (planned, no code yet) | `LEARNER`; the feature is "preview as learner" |
| Web routes `/studio/students`, `/studio/students/[learnerId]` | `/studio/learners`, `/studio/learners/[learnerId]` |
| `ROUTES` key `studioStudents`, `StudentsPage`, `studio/students/` folder, other `student*` identifiers | `studioLearners`, `LearnersPage`, `studio/learners/`, `learner*` |
| Message keys `students`, `studentsPage`, `student` | `learners`, `learnersPage`, `learner` |
| English copy "student" | "learner" |
| Vietnamese copy | Always "học viên"; also replaces "người học", "học sinh" and the untranslated "Students" / "No students yet" |
| Chinese copy | Always "学员"; also replaces "学生", "学习者" and the same untranslated strings |

Each string is reviewed in context; none is replaced blindly. If two identifiers in one scope would
collide after the rename, the more specific name is chosen by hand.

**Kept on purpose:** the role `learner` and everything already using it; the Jira title "Preview as
Student"; descriptions and quotations of other products (Azota, Canvas); historical task plans and
their file names.

### 9.3 What breaks

- `GET /api/me/capabilities` declares `LEARNER` instead of `STUDENT`. The backend returns only
  `OWNER` or `NONE` today, so no live response changes, but generated client types do.
- Saved links to `/studio/students` stop working. The web app is not deployed, so no redirect is added.

The contract change goes into `docs/how/breaking-changes.md`.
