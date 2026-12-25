# TL-213: public exam link and guests

Phase 10. A teacher turns on a link for an exam round; anyone who opens `/t/<code>` can take it, signed in as
themselves or as a guest who types a name. Sources: SRS v0.7 UC-066 (REQ-066-01 to 05), RULE-15, REQ-072-04; roadmap
§4.9 and §6 decisions 9 and 16; Jira TL-213. Read against backend `bd52ccb4`. "Decision" marks a choice the sources
leave open. `A/` is `trellis-assessment/src/main/java/io/trellis/assessment/`.

## 1. Rules
**The link**
- G1. Off by default. Only the round's owner turns it on, off or replaces it, in draft, scheduled or open state. No
  reason is asked and the round's version does not change, so an open settings form is not refused.
- G2. The code is 6 characters from the invite-code alphabet, from a secure random source. Lookup ignores case, spaces
  and dashes. Turning off and on again keeps the code; "replace" makes a new one.
- G3. Decision: a retired code is kept and never given to another round, so an old printed QR cannot open someone
  else's exam.
- G4. For a new person, an unknown, retired or switched-off code gives the same 404 with the same body. A working code
  says `NOT_YET` (draft shows no time, scheduled shows the opening time), `OPEN`, or `CLOSED` (closed, cancelled,
  archived). No state shows questions or the number of takers.
- G5. The summary holds only the title, the teacher's display name, window, duration, attempts allowed, question count
  and the rules to know before starting: full screen, the leave limit and whether a result can open at hand-in. Every
  viewer reads them in every state. Leaving the page is always recorded, so the web page always says so; the summary
  has no field for it.

**Who takes it**
- G6. Signed in: they take it as themselves, one seat per person whichever door they used. A class student keeps their
  seat, attempts and restriction. A non-member gets a seat marked `LINK`, joins no class, and finds the round in their
  own assignments and results.
- G7. The round's owner only previews: no participant, no attempt.
- G8. Signed out: name required (trimmed, one line, 1 to 80, no control characters), email optional (trimmed, lower
  case, ordinary syntax, at most 254). The system never emails a guest. The hint asks for a name the teacher will know.
- G9. The page offers "Sign in" above the guest form. Decision: a class student who continues signed out is a separate
  guest; the system never matches people by name or email, because both are unverified.
- G10. Two guests with one name are two seats. The teacher tells them apart by email, else by hand-in time, else by
  start time. The guest form never says a name is already used, which would tell strangers who is taking the exam.

**The guest key**
- G11. The server issues 32 random bytes when the guest is created, stores only the SHA-256 and returns the key once.
  It is never in a URL, a page, a log, an audit row, an outbox message or the idempotency store.
- G12. Decision: the web server keeps it in an HttpOnly cookie per link code. Page scripts cannot read it, and Safari
  deletes script-written storage after 7 days without a visit. Life 400 days, the browsers' limit.
- G13. A missing, wrong or cleared key, another guest's attempt and another round's attempt all give the same 404.
- G14. Same browser: the guest returns to the same running attempt, answers and deadline after closing it. Another
  device or cleared data: no way back, not even with the same name and email. The start and receipt pages say so. The
  teacher still has the paper.
- G15. "Not you?" on the page lets the next person on a shared computer start. It warns that the previous person's paper
  can no longer be opened here, then replaces the cookie. The previous paper is not deleted or handed in.

**Attempts**
- G16. Window, duration, deadline, 30 s grace, attempts, autosave, leaves, hand-in, automatic marking and release are
  the student rules, run by the same code. Attempts are counted per seat.
- G17. A person can use another browser and be a new guest. The share dialog says attempts cannot be enforced for
  guests. Decision: no device fingerprint and no "one per address"; both block honest classmates and collect more data
  about minors.
- G18. Link off or replaced while people work: seated people reload, save, hand in and later read the result through
  the code they used. Off: nobody starts a new attempt, even with attempts left. Replaced: a seated guest may use the
  remaining attempts through the old code; new people need the new code. A guest who opens the new code is a new person.
- G19. Closing, cancelling and archiving act on guests as on students.
- G20. A guest who signs in or signs up keeps the paper as a guest. It is not moved to the account. While this browser
  holds a running guest attempt, the page returns to it even when signed in.

**Results and the teacher's side**
- G21. A guest reads the result by opening the same link in the same browser, with exactly the parts a student would
  see. Before release it says "handed in, waiting". Works while the link is off, until the data is cleared.
- G22. Guests and link takers appear in participants, papers, grading and release with a "Guest" or "Via link" badge.
  The owner can restrict, restore, alias, void, mark and release them. Reminders skip guests, and the dialog says how
  many were skipped. Guests get no inbox items (REQ-072-04).
- G23. Decision: the gradebook lists guests in the round's rows, figures and export, with no class. A class filter
  leaves them out, and they never count in a class average or in "not handed in".
- G24. The teacher's hand-in notice for a guest carries the round's name, not the guest's, because inbox rows would
  outlive the 12 months.

**Limits**
- G25. Per address: code lookups 120/min and 1,200/h; new guests 60/min and 600/h (several classes of one school share an address). Decision: a class of 50 behind one
  address can start within a minute, and 1,200 lookups an hour against 887 million codes finds nothing useful.
- G26. Decision: at most 500 guests per round, checked at the first start and not counting restricted ones, so a
  teacher can clear spam and go on.
- G27. Attempt writes 120/min per guest, not per address. No captcha (Jira). Limits answer 429 with `Retry-After`.

**Personal data**
- G28. The start page says, before the name field, what is kept (name, email, device, network address, leaving the
  page), who sees it and for how long.
- G29. Twelve months after the round closes or is cancelled, clear the guest's name, email, key hash, alias, network
  addresses and devices. The paper, answers and score stay as "Guest". The result can no longer be opened by the guest.
- G30. Decision: a round that never closes clears each guest 12 months after that guest's last activity.
- G31. Decision: the owner can clear one guest's details early, for a parent who asks. Same effect as G29, cannot be
  undone, recorded without the name. Refused while that guest's attempt is running.
- G32. A guest row that never started an attempt is not a participant and is deleted after one day.

**Conflicts, and which side wins**

| Conflict | Winner |
|---|---|
| Email "to send the result" (Jira, BF C10, web copy) or no email sent (SRS REQ-066-02) | SRS |
| Email 120 characters (web mock) or 254 (SRS) | SRS |
| Guest id made in the browser (web mock) or by the server (REQ-066-04) | SRS |
| Switched-off code is "not found" (066-01) or seated people continue (066-03) | Both: 404 for new people, open with the key (G18) |
| Guest data kept while the round exists (old decision) or 12 months (REQ-066-05) | SRS |
| "Deleting a round deletes its guest data" (roadmap §4.9), but no delete exists | Nothing to build; G29 to G31 cover it |
| Audience is classes or chosen students (065-02) or "an exam needs no class" (SRS data table) | 065-02 until the owner answers; slice 7 |

## 2. Data
Changesets `012` to `015` in `trellis-app/src/main/resources/db/changelog/schema/assessment/`: the new tables, the seat
columns with unchecked constraints, their validation, then the guest indexes built concurrently (partial, `where guest_id
is not null`). No foreign keys (ADR 0004).

```sql
-- columns are NOT NULL unless marked null
exam_round_link                         -- one row per code ever issued
  id bigint pk, round_id bigint, code varchar(6), enabled boolean, created_by bigint, created_at timestamptz,
  retired_at timestamptz null           -- set by "replace"
  ux (code); ux (round_id) where retired_at is null
  ck: not (enabled and retired_at is not null); code matches the alphabet

exam_round_guest
  id bigint pk, round_id bigint, link_id bigint, created_at timestamptz, last_seen_at timestamptz,
  name varchar(80) null, email varchar(254) null, token_hash char(64) null,
  cleared_at timestamptz null
  ux (token_hash); ix (round_id, id)
  ck: (cleared_at is null) = (name is not null); (cleared_at is null) = (token_hash is not null)
  ck: cleared_at is null or email is null

exam_round_participant, exam_attempt
  student_id drop not null; guest_id bigint null
  ck: num_nonnulls(student_id, guest_id) = 1             -- add NOT VALID, then VALIDATE
exam_round_participant
  entry varchar(16) not null default 'AUDIENCE', ck in ('AUDIENCE','LINK'); ck: guest_id is null or entry = 'LINK'
  ux (round_id, guest_id)
exam_attempt
  ux (round_id, guest_id, number); ux (round_id, guest_id) where state = 'RUNNING'; ix (guest_id, round_id)
exam_round_event: guest_id bigint null; ck: num_nonnulls(student_id, guest_id) <= 1
```

- The existing unique keys on `student_id` stay: Postgres treats nulls as distinct, so guests do not collide there and
  `ON CONFLICT (round_id, student_id)` keeps working.
- No backfill. After the first guest attempt the old release cannot run without removing guest rows; say so in the notes. The rollback of `013`
  refuses while a guest holds a seat.
- Decision: no `users` row for a guest. It would reach sign-in, admin lists, inbox and capabilities, and outlive G29.

## 3. API
| Method and path | Caller | Does |
|---|---|---|
| `GET /api/exam-rounds/{id}/link` | owner | `{code, enabled}` or 404 when never turned on |
| `PUT /api/exam-rounds/{id}/link` `{enabled}` | owner | on or off; makes the code the first time |
| `POST /api/exam-rounds/{id}/link/replacement` | owner | retires the code, returns a new one, keeps on/off |
| `GET /api/me/exam-links/{code}` | signed in | summary, `viewer` = `OWNER`, `NEW`, `SEATED`, own assignment line |
| `POST /api/me/exam-links/{code}/attempts` | signed in | starts or returns the running attempt; then the existing `/api/me/attempts/...` |
| `GET /api/guest/exam-links/{code}` | public, key optional | summary, `viewer` = `NEW` or `SEATED`, own attempts |
| `POST /api/guest/exam-links/{code}/guests` `{name, email}` | public | 201 `{key}`, once |
| `POST /api/guest/exam-links/{code}/attempts` | key | starts or returns the running attempt |
| `GET /api/guest/exam-links/{code}/attempts/{id}` | key | the paper |
| `PUT .../{id}/answers`, `POST .../{id}/hand-in`, `POST .../{id}/leaves` | key | as for students |
| `GET .../{id}/result` | key | as for students |
| `GET .../{id}/pictures/{mediaId}` | key | short-lived picture address |
| `DELETE /api/exam-rounds/{id}/guests/{guestId}/details` | owner | G31 |

- The key travels in `X-Trellis-Guest-Key`. The code in the path lets the web server pick the right cookie.
- Creating the guest and starting are two calls on purpose. If the first answer is lost, the unused row is swept
  (G32) and the teacher never sees a ghost paper. Starting is safe to repeat through the seat's row lock.
- Neither call uses `@Idempotent`: its store keeps the result, which would hold the raw key.
- Teacher responses carry `studentId` and `guestId`, exactly one set, plus `entry` and `email` (guests).
  Requests with `studentIds` also take `guestIds`; the alias path gets a guest twin. A nullable `studentId` is
  breaking: entry in `docs/how/breaking-changes.md`, contracts exported, web types regenerated.
- New errors in `AssessmentErrors`: link not found (404), guest limit reached (409), link closed to new attempts (409),
  guest attempt running (409, G31). The other cases reuse the attempt errors.

## 4. Backend changes
**The heart: `Taker`.** `A/domain/round/model/Taker.java`, a value holding a student id or a guest id. It replaces
`Long studentId` wherever a seat is meant, including map keys, so the compiler finds each place. These assume a
signed-in student today:

| Area | Files |
|---|---|
| Attempt use cases | `A/application/attempt/usecase/{StartAttempt,GetAttempt,SaveAnswers,HandInAttempt,RecordLeaves}UseCase`, `A/application/grading/usecase/GetAttemptResultUseCase` (`@RequiresPermission` always refuses anonymous; `Caller.ownerId`; start's idempotency key uses the actor) |
| Attempt support | `A/application/attempt/support/{PaperAccess,AttemptPictureAccess}`, `A/application/support/Caller`, `A/web/rest/MyAttemptController` |
| Domain | `A/domain/attempt/model/ExamAttempt`, `A/domain/round/model/RoundParticipant`, `A/domain/grading/model/ReleaseChoice` |
| Ports | `AttemptRepository` (`lockRunning`, `countOf`, `lockOfStudents`, `ofStudent`, `hasPaperWith`), `RoundRepository` (`lockParticipant`, `markStarted`, `saveParticipant`, `invalidateParticipant`, `participationOf`, `participantIdsOf`, `givenTo`, `record`), `RoundStandingQueries` |
| Persistence | `A/infrastructure/persistence/attempt/{ExamAttemptEntity,ExamAttemptJpaRepository,JpaAttemptRepository,AttemptEntityMapper}`, `.../round/{ExamRoundParticipantEntity,ExamRoundParticipantJpaRepository,ExamRoundEventEntity,JpaRoundRepository,RoundStandingJpaRepository,JpaRoundStandingQueries,RoundEntityMapper}`; `countsOf` joins attempts on `student_id` and would count guests as never working |
| Round support | `StudentRounds` (reaches a round only through a class or the chosen list), `RoundRoster` (chosen-students rounds return only the stored list), `RoundParticipants`, `RoundStandingReader`, `RoundNotices`, `RoundEvents`, `RoundViews`, `RoundEditRules` |
| Round commands | `Restrict…`, `Invalidate…`, `SetRoundAlias`, `SendRoundReminder`, `ListRoundParticipants` use cases, `RoundParticipantView`, `RoundRestrictionRequest`, `RoundReminderRequest`, `ExamRoundParticipantController` |
| Grading | `A/application/grading/support/{AttemptScoring,WaitingPapers,PaperViews,ReleaseChoices,TeacherPapers}`, `GradePaperUseCase`, `ReleaseResultsUseCase`, `PaperView`, `ReleaseRequest`, error details in `AssessmentErrors` |
| Gradebook | `GradebookStatement` (seat union, joins and cursor on student id), `JpaGradebookQueries`, `GradebookJpaRepository`, `GradebookScopes`, `GradebookStudents`, `GradebookMapper`, `GradebookRow`, `GradebookRowView`; names come from identity, guests' from `exam_round_guest` |
| Platform | `GetMediaUrlUseCase` and `MediaAccessPolicy` (anonymous refused), `ActorQuotaFilter` (no quota for anonymous), `HttpRateLimitFilter` |
| Stay student-only | `ExamRoundStudentEntity`, `RoundSettings.studentIds`, `RoundAudiences`, `A/api/{AssignmentFeed,ExamAssignments,RoundStandings}` |

**New pieces**
- `trellis-common` `ShortCode`: the value and generator now in classroom's `InviteCode` and `InviteCodes`; classroom
  uses it too. `trellis-platform` `OpaqueKeys`: random key and SHA-256, as identity's `SecureTokenCodec`.
- `A/application/link/{usecase,support,port}`, `A/domain/link`, `A/infrastructure/persistence/link`,
  `A/web/rest/{ExamRoundLinkController,MyExamLinkController,GuestExamLinkController}`.
- `GuestSeats`: code plus key gives the guest's `Taker` or 404. Each guest use case resolves the seat first, then calls
  the shared attempt support. The class comment says why there is no `@RequiresPermission`.
- The attempt use cases move their bodies to support classes that take a `Taker`; permission stays in the student ones.
- Seat access for signed-in link takers: `StudentRounds` also accepts a participant row with `entry = 'LINK'`. Starting
  through the link sets `LINK` only if the person is not in the audience.
- Pictures: a platform media API that signs an address after the calling module has decided. The guest use case allows
  only prompt and choice pictures in that attempt's paper.
- Limits in `rate-limit.yml`: `assessment.link-lookup`, `assessment.guest-create`, `assessment.guest-write`. The
  600/min address quota (`http.client`) would stop a class of 50 autosaving from one address, so `/api/guest/**`
  gets its own address quota of 3,000/min.
- `SecurityFilterChains`: guest routes through `@PublicEndpoint`. Add the key header to log redaction.
- Retention: extend `ClearAttemptAddressesUseCase` and `AttemptRetentionWorker` with guest clearing (G29, G30) and the
  daily sweep (G32), in batches, safe to run twice.

## 5. Web
- `src/shared/api/bff.server.ts` and `src/app/api/[...path]/route.ts`: on `/api/guest/exam-links/<code>/...` attach no
  bearer, drop any `X-Trellis-Guest-Key` from the browser, set it from `__Host-trellis-guest-<CODE>` (code normalized).
  On guest creation, move `key` from the body into that cookie (HttpOnly, Secure, SameSite=Lax, Path=/, 400 days) and
  answer without it. The Origin check already covers writes.
- `/t/[code]`: loading, not found, not yet, closed, start (signed in), start (guest, sign-in first), resume, waiting,
  result, owner preview, limit reached. noindex, `Referrer-Policy: no-referrer`. Five states, vi/en/zh, 375 px.
- `/t/[code]/take`: `LiveAssignmentTake`, `LiveAttemptReceipt`, `useLiveAttemptWork` and `useLeaveQueue` take an
  attempt client (`me` or `guest`) instead of importing `/api/me` paths. Offline answers saved on the device are keyed
  by attempt and removed on hand-in and on "Not you?".
- Share dialog (`SessionShareDialog`): switch, link, QR, copy, replace with confirmation, and the G17 sentence.
- Participants, papers, grading, release and gradebook: badge, email or time beside equal names, reminder count,
  "Remove this guest's details". No internal ids on screen.
- Remove the browser-made guest id. `emailHint` promises an emailed result; say instead that no email is sent.
- Flow: summary, name, create guest, start, take, hand in, receipt ("open this link again in this browser"), then the
  same link shows the result after release.

## 6. Slices
| # | Slice | Size | Ready to merge when |
|---|---|---|---|
| 1 | Schema, `Taker`, no behaviour change | L | all existing tests pass; API unchanged |
| 2 | Link on/off/replace, `ShortCode`, signed-in summary and start, link seats in roster and lists | M | a non-member takes a round through a link |
| 3 | Guests: key, start, take, hand-in, result, pictures, limits. Off behind a `@RequiresFeature` flag | L | full guest run on the API |
| 4 | Teacher side: wire `guestId`, commands, grading, release, gradebook | M | a guest is marked and released; then the flag may go on |
| 5 | Retention, sweep, early removal (done) | S | must ship before the flag is on in production |
| 6 | Web: share dialog, link page, cookie, take, result, badges | L | runs on the real API signed in and as guest |
| 7 | Round with a link and no class (backend done) | S | such a round can be created and opened |

In that order. Slice 1 touches the gradebook query TL-190 is changing: start after TL-190 merges.

**Left for later slices** (slice 1 merged as `b1207964`)
- Responses carry `studentId` null for a guest, and the contract still marks it required: slice 4 adds `guestId`.
- Release, restrict, void, alias and reminder commands read student ids only, and their errors name students only (4).
- The attempt reads, saves and hand-in still resolve a student. Slice 3 moves them to support classes that take a
  `Taker`; starting is already there (`AttemptStarts`, with `StudentRounds.SeenRound` carrying "link closed").
- The guest summary and start must answer like `GetExamLinkUseCase` and `StartLinkAttemptUseCase`: one 404
  (`EXAM_LINK_NOT_FOUND`), the link read again under the round's share lock, `NewAttemptPolicy` for new attempts.
- Address limits for code lookups (G25) do not exist yet, for signed-in people either: only the general quota.

**Settled by slice 2**
- `GET .../link` answers in every state of the round; switching and replacing only in draft, scheduled and open.
  Switching off a round that never had a code makes one, off.
- Signed-in summary: `state`, `viewer`, `roundId`, `title` (the round's name), `teacherName`, `opensAt`, `closesAt`,
  `durationMinutes`, `maxAttempts`, `questionCount`, `requireFullScreen`, `leaveLimit`, `releaseAtHandIn` (as the
  assignment detail has them) and, for a seated viewer, `assignment`, the line of the assignment list. No field says
  whether leaving the page is recorded: every attempt records it, so the web page always says it. A draft
  or cancelled round is in nobody's list, so its audience is `NEW` there.
- A link seat is a participant row with entry `LINK`. A person the audience holds now is never limited by the link,
  whatever their row says.
- A reminder leaves link students out of its recipients; with nobody else chosen it is refused.
- Lock order for a start: round row (shared; exclusive for link changes), participant row, running attempt.

## 7. Tests
- Authorization matrix: owner, other teacher, class student, signed-in stranger, guest A, guest B, guest of another
  round, no key; on every route of section 3. Refusals share one 404 body.
- Visibility: nothing about answers or score before release, for guests, in paper, receipt, result and pictures.
- Attempt limits: two tabs starting at once, link switched off between create and start, close during work, grace.
- Database: each check and unique constraint; migration over existing rows; student queries unchanged.
- Limits: 50 guests from one address start in a minute and autosave without 429; lookup and create thresholds.
- Privacy: clear at 12 months minus and plus a day, cancelled, never closed, run twice; search logs, audit, outbox,
  inbox and idempotency tables for the key and the name.
- Web: cookie flags, client-sent key header dropped, key absent from the response, no bearer on guest routes.

## 8. Risks
- **Slice 1 is wide.** A missed query silently drops guests instead of failing. Mitigation: the value type, plus one test
  round holding a class student, a link student and a guest that runs through every teacher list.
- **Lost cookie means a lost result.** Accepted by REQ-066-04; the pages say it early.
- **Spam fills 500 seats.** Restricting frees places, a new code stops the sender. A captcha would need the owner.
- **The web server's trusted client address must be right**, or all guests share one limit. Check in deployment.
- **Children's data.** The notice is not legal advice; the owner should have the text checked before public launch.

**For TL-229 later.** Reusable: `ShortCode`, `OpaqueKeys`, name rules, the cookie handling in the web server, address
limits. Not reusable: the seat table and its 12 months. A live room would keep its own guests.

## 9. Settled on 25 December
Reviewed. The owner was told these defaults and did not object: a round may have only a link and no class (slice 7 is
in); a teacher may clear one guest's details early (G31 stays); guests count in the round's figures and export, never
in class averages (G23 stays). Coding starts after the live challenge backend is merged.

**Settled by slice 3**
- Flag `guestExamLinks` (`trellis.features.guest-exam-links`), off by default, on in dev and test, client-visible. Off:
  every guest route is 404 `FEATURE_DISABLED`.
- A key belongs to the code it was made through: behind another code, of the same round too, it is no key at all. So a
  guest who follows a new code is a new person on the server as in the browser.
- Summary: the signed-in `ExamLinkView` plus `guestName` for a `SEATED` guest. A missing or wrong key reads as `NEW`
  (404 with the link off). `SEATED` = the key names a guest of this code; with the link off only once they started.
- Errors: 404 `EXAM_LINK_NOT_FOUND` for every dead code or key and every paper that is not the guest's; 409
  `EXAM_GUEST_LIMIT_REACHED`; 422 `EXAM_GUEST_INVALID` with a violation per field.
- First starts of guests take a transaction advisory lock per round, after the shared round lock, so the 500 limit
  holds under parallel starts without blocking students or returning guests.
- Seat work is shared: `SeatPapers` and `AttemptLeaves` take the paper `PaperAccess` reached for a `Taker`;
  `AssignmentLines` builds the line of a student and of a guest. `OpaqueKeys` makes and hashes the key.
- Pictures are signed by `MediaLinks` after the use case found the ref on a prompt or choice of that paper.
- The address limit on lookups covers the two `GET` summaries. `last_seen_at` is written at most once an hour.

**Settled by slice 4**
- Teacher responses (participants, paper, gradebook rows and export) carry `studentId` or `guestId`, `entry`
  (`AUDIENCE` or `LINK`; a guest is `LINK` with a `guestId`) and, for a guest, `email`. Participants also carry
  `startedAt`, to tell equal names apart.
- Restrict, restore and void take `studentIds` and `guestIds`; a release paper takes one of the two ids. The alias of a
  guest is `PUT /api/exam-rounds/{id}/guests/{guestId}/alias`.
- A reminder that names a guest is refused; the recipient count never holds one.
- Refusals name guests apart from students, whose numbers overlap: `guestIds` for a stale grade, `guests` (by reason)
  for a refused release.
- Restoring a restricted guest takes their place again even when the round has filled meanwhile; the 500 limit is
  checked at a first start only (G26).

**Participants are paged** (with slice 4's branch)
- `GET .../participants` pages, searches and filters in SQL (`ParticipantStatement`), ordered by folded name then seat
  key; previous/next on a paper follows the same order (`SeatOrder`). `.../participants/counts` gives total,
  remindable and releasable. Commands answer with the seats they changed.
- A reminder with no `studentIds` goes to the audience still able to do the round: not restricted, not voided, not
  handed in without a running attempt.
- The paper view still reads the whole roster and its papers to find the neighbours.

**Left for later slices** (after slice 4)
- Slice 6: the reminder dialog needs how many guests are skipped; `.../participants/counts` does not say.

**Settled by slice 5**
- One daily job (`AttemptRetentionWorker`): attempt addresses, then the sweep, then guest details; each in batches under
  its own cluster lock. Properties under `trellis.assessment.guests`: `retention.period` (`P12M`),
  `retention.batch-size` (500, the sweep too), `unused-after` (`P1D`); the hour is `attempts.retention.cron`.
- Clearing takes the name, email, key hash, alias and the addresses and devices of the guest's attempts. A guest with a
  running attempt waits for the next run. The sweep also spares a guest seen in the last hour.
- A start notes the visit and holds the guest's row before the round lock; early removal takes the same order.
- `DELETE .../guests/{guestId}/details` answers in every state of the round, with `{items}`; a guest who never started
  is 404, a running attempt 409 `EXAM_GUEST_ATTEMPT_RUNNING`. No reason is asked. The round's history notes it once.
- Participants and paper carry `detailsClearedAt`; the name is then empty. Setting or clearing the alias of such a
  guest is 409 `EXAM_GUEST_DETAILS_CLEARED`, under the guest's row taken before the round, as early removal does.

**Settled by slice 7**
- A third audience, `LINK`, with no classes and no students (a 422 violation per list sent). `CLASSES` and `STUDENTS`
  still need at least one.
- Its link is switched on when such a round is created, draft or not, and when an edit changes the audience to `LINK`,
  so it can open or be scheduled at once. In a draft the link may go off; opening is then refused. While scheduled or
  open it cannot go off. Both are 409 `EXAM_ROUND_NO_AUDIENCE`. Replacing the code is allowed.
- An edit away from `LINK` leaves the link as it is.
- Its seats are link seats and guests: no class, in no class figure or class filter. Reminders reach nobody and keep
  their refusals. No video assignment can require it.
- A restricted, voided or started seat stays on the people list whatever the audience becomes, and a restricted or
  voided one still takes commands, so it can be restored.
