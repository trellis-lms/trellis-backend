# Backend integration roadmap: from the approved mock UI to the real backend

Jira: [TL-207](https://tama-nguyen.atlassian.net/browse/TL-207) holds this document because no
backend task folder owns the whole order. Each ticket keeps its own plan in its own folder, written
when the ticket starts; this file fixes the order, the module boundaries, and what each ticket must
get right.

Status: order and decisions approved by the owner on 2026-12-22. Rewritten 2026-12-23 against backend
`main` `fcbce90`, web `main` `4e3af83`, the mock's types and selectors, the decisions in web
`docs/tasks/TL-203/plan-review-2026-12-22.md`, and the open questions of `qa-test-cases/02` to `10`.
The owner accepted all of §6 on 2026-12-23, so nothing in this file is open.

## 1. How the work runs

1. **One ticket at a time.** The next one starts when the last is tested and merged.
2. **Mock first.** A ticket starts only when its screens exist on the mock. The mock's types and
   selectors are the source of the rules, not old plans or Jira titles.
3. **Backend merges first, then the web** switches that domain from the mock to the real API and pins
   its contracts to the merged commit.
4. **REST only** ([ADR 0017](../../adr/0017-rest-only.md)). A screen that mixes modules gets a small
   REST read in `trellis-app` over the modules' `application/port` queries.
5. **Tests:** authorization, score visibility, attempt limits, grading, and the shared vectors for
   FSRS and attempt order (owner, 2026-12-22). No UI feature tests.

A web domain here is one `MOCK_DOMAIN` value. On `main`: `auth`, `notification`, `config`, `video`,
`maintenance`, `identityAdmin`, `inbox`, `assessment`. TL-207 adds `captionSources`.

## 2. Order

| # | Tickets | Result | State |
| --- | --- | --- | --- |
| — | TL-177 | Assessment module | Done, PR 21 |
| — | TL-209 | Inbox, live bell; GraphQL removed | Done, PR 27, web PR 33 |
| — | TL-27, TL-28, TL-212 (and TL-180's screens on the real API) | Question banks, exams, revisions, copy | Done, PR 28, web PR 34 |
| 1 | TL-207 + TL-208 | Caption sources | In review; fixes in plan §12.9 |
| 2 | TL-188 | Classes, invite codes, roster | Done |
| 3 | TL-201 | Exam pictures stored on the server | Done |
| 4 | TL-50 + TL-51 | Saved words and sentences, FSRS review | Done |
| 5 | TL-184 + TL-187 | Review today, streak | Done |
| 6 | TL-189, then TL-29 + TL-178 | Rounds and to-do list; then attempts | TL-189 done; TL-29 + TL-178 next (§4.5) |
| 7 | TL-30 + TL-179 | Hand-in and automatic scoring | §4.6 |
| 8 | TL-197 | Teacher video lessons | §4.7 |
| 9 | TL-190 + TL-31 | Grading, release, results | §4.8 |
| 10 | TL-213 | Public link and guests | §4.9 |
| 11 | TL-182 + TL-216 | Student and teacher homes | §4.10 |
| 12 | TL-217 | "Ôn bài": a student's own sets | §4.11 |
| 13 | TL-218 | Review games from released papers | §4.12 |
| 14 | TL-219, TL-210 | Word topics worker; admin filters | §4.13 |
| 15 | TL-191, 192, 193, 116, 117, 162, 166, 167; then TL-214 | Launch checks; introduction | §4.14 |
| Later | TL-185 mistakes notebook, TL-211 messaging, TL-171 second sign-in provider, TL-209 phase 2 | After go-live | TL-185: mock only (§4.15) |

**TL-201 comes before rounds.** Exams already run on the real API, but there the picture button is off
("sắp có"), because the mock keeps pictures only in the browser. An exam with pictures cannot be written
for real until this ticket, and Jira already has it in sprint 03.

## 3. Modules

| Feature | Module |
| --- | --- |
| Classes, members, invite codes | new `trellis-classroom`, ADR 0020 |
| Rounds, attempts, scoring, grading, release, public links, own sets, review games | `trellis-assessment` |
| Video lessons and assignments, review cards, review log, streak | `trellis-learning-content` (`video`, new feature `review`) |
| Picture storage | `trellis-platform`, storage port, ADR 0021 |
| Inbox | `trellis-notification` |
| Reads that mix modules (to-do list, homes, a student's page) | `trellis-app` |

Allowed dependencies, all through `api/`: `assessment -> classroom`; `learning-content -> classroom,
assessment`; every producer `-> notification` (event payload only). Never `assessment ->
learning-content` (ADR 0015) and never `classroom ->` another business module except the notification
payload. Two consequences:

- **Class roster.** No module joins another's tables. A round stores class ids; "my rounds" asks
  `ClassRoster` for the student's classes and then runs one query with those ids.
- **Streak from own sets.** The runs live in `assessment`, the streak in `learning-content`, so
  assessment publishes an event and learning-content consumes it (§4.11).

**Producers append `notification.inbox-delivery.requested` v1** in their own transaction, at most 500
recipients per event. No ticket adds its own event and consumer just to notify someone.

## 4. What each ticket must get right

### 4.1 TL-201 — exam pictures

- **Scope:** storage port over the existing S3 settings (MinIO locally), upload on save, a picture row
  owned by the teacher, a clean-up job for uploads no exam uses. Starting point: §3 of the TL-201 plan
  at `d07b2a8` (never merged; it still says "item set" in places).
- **Access:** a picture is served through an authorized read, never a public link. A picture inside an
  explanation or answer must not reach a student before release.
- **Check:** real type and size by reading the bytes, not the file name. SVG is refused.
- **Not here:** `.docx` import (§6, row 2).
- **Web:** turns the picture button back on (`hasImages` in `ExamTextBuilder.tsx`).
- **Done when:** a picture pasted by a teacher shows on another device, and another teacher gets 404.

### 4.2 TL-50 + TL-51 — saved words, sentence cards, FSRS

- **Cards:** one word card per student and base form, holding every sentence it was met in. One sentence
  card per student, video and normalized sentence, made by one `missed`, two `shaky` in a row, or a save.
- **FSRS on the server:** retention 0.9, learning steps 1 and 10 minutes, relearning 10 minutes, at most
  365 days, no fuzz. It must equal `ts-fsrs` 6.0.1 through `contracts/testdata` vectors. The algorithm
  version is stored on each log row.
- **Limits:** 10 new and 100 reviews a day, fixed in Release 1. `video_learner` on `main` still has
  editable limits of 20 and 200: drop the two columns, their validation and the two API fields, with an
  entry in `docs/how/breaking-changes.md`. New sentence cards: on by default, 5 a day, 0 to 20.
- **Study day** starts at 04:00 in the student's time zone. One shared function decides it.
- **Log is append-only.** Deleting a card keeps its log. Undo marks the row undone instead of deleting it,
  and only the last answer can be undone.
- **Data:** `review_card` (`version`, FSRS fields, `due_at` index per student), `review_log` (unique
  `(learner_id, client_review_id)`), sentence card settings on `video_learner`; `video_practice_answer`
  gains `outcome`, `self_rating` and `context`.
- **API:** `/api/review`: queue, answer, undo, card actions, word list, topics, decks, forecast, settings.
- **Topics:** the 18 fixed topics; the student's own choice is never overwritten. Until TL-219 a new word
  has no topic.
- **Done when:** the vectors match; a retried answer is stored once; two devices answering the same card
  give one accepted answer and one 409.

### 4.3 TL-184 + TL-187 — review today and the streak

- A study day counts with one card answered or one video sentence practised; own-set runs join in §4.11.
- TL-160 computes `study_date` and the streak from midnight. Change both to 04:00 and recompute stored
  rows from `answered_at` and the student's time zone in one changeset, or the old and new days mix.
- **Done when:** 03:59 and 04:01 are two study days, and the review home figures equal the mock's on the
  same data.

### 4.4 TL-189 — rounds and the student's to-do list

- **Pins** `(question_set_id, number)`. The exam can change later; the round cannot.
- **States:** draft, scheduled, open, closed, cancelled, archived. "Giao đề" creates and opens (or
  schedules); "Lưu nháp" keeps a draft. Opening and closing by time come from a scheduled job **and** are
  checked on every read and write, so a late job never lets a student in early or keeps a round open.
- **Closing by hand** while people are taking the paper hands their papers in with what was saved, after
  a warning with their number. Cancelling is refused then. Opening a scheduled round early sets its
  opening time to now.
- **Presets:** exam 30 minutes, 1 attempt; practice no limit on time or attempts; homework no time limit,
  1 attempt. Opening < due ≤ closing. A reason is asked only when changing a round someone has started.
- **Audience:** class ids, or chosen students. Nobody is copied into the round when it opens; the roster
  is `ClassRoster` plus the people who already have a participant row. Someone who joins later sees
  open and scheduled rounds of the class, not rounds for chosen students, and is not marked missed on
  rounds that closed before they joined.
- **"Not enforced yet" settings** (password, screen-exit proctoring, student details, app only, computer
  lab, group display, keyboards): not stored and not in the API; the web hides them when real. Question
  and option shuffling are real.
- **Data:** `exam_round`, `exam_round_class`, `exam_round_student`, `exam_round_participant` (created on
  first start, restriction or alias), `exam_round_reminder`.
- **API:** `/api/exam-rounds` for the teacher; `GET /api/me/assignments` in `trellis-app`, by due date.
  TL-197 adds videos to it.
- **Notices:** `ROUND_OPENED` once per round when it really opens, `REMINDER` only while open and only to
  students who still owe the paper. No notice for people who join later.
- **Also:** implements `ClassArchiveBlockers` (open and scheduled rounds).
- **Done when:** the student's statuses equal the mock's `learnerRounds` on the same data, and another
  teacher's round is 404.

### 4.5 TL-29 + TL-178 — attempts

- **TL-178 shrinks** to one decision: who may read a paper, and which parts. Owner: everything.
  Participant during the attempt: questions without keys or explanations. Participant after release: what
  the release allows. "Shared" and "enrollment" in its title do not exist in the product.
- **Start:** at most one running attempt per participant (partial unique index); a double click or a
  second device gets the same attempt. The attempt limit is checked under a lock on the participant row.
- **Deadline** is stored at start: the earlier of start plus duration and the closing time.
- **Answers are one row per question**, not one JSON document per attempt: autosave (about 1 s after
  typing stops) then writes one small row, two tabs cannot erase each other's other answers, and scoring
  and statistics are plain queries. An older save never replaces a newer one.
- **Grace:** saves and hand-ins are accepted until deadline + 30 s, then refused.
- **Expiry:** a job hands in overdue attempts with what was saved. Any read or write that meets an
  overdue attempt settles it first, so the result never depends on the job's timing.
- **Removed or restricted** while taking a paper: saves and hand-in are refused, the saved answers stay,
  nothing is graded. Back before the deadline, the student continues the same attempt.
- **Order** of shuffled questions and options is fixed by the attempt id, computed on the server and
  pinned by shared vectors.
- **Leave record:** left, returned, full screen left, with a client event id so a resend counts once. The
  address comes from the request, never from the body; teachers see it masked, and it is
  removed 12 months after closing.
- **Data:** `exam_attempt`, `exam_attempt_answer` (unique `(attempt_id, question_revision_id)`),
  `exam_attempt_event`.
- **Done when:** 20 parallel starts give one attempt, no response before release contains a key, and an
  abandoned attempt is handed in by the server.

### 4.6 TL-30 + TL-179 — hand-in and automatic scoring

- **Hand-in happens once.** A retry returns the same receipt. The kinds are by the student, by the clock
  and by the leave limit; the server decides the last two, not the client.
- **Scoring** uses the pinned question revisions and the points of the exam revision, in decimals. A short
  answer ignores case and extra spaces and keeps accents. A blank answer scores 0, a blank
  essay too, and it needs no grading.
- **Late** means after the due date. After closing (plus the grace) nothing is accepted.
- **TL-179:** a practice paper with no essay is released at once, with score, paper, answers and
  explanations. Homework and exams wait for the teacher. "Retry wrong items" is TL-218; "practice hints"
  has no screen on the mock and is not built.
- **Notice:** `HAND_IN` only when something needs grading by hand, one per hand-in.
- **Done when:** 20 parallel hand-ins give one paper, one score and one notice.

### 4.7 TL-197 — teacher video lessons

- **Lesson** from a pasted link on TL-207's shared transcript; it keeps its own copy of the captions,
  translations, key sentences (up to 12), words (up to 30), script and reading style. Drafts are private.
- **Assignment** pins a lesson revision, so a later edit never changes work already given. One or more
  classes, opening time, due date, steps (watch, shadow, dictation). A video that refuses embedding
  cannot be assigned, and a class cannot get the same lesson again before the first due date.
- **Progress** per student and key sentence. Work stays possible after the due date and is marked late.
  The teacher sees self-ratings, dictation scores and tries, never a recording; there is no audio column.
- **Weak sentences:** at least 3 students practised and at least 2 were weak; one grouped query.
- **End-of-lesson exam:** `quiz_round_id`, read through assessment's `api/` (same classes, not cancelled,
  hand-in state in one batched call). A cancelled exam no longer blocks completion.
- **Also here:** review cards from lesson words and weak sentences; videos in the to-do list;
  `ClassArchiveBlockers` (before the due date, and someone has not finished).
- **Data:** `video_lesson`, `video_lesson_revision`, `video_assignment`, `video_assignment_class`,
  `video_assignment_sentence` (unique `(assignment_id, learner_id, cue_index)`),
  `video_assignment_progress`, `video_assignment_reminder`.
- **Notices:** `ROUND_OPENED` with target `VIDEO_ASSIGNMENT` when it opens; `REMINDER` until everyone has
  finished, also after the due date; none when a student finishes.
- **Not here:** uploads and speech recognition (TL-205).
- **Done when:** a student resumes at the right sentence, a late joiner gets the lesson, and editing the
  lesson leaves an open assignment unchanged.

### 4.8 TL-190 + TL-31 — grading, release, results

- **Grades and releases are append-only.** A release row pins the grade it showed and the round's channel
  rules at that moment, so a regrade or a policy change stays hidden until the teacher releases again,
  and the teacher sees "điểm đã đổi, chưa công bố lại". (The earlier design had no pin and would have
  shown the new score at once.)
- **Channels:** score, responses, answers, explanations, each never, final, after closing, or from a
  threshold (points, inclusive). "After closing" opens by itself at closing.
- **Which attempt counts:** highest score, ties to the earlier one. The teacher's figures use the highest
  graded attempt, the student's the highest released one. One shared query rule.
- **Average:** mean of score / maximum over counted graded papers. Class and student pages show it out of
  10, an exam page in its own points. The teacher's figure says it includes unreleased papers. Dictation
  is never in it.
- **Grading an essay** marks that paper's `HAND_IN` notice as read. Points have at most two decimals.
- **Releasing** asks for no reason; changing a score that was already graded does. A batch with an
  ungraded paper is refused whole. `RESULT_RELEASED` goes out on the first release and again only when a
  regrade changed the score.
- **Data:** `exam_grade`, `exam_grade_item`, `exam_release`.
- **Done when:** no unreleased score or key is in any student response, and student and teacher see the
  same score once released.

### 4.9 TL-213 — public link and guests

- A round's link code is off by default, 6 characters from the invite alphabet, from a secure random
  source, unique, replaceable; look-ups are rate limited and a wrong code is always the same 404.
- A signed-in non-member takes it as themself. A guest gives a name and optional email (nothing is sent
  to it) and gets a random opaque id from the server, stored hashed and never logged: it is the only key
  to their result.
- Turning the link off stops new people only; someone already taking the paper can finish it.
- **Privacy job:** 12 months after closing (or cancelling), name, email and address are removed; the paper stays as
  "Khách". Deleting a round deletes its guest data.
- Guests get no notices. Public endpoints are `@PublicEndpoint` with their own rate limits.

### 4.10 TL-182 + TL-216 — homes

- `GET /api/home/learner` and `GET /api/home/teacher` in `trellis-app`: a fixed number of queries whatever
  the class count, each block failing alone.
- Teacher: papers to grade, live rounds, running video lessons, overdue students, classes. Student:
  to do, upcoming, latest results, classes, due cards, streak, continue watching.
- The teacher's page of one student across classes is the same kind of read.

### 4.11 TL-217 — "Ôn bài"

- A student's own sets: title 120, subject 60, text 50,000 characters. Own permission, own rows only;
  no teacher read, points or gradebook. The text is parsed in the browser; the server checks limits and
  ownership.
- Each question has a stable id; editing one resets only that question. A run has a client id and is
  stored once.
- **Streak:** a run appends `assessment.practice-run.recorded` v1; learning-content consumes it and counts
  the study day of the run's own time, not of its arrival.

### 4.12 TL-218 — review games

- Built only from released papers and only from the channels the release opened. Matching, ordering and
  essay questions are left out; a paper with nothing left shows no game. One score per timed race.

### 4.13 TL-219 and TL-210

- **TL-219** (trellis-ai): consumes `review.word-saved` v1 and writes a topic back through an internal
  endpoint, never over the student's choice. The model is in web `docs/tasks/TL-206/word-topics.md`.
- **TL-210:** server-side filters for admin notices (status, severity, source, dates) and users (role,
  created, last sign-in), with indexes checked on a realistic row count.

### 4.14 Launch

- TL-191 runs the whole loop on the real stack; TL-192 checks keys, scores and ownership; TL-193 covers
  flags, metrics and the runbook; TL-116, TL-117 and TL-162 are the identity checks.
- **TL-166 has no sprint, but TL-167 needs it.** Sign-in already allows one session per account, so TL-166
  is only: what an open attempt does when its session is replaced.
- **Sign-up roles** (§6, row 1) are changed and checked before real students join a class.
- TL-214 (web only) records the introduction from the finished screens.

### 4.15 TL-185 — mistakes notebook (after Release 1)

- The mock screen is the source of its rules; its web task note is `docs/tasks/TL-185/` in trellis-web.
- An exam mistake shows only when the release opened both the student's answers and the right ones. It
  stays after leaving the class. The entry keeps the question revision it was missed on.
- No new store of mistakes: entries are read from released attempts (`assessment`) and video practice
  answers (`learning-content`), composed in `trellis-app`. Only the retries of exam questions are new rows.

## 5. Rules that cross tickets

| Rule | Where |
| --- | --- |
| Stored times are UTC instants; the API takes offsets | every ticket |
| Someone else's object is 404, not 403 | every ticket |
| Access is decided by ownership or membership, never by role alone | every ticket |
| Late = finished after the due date; missed = not handed in when it closed | TL-189, TL-30, TL-197 |
| Late joiners get open class work; removed members cannot continue, and what they handed in stays | TL-189, TL-29, TL-197 |
| Students see released results only, also after they leave the class | TL-190 |
| Inbox items are never removed automatically | every producer |
| Recordings never leave the student's browser | TL-50, TL-197 |
| A retried write is stored once, through a client id or a state change, not only `Idempotency-Key` | TL-51, TL-29, TL-30, TL-217 |

## 6. Decided by the owner on 2026-12-23

The mock is the source of the rules, so where it differs the web part of that ticket changes it too.

| # | Ticket | Rule | Mock today |
| --- | --- | --- | --- |
| 1 | Before TL-188 goes live | Sign-up gives `learner` only; `instructor` is granted by an administrator, or by people to themselves (`POST /api/me/teaching`, on by default, an administrator can switch it off; a role an administrator removed stays removed) (`TRELLIS_IDENTITY_DEFAULT_ROLES=learner`). The default is applied at sign-in, not stored, so the switch takes teaching away from **every** account: grant `instructor` to the existing teachers first | Sample accounts, not affected |
| 2 | TL-201 | No `.docx` import in Release 1 | Same (`.txt`) |
| 3 | TL-50 | Undo marks the log row undone; streak and counts ignore it | Deletes the row: change |
| 4 | TL-50 | New sentence cards count inside the 10 new cards a day | Same |
| 5 | TL-187 | Any practised sentence keeps the streak, fill-in-the-blank included | Check |
| 6 | TL-189 | Closing by hand is allowed while people are taking the paper, after a warning with their number; their papers are handed in with what was saved. Cancelling is still refused | Refuses: change |
| 7 | TL-189 | A scheduled round can be opened early; the opening time becomes now, one notice | Check |
| 8 | TL-29 | Removed or restricted while taking a paper: saves stop, saved answers are kept, nothing is handed in or graded. Back before the deadline, the student continues | Check |
| 9 | TL-29 | Network addresses are removed 12 months after closing, for signed-in students as for guests | Not applicable |
| 10 | TL-30 | Punctuation in a short answer counts; the teacher adds accepted answers | Same |
| 11 | TL-197 | The same lesson cannot be given to a class again before the first due date; after it, with its own progress | Allows it: change |
| 12 | TL-197 | Reminders about a video from opening until everyone has finished, also after the due date | Check |
| 13 | TL-190 | A blank essay scores 0 and needs no grading | Check |
| 14 | TL-190 | Releasing a regrade notifies again only when the score changed; `dedupeKey` is the attempt id plus the grade number | Check |
| 15 | TL-190 | Releasing several students is refused as a whole when one is not graded, and names them | Same |
| 16 | TL-213 | For a cancelled round, the 12 months count from the cancellation | Not applicable |
| 17 | TL-185 | The mistakes notebook gets its mock screen now; its backend comes after Release 1 | Being built |
