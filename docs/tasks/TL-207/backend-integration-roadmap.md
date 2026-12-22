# Backend integration roadmap: from the approved mock UI to the real backend

Jira: [TL-207](https://tama-nguyen.atlassian.net/browse/TL-207) holds this document because no
backend task folder owns the whole order (the epics TL-173, TL-174 and TL-175 have no folder, and
TL-176 belongs to another writer). Each ticket below keeps its own plan in its own folder.

Status: proposal for owner approval, 2026-12-22. Documents only; nothing here is implemented or
authorized for implementation. Jira keys and titles were read from Jira on 2026-12-22; no Jira was
changed.

Sources, all read on 2026-12-22:

- backend `origin/main` at `46654b7` (TL-159, TL-160, TL-202 merged); the open assessment PR 21
  (`origin/feat/TL-177-assessment-module`, `7eb9954`) and the branch stacked on it
  (`feat/TL-27-item-set-model`: `011b744` on the remote, local squash `d07b2a8` not pushed);
- web `feat/TL-215-personalized-video` at `e8d1b36` (re-checked 2026-12-22, including teacher home
  `a70196b` and "Ôn bài" `e8d1b36`): `docs/tasks/TL-203/business-flows-plan.md`
  (chains C1 to C10, decisions D1 to D10), `docs/tasks/TL-206/ui-definition.md` (rules R1 to R14),
  `docs/tasks/TL-215/personalized-video-srs.md`, `docs/tasks/TL-205/shadowing-plan.md`, and the
  rules as coded in `src/entities/instructor/*` and `src/entities/learning/*`;
- trellis-ai: the transcript worker and the caption-source registry of TL-208 (phase A on its branch).

## 1. How the order is built

1. **Mock first, then backend** (owner). A ticket starts only when its screens are approved on the
   mock. Every backend contract below is read from the mock's types and selectors, not from old plans.
2. **One ticket in flight at a time** (owner, 2026-12-22: each ticket is tested thoroughly before
   the next starts; this replaces "about two at a time"). The A and B labels below only group the
   tickets; they are done in the listed order, one by one.
   Earlier text, kept for history: **Two tracks, one ticket in flight on each** (owner: about two at a time). Track A is classes and
   exams; track B is video, review and the inbox. The tracks share no table and no Java package; they
   only touch the same shared files (changelog master, `database.dbml`, generated contracts), and the
   branch that merges second regenerates those.
3. **Shared foundations early and small**: the inbox event, the class module and the class scope come
   before anything that needs them, each as a small ticket, so no feature waits on a large one.
4. **A feature that needs another track's feature ships without it and adds the link later**
   (example: a video lesson's end-of-lesson exam is added by the exam rounds ticket, not by the video
   lessons ticket).
5. **Work on the existing unmerged branches** where one exists; split by commits per ticket (owner).

### What "switch the web to the real backend" means here

Today classes, exams, rounds, video lessons, review cards, caption sources and the inbox live in the
web's **preview store** (localStorage), not in a mock handler domain. For each ticket the web side
therefore does two things, in trellis-web: an entity API on the generated contract, with handlers in
a new mock domain (names proposed below), then the domain is switched off to use the backend. The
existing mock domains are `auth`, `notification`, `config`, `video`, `maintenance`, `identityAdmin`.
Messaging is hidden on the web behind `NEXT_PUBLIC_FEATURE_MESSAGING` until after go-live.

## 2. Module placement

| Feature | Module | Why |
| --- | --- | --- |
| Classes, members, invite codes | **new `trellis-classroom`** (recommended; needs a short ADR under T26) | Both exam rounds (assessment) and video assignments (learning-content) are given to classes and both read the roster. Putting classes in either module makes the other depend on it for reasons unrelated to its own lifecycle. The alternative is a `classroom` feature inside `trellis-assessment` (owner question 1) |
| Question sets (exams), revisions, rounds, attempts, grading, release, public links | `trellis-assessment` (ADR 0015, PR 21) | As decided in ADR 0015 |
| Video lessons, video assignments, progress | `trellis-learning-content`, feature `video` (new capabilities `lesson`, `assigning`) | Same lifecycle as transcripts and the library; the transcript is reused |
| Review cards (FSRS), review log, streak | `trellis-learning-content`, new feature `review` | Cards come from video words and sentences; the streak already lives on `video_learner` (TL-160) |
| Caption sources and provider keys | `trellis-learning-content`, feature `video` (TL-207 plan) | Unchanged |
| "Ôn bài": a student's own question sets and practice runs | `trellis-assessment`, feature `selfstudy` (proposed) | Same text format as exams, but private: never an exam, a round or a gradebook row |
| Inbox | `trellis-notification` (TL-209 plan) | Unchanged |
| Composed screens (student to-do list mixing exams and videos, teacher home) | `trellis-app` GraphQL, calling the modules' `application/port` queries | The only place allowed to assemble several modules (AGENTS.md) |

Dependencies stay one-way: `learning-content -> classroom api`, `assessment -> classroom api`,
`learning-content -> assessment api` (end-of-lesson exam, ADR 0015 direction), and every producer
`-> notification api` (event payload only).

## 3. The assessment PR (PR 21) and the branch stacked on it

PR 21 "feat(assessment): add the assessment module with its ADR and grant scope types" adds 17 files:
ADR 0015, the empty `trellis-assessment` module, `AssessmentPermissions`/`AssessmentScopes`, and two
grant lookups (`class`, `item-set`) that always answer "not found". The stacked branch
`feat/TL-27-item-set-model` adds question sets with sections and questions (TL-27 and TL-201 phase 1).

**Keep**

- The module boundary and the five T26 answers of ADR 0015; the one-way dependency
  `learning-content -> assessment api`; `video_practice_answer` staying in learning-content.
- An exam owned by its teacher with no class needed (matches C9: writing never needs a class).
- From TL-27: owner-only reads answering 404 to anyone else; `If-Match` versioning; the atomic
  `PUT /api/question-sets/{id}/content` that the text exam builder needs; sections; decimal points
  `NUMERIC(6,2)` (the mock scores in hundredths); answer keys kept out of the learner view; stable
  question ids.

**Must change**

| Item | Why (mock rule) | Change |
| --- | --- | --- |
| Base is old (`6c2a0d8`) | `main` now has the `permission` table (TL-202) and `learning-content/007` | Rebase on `main`; every `question-set:*` permission becomes a `permission` row in the changeset that grants it; `@PermissionCatalog(module)` |
| Names `item set` in PR 21 (`ItemSetGrantResourceLookup`, scope `item-set`, Jira titles) | TL-201 renamed everything to `Question`/`QuestionSet`, but only in the unpushed local squash | Push the rename into PR 21 itself, so no "item" name ever reaches `main` |
| `class` scope registered in assessment's PR with a lookup that finds nothing | Classes are a separate foundation (§2) | Leave the `class` lookup out of PR 21; TL-188 registers a real one |
| Question types: 7 (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`, `TRUE_FALSE_GROUP`, `SHORT_ANSWER`, `CLOZE`, `PAIR`) | The mock has `essay` (graded by hand, C6.2) and `ordering` | Add `ESSAY` (no answer key, manual grading) and `ORDERING` before rounds exist |
| Exam revisions: a mutable `version` counter only | Rounds pin an exam revision; "New version" keeps earlier rounds on theirs (C2.2, R3 for videos) | Immutable `question_set_revision` snapshots (TL-28) before rounds |
| TL-201 says "a future Exam owns time limit, attempt count and schedule" | In the mock these belong to the **round** (`durationMinutes`, `maxAttempts`, `opensAt`, `dueAt`, `closesAt`, late policy) | Put them on the round (TL-189); the exam is title, sections, questions and points |
| `QuestionSetSummaryView` on the TL-27 branch | Repository rule: no "summary" in names; list rows are `<Aggregate>ListItemView` | Rename to `QuestionSetListItemView` |
| `question-set:*` granted to `learner` (every account) | Students write private sets on "Ôn bài" (C9.5, settled); those are not exams | Keep the grant (every account is also `instructor`), but note owner question 5 |

**Missing** (each is a roadmap ticket below): question bank search across the teacher's sets,
copying questions between exams (TL-212), immutable revisions (TL-28), rounds and their settings,
attempts with the leave/return record and the attempt record (TL-189, TL-29), submit and objective
scoring (TL-30), essay grading, release rules and results (TL-190), the public link and guests
(TL-213), review games from released exams (key needed), pasted images (TL-201 phases 2 to 4).

**Fate (recommended, owner question 2):** continue on PR 21 rather than rework it. Make it a small
foundation: rebase, fold the `Question`/`QuestionSet` naming in, drop the `class` lookup, merge. Then
rebase `feat/TL-27-item-set-model` on `main` as its own PR for TL-27, with the type and revision
changes above as new commits. Nothing in the two branches has to be thrown away.

## 4. Roadmap

**Jira sprints (re-planned 2026-12-22).** One ticket at a time, in this order. The step table below
is kept for its dependencies only.

| Sprint | Tickets, in order |
| --- | --- |
| 02 | Finish the web mock (TL-203); then TL-177 |
| 03 | TL-209; TL-27 + TL-28 + TL-212 + TL-201 + TL-180 |
| 04 | TL-207 + TL-208; TL-188 |
| 05 | TL-50 + TL-51; TL-184 + TL-187 |
| 06 | TL-189 + TL-29 + TL-178; TL-30 + TL-179 |
| 07 | TL-197; TL-190 + TL-31; TL-213 |
| 08 | TL-182 + TL-216; TL-217; TL-218; TL-185; TL-219; TL-210 (heaviest; TL-210 and TL-219 move out first) |
| 09 | Verification and launch: TL-191, TL-192, TL-193, TL-116, TL-117, TL-162, TL-167; then TL-214 |
| Backlog | TL-171 (second sign-in provider, not needed for one teacher), TL-211 (messaging, after go-live) |


Two tickets in flight at a time, one per track. "Waits on" lists only hard dependencies; anything not
listed can start as soon as its slot is free.

| Step | Track A: classes and exams | Track B: video, review, inbox |
| --- | --- | --- |
| 1 | **TL-177** finish PR 21 (small) | **TL-209** inbox |
| 2 | **TL-27** + **TL-28** + **TL-212** exams and revisions | **TL-207** caption sources |
| 3 | **TL-188** classes (needs owner question 1) | **TL-50** + **TL-51** review cards on FSRS |
| 4 | **TL-189** + **TL-29** rounds and starting an attempt | **TL-184** + **TL-187** review today and streak |
| 5 | **TL-30** hand in and objective scoring | **TL-197** video lessons and assignments (needs TL-188) |
| 6 | **TL-190** grading, release, results | **TL-182** student home + teacher home (key needed for the teacher part) |
| 7 | **TL-213** public link and guests | "Ôn bài" own sets and review games (keys needed) |

The order was changed on 2026-12-22 so that nothing near the front waits on an open decision: exams
need no class (mock C9), and review cards need no class either. If the owner has not answered question
1 when track A reaches step 3, track A stops there; track B can go on to step 4.

Later, in this order unless the owner says otherwise: TL-201 phases 2 to 4 (pasted images), TL-167
(signed in elsewhere during an exam), admin notices in the bell (TL-209 phase 2, with TL-210, which
also covers the admin notice and user list filters the web still lacks), TL-185 mistakes notebook, TL-211 messaging (after
go-live), TL-191/TL-192/TL-193 launch checks, TL-214 last (web only). After go-live by owner decision: common
reward points, and caption-based question generation. No key yet for the teacher's own activity log
(`/studio/activity`).

### Step 1A. TL-177 — [R1] ADR and module skeleton for trellis-assessment

- **Scope:** §3 "Must change" rows 1 to 3 on PR 21. No table.
- **Unlocks:** nothing on screen; unblocks step 2A.
- **Waits on:** nothing.
- **Done means:** PR 21 merged on current `main`, no `item` name left, `./gradlew build` green.

### Step 1B. TL-209 — [BE] Notification inbox

- **Scope, data, API, events:** [TL-209 plan](../TL-209/notification-inbox-plan.md), phase 1:
  `inbox_item`, `notification.inbox-delivery.requested` v1, `/api/notification-inbox` (REST).
- **Unlocks:** the bell and `/notifications` once a producer is live (web domain `inbox`).
- **Waits on:** nothing. Its commit 1 (event and payload record) should merge first, alone, so
  producers can use it.
- **Done means:** a test event becomes one item per recipient; bell count and read marks work for a
  learner and a teacher.

### Step 2A. TL-27 + TL-28 + TL-212 — exams, revisions, copy questions

- **Scope:** TL-27 on its rebased branch, then: `ESSAY` and `ORDERING` types; TL-28 immutable
  `question_set_revision` (snapshot of sections, questions, keys and points, `total_points`,
  `published_at`); "New version" makes a new revision and earlier rounds keep theirs; TL-212 copy
  chosen questions into another of the teacher's exams (a new revision) or a new exam, the source
  untouched; question bank = search over the teacher's own questions (TL-201 phase 3, owner question 6).
- **API:** REST under `/api/question-sets` (exists) plus `POST /{id}/revisions`,
  `GET /{id}/revisions/{number}`, `POST /{id}/questions/copy`.
- **Unlocks:** `/studio/assessments`, the text builder, the exam page, "Use questions", the question
  bank page (web domain `assessment`).
- **Waits on:** step 1A.
- **Also on the mock:** an exam keeps a rubric label for its essay questions; all questions of one exam
  come from one question bank, and copying is only offered between exams of the same bank (owner
  question 6).
- **Done means:** a round-to-be can pin `(questionSetId, revision)` and that snapshot never changes;
  copy leaves the source unchanged.

### Step 2B. TL-207 — [BE] Video transcripts: caption sources, keys, error codes and metrics

- **Scope, data, API:** [caption sources plan](caption-sources-backend-plan.md), with the mock fixes
  of its §11 (history grouped per save, usage per paying account, available languages).
- **Unlocks:** the admin caption sources page with keys entered on screen and the usage charts (web
  domain `captionSources`); TL-208 phase C in trellis-ai.
- **Waits on:** nothing.
- **Done means:** the plan's §9 "Done when" column.

### Step 3A. TL-188 — [R1] Classes: create a class, join with a code, roster

- **Scope (C1, D8):** create, edit, archive a class; invite codes of 6 characters from an alphabet
  without look-alikes (no 0/O/1/I/L), shown as `K7Q-4MP`, accepted in any case with or without the
  dash, unique, single use, expire after 7 days, revocable; join with a code; remove a member (kept
  as a former member); the teacher's roster; the student's "My classes". `class` grant scope with a
  real lookup.
- **Data:** `teaching_class` (`id`, `owner_id`, `name`, `description`, `archived_at`, `version`,
  times), `teaching_class_member` (`id`, `class_id`, `user_id`, `joined_at`, `removed_at`; unique
  active `(class_id, user_id)`), `teaching_class_invite` (`id`, `class_id`, `code` unique,
  `state`, `expires_at`, `accepted_by`, `accepted_at`, `created_by`). Long ids, no FKs.
- **API:** REST `/api/classes` (create, list mine, get, `PUT` with `If-Match`, archive, invites,
  remove member), `POST /api/class-invites/accept` (rate limited per actor), `GET /api/me/classes`.
  `api/` exposes a `ClassRoster` query (members of a class, classes of a user, "is member since")
  for the other modules.
- **Events:** `studentJoined` through the inbox event.
- **Unlocks:** `/studio/cohorts`, `/studio/cohorts/[id]`, the student's classes and join form (web
  domain `classes`).
- **Waits on:** owner question 1 (module); TL-209 (only its commit 1, if question 4 is answered yes).
- **Done means:** a code is accepted once, case-insensitively, not after 7 days or revoke; the
  teacher gets one `studentJoined` item; another teacher's class is 404.

### Step 3B. TL-50 + TL-51 — saved words and sentence cards, FSRS review

- **Scope (D10, P7 of TL-203, TL-215 V2, word topics):** one word card per learner and base form
  (lemma) with every sentence it was met in; sentence cards from a `missed` attempt, two `shaky` in a
  row, or a save (one per learner and `(video, normalized text)`; automatic cards can be turned off;
  saved ones always count); FSRS with target retention 0.9, learning steps 1 and 10 minutes,
  relearning 10 minutes, maximum interval 365 days; 10 new and 100 reviews a day, 5 new sentence cards
  a day, study day starting at 04:00 viewer time, batches of 20, one new card after every 4 due;
  decks (own words, one per video); suspend, resume, bury to the next study day, reset, delete, undo
  (the log keeps the card before the answer); the 18 fixed word topics with the learner's choice never
  overwritten; words and sentences from the video self-study library become cards now; lesson words and weak
  lesson sentences (R2) are added by TL-197. New sentence cards: automatic on by default, 5 a day,
  learner may set 0 to 20.
- **Scheduling:** the mock computes FSRS in the browser (`ts-fsrs` 6.0.1) and sends the result; the
  backend computes it itself with a pinned algorithm version stored on every log row, and Java and
  the web must agree on shared vectors in `contracts/testdata` (SharedVectorsTest). Owner question 8.
- **Data:** `review_card` (FSRS fields, `card_type`, `lemma`, `surface`, `meaning`, `language`,
  `topic`, `topic_choice`, `deck_kind`, `deck_ref`, `sentence` JSONB, `sources` JSONB,
  `pronunciation` JSONB, `note`, `resume_state`, `buried_until`, `version`), `review_log`
  (append-only, unique `(learner_id, client_review_id)`, `study_day`, `before` JSONB,
  `algorithm_version`), review settings as columns of `video_learner` (including the
  first-visit guide seen mark). `video_practice_answer` gains
  `outcome`, `self_rating` and `context` (TL-215 §5.2).
- **API:** REST under `/api/review` (queue, answer with `clientReviewId`, card actions, word list with
  filters and sorting, topics, decks, forecast, settings).
- **Topics:** sorting a word into a topic needs an embedding model (TL-206 `word-topics.md`); that is
  a trellis-ai worker on a `review.word-saved` event writing the topic back. The backend ships with
  topic "none" plus the learner's own choice; the worker is TL-219.
- **Unlocks:** "Ôn theo flashcard": review home, session, word list, card page, settings (web domain
  `review`).
- **Waits on:** nothing.
- **Done means:** the same answers give the same due dates as the mock on shared vectors; a retried
  answer is recorded once; daily limits follow the 04:00 study day.

### Step 4A. TL-189 + TL-29 — rounds, the student's to-do list, starting an attempt

- **Scope (C4.1, C5.1, D7, D9, R10, R11, R14, P6):** create a round from a pinned exam revision for a
  class (or selected students of it), "Giao đề" creates and opens it (scheduled when the opening time
  is ahead), "Lưu nháp" keeps a draft; states draft, scheduled, open, closed, cancelled, archived; a
  reason only when changing a round students may already have started; settings as in the mock
  (`SessionSettings`): due date **and** closing time, late policy (`reject` or `untilClose`),
  duration, attempts, audience, release channels with threshold, full screen required, hand in
  automatically after N leaves, delivery options; start and autosave an attempt; the leave/return
  record (left, returned, full screen left, with UTC times and time away); the attempt record (client
  label and address at start and hand-in, masked for teachers, full for admins); missed = not handed
  in when the round closed; late joiners get rounds of their class still accepting papers, but not
  rounds given to selected students (R10); reminders only while open, never to guests (R14); the
  end-of-lesson exam link of video assignments (`quiz_round_id`) and "Thiếu đề" (R9), added by
  whichever of TL-189 and TL-197 merges second; restrict, restore and invalidate a participant and
  change their alias, as the round screens do. The mock marks password, proctoring, learner details,
  app only, computer lab, group display and keyboards "not enforced yet": store them only if asked,
  and do not build enforcement without an owner decision.
- **Data:** `exam_round` (`id`, `owner_id`, `question_set_id`, `question_set_revision`, `name`,
  `mode`, `state`, `opens_at`, `due_at`, `closes_at`, `late_policy`, `duration_minutes`,
  `max_attempts`, `audience`, `settings` JSONB, `revision`, `policy_revision`, `published_at`,
  `opened_notified_at`, `version`), `exam_round_class`, `exam_round_student`,
  `exam_round_participant` (`round_id`, `learner_id` or `guest_id`, `via`, `alias`, `restricted`,
  `invalidated`), `exam_attempt` (`id`, `round_id`, `participant_id`, `state`, `answers` JSONB,
  `started_at`, start client label and address, `version`), `exam_attempt_event` (`attempt_id`,
  `kind`, `at`, `duration_ms`), `exam_round_reminder`.
- **API:** REST for commands; GraphQL for the round hub (roster with participation states) and for
  the student's to-do list, sorted by due date (C4.3); video assignments join it with TL-197.
- **Events:** `roundOpened` (target `EXAM_ROUND`) at the opening time; `reminder`.
- **Unlocks:** assign form, round hub, `/learn/assignments`, the full-screen exam page up to hand-in.
- **Waits on:** steps 2A and 3A.
- **Done means:** the student's statuses (to do, in progress, upcoming, missed, handed in) equal the
  mock's `learnerRounds` on the same data; a paper cannot start outside the window.

### Step 4B. TL-184 + TL-187 — review today and the streak

- **Scope:** the daily queue across words and sentences; the streak counts a study day with at least
  one card answered **or** one video sentence rated or dictated (R13); the mock also counts a practice
  run of the student's own "Ôn bài" set (added with that ticket); study day from 04:00 local
  time (the TL-160 streak uses midnight today: change it here); the review home figures (due, new,
  minutes, retention, buckets, forecast).
- **Waits on:** step 3B. **Done means:** the review home figures equal the mock's on the same data.

### Step 5A. TL-30 — [UC-018] Submit quiz and grade safely

- **Scope:** hand in (by the student, by the clock with a 30-second grace, or by the leave limit),
  attempt limit, objective scoring at hand-in, late when handed in after the due date (R11), papers
  after closing refused, attempt record at hand-in.
- **Events:** `handIn` to the teacher only when the paper has an essay to grade.
- **Waits on:** step 4A. **Done means:** a paper is scored once even when the hand-in is retried.

### Step 5B. TL-197 — [R1] Teacher-authored video exercises (video lessons and assignments)

Jira's title says "SHADOWING, DICTATION and CLOZE on a video segment"; the mock made it the whole
video lesson chain (C3, C4.2, C5.2, TL-206). Owner question 7 asks to widen the Jira text.

- **Scope (TL-206 §4, R1 to R14):** lesson from a pasted link using the shared transcript of TL-207;
  draft lessons; the lesson holds its own copy of the cues, translations, key sentences, vocabulary,
  advice flags, script conversion and reading style; saving a lesson that is already given keeps
  every assignment on its pinned content (R3); assign to one or more classes with opening time, due
  date and steps (watch, shadow, dictation); a lesson whose video refuses embedding cannot be
  assigned (R6); student progress per key sentence (played, self-rating and tries, best dictation
  score and tries, saved words), a step done when every key sentence is done (R1); late = finished
  after the due date, work stays possible after it (R7); students who join a class later get the
  assignment (R10); the teacher sees self-ratings, dictation scores and tries, never a recording (R4);
  "sentences the class is weak on" (R5: at least 3 students practised it and at least 2 were weak,
  ordered by the share of weak students); reminders (R14).
- **Also here:** review cards from lesson words and weak lesson sentences (R2), since the review ticket
  now lands first; the end-of-lesson exam link (`quiz_round_id`, R9 "Thiếu đề") if TL-189 has merged,
  otherwise TL-189 adds it.
- **Not here:** uploads and ASR (TL-205 phase P1).
- **Data:** `video_lesson` (`id`, `owner_id`, `youtube_video_id`, `transcript_id`, `title`,
  `channel`, `duration_seconds`, `language`, `content` JSONB, `is_draft`, `pending_content` JSONB,
  `pending_at`, `revision`, `version`, times); `video_lesson_revision` (`id`, `lesson_id`,
  `revision`, `content` JSONB; immutable); `video_assignment` (`id`, `lesson_id`, `lesson_revision`,
  `owner_id`, `opens_at`, `due_at`, `steps`, `quiz_round_id` nullable, `opened_notified_at`,
  `created_at`); `video_assignment_class` (`assignment_id`, `class_id`); `video_assignment_sentence`
  (`id`, `assignment_id`, `learner_id`, `cue_index`, `watched_at`, `self_rating`, `rating_tries`,
  `dictation_best`, `dictation_tries`, `updated_at`; unique `(assignment_id, learner_id, cue_index)`,
  so R5 is one grouped SQL query); `video_assignment_progress` (`assignment_id`, `learner_id`,
  `saved_word_ids`, `completed_at`, `version`); `video_assignment_reminder` (`id`,
  `assignment_id`, `text`, `student_ids` BIGINT[], `sent_by`, `sent_at`).
- **API:** REST for every command (`/api/video-lessons`, `/api/video-assignments/{id}/...`,
  `/api/me/video-assignments/{id}/progress` with `Idempotency-Key` on the progress writes). GraphQL for
  the teacher's lesson page (class table with per-student figures and the weak sentences): a composed
  read.
- **Events:** `roundOpened` (target `VIDEO_ASSIGNMENT`) at the opening time, sent by a scheduled job
  that stamps `opened_notified_at`; `reminder`. No event when a student finishes (owner).
- **Unlocks:** `/studio/video-lessons` (list, new, review, detail, assign) and
  `/learn/assignments/video/[id]` with the finished screen (web domain `videoLessons`).
- **Waits on:** TL-188 (classes, track A step 3); TL-207 for `availableLanguages` and `EMBED_DISABLED` (soft: the
  lesson can ship with the codes that exist).
- **Done means:** a class student sees the assignment, works through it and resumes at the right
  sentence; a late joiner gets it; editing the lesson does not change an open assignment; the R5 list
  matches the mock's figures on the same sample data.

### Step 6A. TL-190 — grading, release, results

- **Scope (C6, D4, owner rule on averages):** grade essays with feedback; release per student with
  the round's channel rules (score, responses, answers, explanations: never, final, after closing,
  threshold); the student sees only released scores; the teacher's average includes graded but
  unreleased papers and says so ("tính cả bài chưa công bố"); averages across papers of different
  totals on the 10-point scale, a single paper on its own total; exam count and finished videos
  counted separately and dictation never in the average (R12); the teacher's student page across
  classes (C7).
- **Data:** `exam_grade`, `exam_release` (`attempt_id`, `learner_id`, `channels`,
  `policy_revision`, `released_at`, `released_by`).
- **Events:** `resultReleased` to the student.
- **Unlocks:** grading page, "Results and release", `/learn/results` and the result page, class and
  student averages.
- **Waits on:** step 5A. **Done means:** the same student shows the same score to student and teacher
  once released, and before release the teacher's figure is labelled as including unreleased papers.

### Step 6B. TL-182 and the teacher home

- **Scope:** student home (figures, to do, upcoming, latest results, classes) and teacher home as
  built in `a70196b` (papers to grade, live rounds, running video lessons, overdue students; the rounds
  needing attention, to grade first, then live, then ready to release; the most overdue lessons; each
  class with its pending papers), as GraphQL reads in `trellis-app`. TL-182 covers the student; the teacher home is TL-216.
- **Waits on:** 4A and 5B; the result figures need 6A.

### Step 7A. TL-213 — take an exam from a public link

- **Scope (C10):** a round's link code (6 characters, off by default, replaceable), a public read of
  the round's start page, signed-in non-members seated as themselves, guests with a name and optional
  email kept on the hand-in, a guest id kept in the browser, results visible again on the same
  device after release; no bell for guests.
- **Waits on:** 5A (and 6A for results).

### Step 7B. TL-217 + TL-218 — "Ôn bài" own sets (TL-217) and review games from released exams (TL-218)

Both live on `/learn/practice` (`e8d1b36`). Two tickets, so the first does not wait on grading.

- **Own sets (C9.5, settled by the owner):** a student writes a set in the exam text format (title up
  to 120, subject up to 60, text up to 50,000 characters), private to its author; practice runs with a
  client id (recorded once), an optional race score and per-question known or missed, matched by prompt;
  progress, most-missed questions and best race are computed; no points, levels, quests or badges, never
  in a gradebook, no teacher read, no event. Delete removes the set and its runs.
- **Data (proposed):** `self_study_set`, `self_study_run`. **API:** REST under `/api/me/practice-sets`
  (proposed). The text is parsed in the browser; the backend checks only limits and ownership.
- **Review games:** games built from a student's released papers (questions and keys the release
  allows), a score per timed race per round (C5.3).
- **Waits on:** own sets: step 1A only; they can move earlier once the key exists. Games: 6A.

## 5. Rules that cross tickets (kept in one place)

| Rule | Where it is enforced |
| --- | --- |
| Every stored time is a UTC instant (`TIMESTAMPTZ`), no time zone column; the API takes offsets (D6) | every ticket |
| Due date and closing time are different; late = finished after the due date; missed = not finished when the work closed | TL-189, TL-30 (exams); TL-197 (videos, R7, R9) |
| Students who join later get class work still open, not work given to selected students (R10) | TL-197, TL-189, through `ClassRoster` "member since" |
| Reminders: one dialog for exams and videos, only while open, never to guests (R14) | TL-189, TL-197; delivery TL-209 |
| Student sees only released scores; teacher's average includes unreleased and is labelled | TL-190 |
| Dictation score is not in the average; exam and video counts separate (R12) | TL-190, TL-182 |
| A study day counts toward the streak with any review answer or rated video sentence (R13) | TL-187 |
| Finishing a video does not notify the teacher | TL-197 |
| Own-set practice ("Ôn bài") has no points and never reaches a teacher or gradebook | own sets ticket |
| Recordings never leave the student's browser (TL-215 D2) | TL-197, TL-50: no audio column anywhere |

## 6. Other plans reviewed

| Plan | Finding | Recorded where |
| --- | --- | --- |
| TL-207 caption sources | Mostly right; history grouping, usage per account, language list missing; teacher edits belong to lessons | Plan §11 |
| TL-209 inbox | Missing `reminder` kind and video target; messages and notices are later work | Plan §9 |
| TL-27 / TL-201 (branches) | §3 above | This document |
| TL-7 phase 4 (SRS) | FSRS choice matches; card identity, sentence card rule, limits, study day and deck model are now those of the mock | TL-7 README note |
| TL-9 learner and messaging mock plans, TL-3 instructor mock plan | Historical: courses retired (D1), student extras removed (D3), messaging hidden until after go-live; the web TL-203 plan is current | TL-9, TL-3 README notes |
| TL-147 workspace membership audit | The mock settles private classes as teacher-owned, no workspace or admin approval | TL-147 README note |
| TL-176 sprint plan (read only, another writer) | Says SM-2 flashcards and puts classes in sprint 08, after exams; the mock uses FSRS and classes come first here | Owner question 9 |

## 7. Questions for the owner

Decided on 2026-12-22 (the owner asked for them to be decided on use and business rules): see
"Decisions" in web `docs/tasks/TL-203/plan-review-2026-12-22.md`. The proposals below were kept,
except question 3 (one ticket at a time, not two tracks), question 5 (the learner grant is removed) and question 6 (a named bank as a folder, plus a
picker that searches all the teacher's questions).

1. **Classes:** a new `trellis-classroom` module (with a short ADR), or a feature inside
   `trellis-assessment`? Proposed: new module, because video lessons use classes too.
2. **PR 21:** continue it as a small foundation (rebase, fold in the `QuestionSet` names, drop the
   empty `class` lookup), then rebase TL-27 as its own PR? Proposed: yes.
3. **Two tracks** (classes and exams; video, review and inbox), one ticket in flight on each?
   Proposed: yes.
4. **Event first:** merge the inbox event (TL-209 commit 1) on its own before anything else?
   Proposed: yes.
5. Settled by the owner (mock C9.5, `e8d1b36`): students write private sets on "Ôn bài". Those are
   not exams, so does a student still need the `question-set:*` grant that `learner` has on the TL-27
   branch? Proposed: keep it only because every account is also `instructor`; no student screen uses it.
6. The mock has named question banks: every exam draws from one bank, and copying questions is only
   offered between exams of the same bank. Should the backend have a bank object, or treat the bank as
   "all my questions, searchable"? Earlier proposal was the second; it does not match the mock as built,
   so one of the two has to change.
7. TL-197 becomes the whole teacher video lesson chain (lesson, assignment, progress, reminders).
   Edit its Jira text? Proposed: yes (Jira write is yours).
8. FSRS on the server, with the browser's result only as a check through shared vectors? Proposed:
   yes.
9. TL-176's sprint plan (SM-2, classes late) no longer matches the mock. Should its owner update it
   to this order?
10. Keys created on 2026-12-22: teacher home TL-216, "Ôn bài" own sets TL-217, review games TL-218,
    topic-sorting worker TL-219.
