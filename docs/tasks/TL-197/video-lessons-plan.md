# TL-197 — Video lessons plan

Jira: [TL-197](https://tama-nguyen.atlassian.net/browse/TL-197) · 2026-12-24 · Backend and web.

## 1. Result

A teacher turns a video into a lesson (captions, translations, key sentences, words), saves it, and gives it to classes with an opening time, a due date and steps. Students work sentence by sentence, on any device, and resume where they stopped. The teacher sees who is done, late or behind and which sentences the class is weak on, and can remind those who have not finished. Commits 1–4 need nothing from the exam module. Commits 5–6 (to-do list, end-of-lesson exam) wait for TL-30 to merge.

**Where sources disagree** (mock files are under `trellis-web/src/entities/instructor/videoLessons/` on `origin/main`)

| Point | Sources | Used here |
| --- | --- | --- |
| Same lesson to the same class again | Mock's assign never checks (`videoLessons.preview.ts:200-243`); roadmap §6 row 11 (line 325) refuses before the first due date | Roadmap. The web changes |
| Who and when to remind | Mock: any member, any time (`preview.ts:115-148`). R14: only while open (`ui-definition.md:190`). Roadmap row 12 (line 326): from opening until all have finished, also after due | Roadmap |
| Late joiners | Mock lists every assignment of the class, past ones too (`selectors.ts:240-267`); SRS line 174: lessons "đang giao"; Jira: "while it is open" | Joined at or before the due date |
| Removed students | Mock drops them from the roster; roadmap line 303 and QA VID-148 keep their work and mark them former | Kept, marked, not counted |
| Name of the student column | Roadmap line 207 says `learner_id`; in this module `learner_id` always means `video_learner.id`, not `users.id` | `student_id` = `users.id`, as in `exam_round_participant` |
| Refused embedding | Roadmap: cannot be assigned. The transcript worker never reports `EMBED_DISABLED`; only the browser player knows | The editor reports it, the server stores and enforces it (§3 R6) |

## 2. Data

Rules for all: `BIGINT` id from a column-owned sequence, `TIMESTAMPTZ`, no foreign keys (ADR 0004), one entity per table, native SQL.
**No table has a column for audio or a recording.** Same commit: `db.changelog-schema.yaml` and `docs/architecture/database.dbml`.

**`018-video-lesson.sql` (commit 1; the assignment tables go in `019`, commit 2)**

`video_lesson` — one lesson and its unsaved edits

| Column | Type | Notes |
| --- | --- | --- |
| `owner_id` | BIGINT NOT NULL | `users.id` |
| `youtube_video_id` | VARCHAR(11) NOT NULL | |
| `title`, `channel_name`, `language` | VARCHAR(500), VARCHAR(300), VARCHAR(35) NOT NULL | Of the last save; of the draft while never saved |
| `duration_seconds`, `key_sentence_count`, `word_count` | INTEGER NOT NULL | Same source; shown on the list |
| `latest_revision` | INTEGER NOT NULL DEFAULT 0 | 0 = never saved |
| `draft`, `draft_saved_at` | JSONB, TIMESTAMPTZ, both null together | Unsaved content |
| `embed_refused` | BOOLEAN NOT NULL DEFAULT false | |
| `search_text` | VARCHAR(4000) NOT NULL | `SearchText.ofParts(title, channel)` |
| `version`, `created_at`, `updated_at` | | `version` is the ETag |

Check: `latest_revision > 0 OR draft IS NOT NULL`. Index `(owner_id, updated_at DESC, id DESC)`: the teacher's list.

`video_lesson_revision` — append-only saved content: `lesson_id`, `number` INTEGER > 0, `title` VARCHAR(160), `channel_name`, `language`, `duration_seconds`, `transcript_id` BIGINT null, `cues` JSONB, `key_cue_indexes` JSONB, `words` JSONB, `converted_from` VARCHAR(35) null, `reading_style` VARCHAR(16) null (`PINYIN`, `ZHUYIN`), `created_at`. Unique `(lesson_id, number)`: also the read of a pinned revision. Checks: the three JSONB values are arrays. A cue is `{startMs, endMs, text, translation, readingPieces[], flag}`, flag `UNCLEAR` or `LONG`. A word is `{id, word, meaning, cueIndex}`.

**`019-video-assignment.sql` (commit 2)**

`video_assignment`: `owner_id`, `lesson_id`, `lesson_revision` INTEGER, `opens_at`, `due_at`, `step_watch`, `step_shadow`, `step_dictation` BOOLEAN, `opened_at` null until the opening notice is sent, `created_at`. Checks: `due_at > opens_at`; at least one step true.

| Index | Query it serves |
| --- | --- |
| `(owner_id, id DESC)` | List figures and totals of a teacher |
| `(lesson_id, id DESC)` | Assignments of a lesson; the "same lesson twice" check |
| `(opens_at) WHERE opened_at IS NULL` | The opening job |

`video_assignment_class`: `assignment_id`, `class_id`. Unique `(assignment_id, class_id)`; index `(class_id, assignment_id)`: a student's assignments, the class page, archive blockers.

`video_assignment_progress`: `assignment_id`, `student_id`, `saved_word_ids` JSONB, `completed_at` null (all steps done, set once), `created_at`, `updated_at`. Unique `(assignment_id, student_id)`: roster; index `(student_id, assignment_id)`: the to-do list.

Permissions, seeded for `instructor` like `assessment/005-exam-round-permissions.sql`, in `018`: `video-lesson:read`, `video-lesson:manage`, and the existing `video-study:use`.

**`020-lesson-practice.sql` (commit 3) and `021-lesson-reminders-deck.sql` (commit 4)**
- Commit 3: `video_practice_answer.client_answer_id` VARCHAR(64) null, unique `(learner_id, client_answer_id) WHERE client_answer_id IS NOT NULL`.
- Commit 3 also: `video_assignment_sentence`: `assignment_id`, `student_id`, `cue_index` INTEGER ≥ 0, `watched_at` null, `self_rating` VARCHAR(8) null (`HARD`, `OK`, `GOOD`; the latest), `shadow_tries`, `dictation_best` null (0–100), `dictation_tries`, `updated_at`. Unique `(assignment_id, student_id, cue_index)`: the upsert, one student's work and the weak-sentence query. Checks: `(self_rating IS NULL) = (shadow_tries = 0)` and `(dictation_best IS NULL) = (dictation_tries = 0)`.
- Commit 4 also: `video_assignment_reminder`: `assignment_id`, `text` VARCHAR(500), `sent_by`, `sent_at`, `recipient_ids` JSONB. Index `(assignment_id, id)`: history.
- Commit 4: `ck_review_card_deck` allows `LESSON`; `review_card` gains `lesson_id` BIGINT null and `lesson_title` VARCHAR(160) null; check `(deck_kind = 'LESSON') = (lesson_id IS NOT NULL)`.

**`022-video-assignment-quiz.sql` (commit 6)**: `video_assignment.quiz_round_id` BIGINT null. No index: nothing looks up by it.

## 3. Rules, as tests

"Now" is the injected `Clock` through `DatabaseInstants.now`. **Assigned student** = active member of one of the assignment's classes who joined at or before `due_at`, or an active member who already has a progress row. Someone in two of the classes counts once.

**Lessons**
1. A draft may be incomplete: only the video id, language and well-formed cues are required. Only its owner reads it; anyone else gets 404.
2. Saving needs a title of 1–160 characters, at least one cue, 1–12 key sentences that exist, at most 30 words, each word 1–60 and meaning 1–200 characters, each word's `cueIndex` existing. All violations come back together (400).
3. Cue limits are those of `RecordTranscriptResultValidator` (10,000 cues, 1,000 characters each, 1,000,000 in all), counting translations in the total. A cue has `endMs > startMs ≥ 0`. A given `transcriptId` must belong to the video (`TranscriptRefs.idOf`).
4. Saving writes revision `latest_revision + 1`, clears the draft and leaves earlier revisions as they are.
5. Editing a saved lesson fills `draft` only; students and new assignments still get the last saved revision. Discarding drops the draft; discarding a never-saved lesson deletes it.
6. When the editor's player reports that embedding is refused, `embed_refused` is stored. Assigning then, or when the linked transcript has failure code `EMBED_DISABLED`, is 409 and creates no assignment and no notice. A later successful play clears the flag.

**Assigning**

7. Needs a saved lesson (else 409), at least one class, one step, and `dueAt > opensAt` (else 400). A class of another teacher is 404; an archived one is 409.
8. The assignment pins `latest_revision`. Saving the lesson again changes nothing for it.
9. Refused (409) while any assignment of the same lesson to any of these classes has `due_at > now`; the problem carries the class names and that due date. At or after the due date it is allowed, with fresh progress.
10. At opening, each assigned student gets one `ROUND_OPENED` notice. Later joiners get the lesson without a notice.

**Student work**

11. Not an assigned student: 404. Before `opens_at`: the page shows opening time, steps, sentence count and words, and every write is 409.
12. A key sentence is done in a step once played, self-rated, or dictated, whatever the score. A step is done when all key sentences are done. A cue that is not a key sentence is 404; an answer for a step that was not assigned is 409.
13. Dictation keeps the best score, shadowing the latest rating; both count tries. 80 then 40 stays 80 with two tries.
14. `completed_at` is set once, when the last assigned step is done. Redoing a sentence never moves it.
15. Work after the due date is accepted. Late = finished after `due_at`; exactly at `due_at` is on time.
16. Removed student: reads and writes are 404, nothing is deleted. A student whose classes here are all archived reads but cannot write (409; SRS REQ-063-05).
17. Every rating and dictation is also a `video_practice_answer` with context `LESSON`, so streak and the sentence-card rule (`SentenceCardRule`, off when the learner switched it off) work as in self-study.
18. Saving a word makes one card in the lesson's deck. If the learner has that word already, the card stays in its deck and gains this sentence. Removing follows `RemoveWordSourceUseCase`: an answered card is kept.

**Teacher view**

19. Roster status, first match wins: `COMPLETED_LATE` / `COMPLETED`; `QUIZ_MISSED` (steps done, exam missed); `OVERDUE` (now after due); `STARTED` (has a progress row); `NOT_STARTED`. Order: `OVERDUE, NOT_STARTED, STARTED, QUIZ_MISSED, COMPLETED_LATE, COMPLETED`, then name.
20. A former member with work is listed after the others, `formerMember: true`, and is left out of every count, weak sentences, reminders and blockers.
21. Weak for one student: rating `HARD` or best dictation below `PracticeOutcomes.DICTATION_SHAKY_FROM` (60). Weak for the class: at least 3 assigned students said or wrote it and at least 2 were weak. Order: share of weak students, highest first; then average dictation, lowest first (none counts as 100); then cue. One query over all key sentences: `SELECT cue_index, count(*) FILTER (…), avg(dictation_best) … WHERE assignment_id = :id AND student_id = ANY(:assigned) GROUP BY cue_index`.
22. A teacher never receives recordings, review cards or the typed dictation text. Nobody is notified when a student finishes.

**Reminders and archiving**

23. Allowed from `opens_at` until every assigned student has finished, also after due; otherwise 409. Text 1–500 after trimming (400). Recipients are chosen by the teacher; a stranger or former member is 404; one who finished or is `QUIZ_MISSED` is 409. Nothing is sent when one fails.
24. A class cannot be archived while an assignment has `now < due_at` and an active member of that class has not finished. A student with `QUIZ_MISSED` does not block. The blocker is `VIDEO_ASSIGNMENT`, the lesson title and the assignment id.

**End-of-lesson exam (commit 6)**

25. The exam round must be the teacher's own (404), given to classes and covering every class of the assignment, and not closed, cancelled or archived (409). A draft is fine.
26. Standing per student: round cancelled → `NONE`; papers voided → `MISSED`, even after a hand-in; handed in → `HANDED_IN` (barring afterwards changes nothing); barred, or the round closed or archived → `MISSED`; else `WAITING`.
27. Finished = steps done and standing `NONE` or `HANDED_IN`. Finished at = the later of `completed_at` and the **first** hand-in, so another attempt never makes it late. Standing is read, never stored: cancelling the exam completes the lesson at once.

## 4. API

All behind `VideoFeatureFlags.TRANSCRIPTS`. Ids are strings. Someone else's or a malformed id: 404. Teacher reads need `video-lesson:read`, writes `video-lesson:manage`; student endpoints need `video-study:use` (learners have it). Every write is `@RateLimited`. 🔑 = `Idempotency-Key`, 🏷 = `If-Match`, returns `ETag`.

| Method and path | Request → response | Errors besides 404 |
| --- | --- | --- |
| GET `/api/video-lessons` | `q, status, language, sort, first, after` → page of cards: `id, videoId, title, channelName, language, durationSeconds, keySentenceCount, wordCount, status, hasDraft, embedRefused, current{id, classes, opensAt, dueAt}, overdue, figures{assignments, students, completed, completionRate}` | 400 cursor |
| GET `/api/video-lessons/totals` | → `lessons, active, completionRate, overdue, languages[]` | |
| POST `/api/video-lessons` 🔑 | content → 201 lesson | 400 |
| GET `/api/video-lessons/{id}` | → `id, revision, saved (content or null), draft (content or null), draftSavedAt, embedRefused, createdAt, updatedAt, version` | |
| PUT `/api/video-lessons/{id}/draft` 🏷 | content → `version, draftSavedAt` | 400, 412 |
| DELETE `/api/video-lessons/{id}/draft` 🏷 | → 204 | 412 |
| POST `/api/video-lessons/{id}/revisions` 🏷 | content → 201 lesson | 400, 412 |
| PUT `/api/video-lessons/{id}/embedding` | `refused` → 204 | |
| GET `/api/video-lessons/{id}/assignments` | → list of assignment summaries, newest first | |
| POST `/api/video-lessons/{id}/assignments` 🔑 | `classIds[], opensAt, dueAt, steps[]` (+ `quizRoundId`, commit 6) → 201 summary | 400; 409 `NOT_SAVED`, `EMBED_REFUSED`, `CLASS_ARCHIVED`, `ALREADY_GIVEN` (+ `QUIZ_NOT_USABLE`) |
| GET `/api/video-assignments?classId=` | → summaries for the class page | |
| GET `/api/video-assignments/{id}` | → summary, pinned `content`, `students[]{studentId, name, className, formerMember, status, stepsDone, quiz, finishedAt}`, `sentences[]{cueIndex, practised, hard, weak, dictationAverage}`, `weakCueIndexes[]` in order, `reminders[]{text, sentAt, recipientCount}` | |
| GET `/api/video-assignments/{id}/students/{studentId}` | → roster row, `savedWordCount`, `sentences[]{cueIndex, watched, selfRating, shadowTries, dictationBest, dictationTries}` | |
| POST `/api/video-assignments/{id}/reminders` 🔑 | `studentIds[], text` → 201 `id, recipientCount, sentAt` | 400; 409 `NOT_OPEN`, `ALL_FINISHED`, `STUDENT_FINISHED` |
| GET `/api/me/video-assignments/{id}` | → `id, title, className, opensAt, dueAt, steps[], open, keySentenceCount, words[]`; from opening also `content`; `progress{sentences[], savedWordIds[], completedAt, finishedAt, late, quiz}` | |
| PUT `/api/me/video-assignments/{id}/sentences/{cueIndex}/watched` | → `progress` | 409 `NOT_OPEN`, `STEP_NOT_ASSIGNED`, `CLASS_ARCHIVED` |
| POST `/api/me/video-assignments/{id}/sentences/{cueIndex}/answers` | `clientAnswerId, kind (SHADOWING or DICTATION), selfRating` or `typed, correctCount, totalCount, score` → `progress, sentenceCardCreated` | 400; same 409 |
| PUT, DELETE `/api/me/video-assignments/{id}/words/{wordId}` | → `progress` | 409 `NOT_OPEN`, `CLASS_ARCHIVED` |

- **Content** (request and response): `videoId, title, channelName, durationSeconds, language, transcriptId, cues[], keyCueIndexes[], words[], convertedFrom, readingStyle`. The video cannot change after creation (400).
- **As built in commit 1.** Cards have no `current`, `overdue`, `figures`; totals are only `lessons` and `languages[]`; `status` is `DRAFT` or `UNASSIGNED` (card and filter); `sort` is `UPDATED` or `TITLE`; `q` matches title and channel. Commit 2 adds the rest as new optional parts and new enum values. POST makes a draft (revision 0). `DELETE …/draft` returns the new `ETag` unless it deleted the lesson. A service actor gets 403 `VIDEO_LESSON_OWNER_REQUIRED`; an unknown `transcriptId` answers 404 `VIDEO_TRANSCRIPT_NOT_FOUND`.
- **As built in commit 2.** `019` holds only the assignment, its classes and progress: every table needs an entity (`PersistenceGuardrailTest`), so the sentence and reminder tables come with the commits that use them. `GET /api/video-assignments/{id}` answers `{summary, content, students[]{studentId, name, className, formerMember, status, finishedAt}}`; `stepsDone`, `sentences[]`, `weakCueIndexes[]` and `reminders[]` come with commits 3 and 4, `quiz` and `QUIZ_MISSED` with commit 6. The summary also has `overdue`. Assigning errors are all `VIDEO_ASSIGNMENT_…`: `NOT_SAVED`, `EMBED_REFUSED`, `CLASS_NOT_FOUND`, `CLASS_ARCHIVED`, `ALREADY_GIVEN` (problem members `classNames[]`, `dueAt`); a lesson that is not the caller's stays `VIDEO_LESSON_NOT_FOUND`. At most 100 classes; dates between 2000 and 2200. A class without students can be given a lesson. A due date that has passed is 400 (`dueAt`, `WINDOW`). "Live" means now before `due_at` (`VideoAssignment.isLive`): rule 9, the archive blocker and `ACTIVE` all use it, which is where a cancelled state would go, with the opening query. The list is one keyset statement over the lesson and assignment tables. Classes whose name matches `q` and, only for the `OVERDUE` filter, the lessons with an overdue student are resolved first and passed in as ids; figures are read for the page only. In the `TITLE` order the cursor holds the last lesson id, because a draft title can be too long for a cursor.
- **As built in commit 3.** Word saving stays with the lesson deck: `PUT`/`DELETE …/words/{wordId}`, `savedWordIds` and `savedWordCount` come with commit 4, `quiz` with commit 6. `progress` is `{sentences[]{cueIndex, watched, selfRating, shadowTries, dictationBest, dictationTries}, completedAt, finishedAt, late}`; `finishedAt` equals `completedAt` until the quiz exists. Answers return `{progress, sentenceCardCreated}`; the lesson sentence, its video and translation come from the pinned revision, so the client sends only the try. A shadowing rating is logged as score 0, 60 or 100. An answer id already stored for the student returns the current progress and changes nothing. Student writes refuse in this order: 404, `NOT_OPEN`, `CLASS_ARCHIVED`, `STEP_NOT_ASSIGNED`, `SENTENCE_NOT_FOUND`. `GET …/students/{studentId}` answers `{student, sentences[]}`; an unknown student is `VIDEO_ASSIGNMENT_STUDENT_NOT_FOUND`. `sentences[]` of the assignment lists every key sentence, also the untouched ones.
- **As built in commit 4.** A lesson deck is `lesson-<lessonId>`, kind `LESSON`, titled with the lesson title of the revision the word was saved from; `GET /api/review/decks` lists own, video, then lesson decks, and `deck=lesson-<id>` filters the queue and the card list. `savedWordIds` is in `progress`, `savedWordCount` in the teacher's student view. An unknown word id is 404 `VIDEO_ASSIGNMENT_WORD_NOT_FOUND`. Removing a word takes its sentence off the card only if it was saved in this assignment and no other saved word of that sentence has the same base form; a sentence the student also saved from the video player is the same source, so it goes too. A reminder is checked in this order: text and students (400), `NOT_OPEN`, `ALL_FINISHED` (also when nobody is assigned), then each student (`STUDENT_NOT_FOUND`, `STUDENT_FINISHED`). Its notice is `REMINDER` with the text as note, dedupe key `video-assignment-reminder-<id>`. `reminders[]` is oldest first.
- **As built in commit 5.** `VideoAssignmentFeed` is in `application/videolesson/support`; no assessment file changed. A lesson is listed by the same rule as the roster, so a removed student or one who joined after the due date does not see it. When every class of the student that has it is archived, an unfinished lesson is `MISSED` with `canStart` false, because it takes no more work. `canStart` is true from opening until completion, also after due. `publishedAt` is `opensAt` once open. `lastHandedInAt` is the completion time; `lastHandInKind` and every attempt and score field are empty. With the video feature off the feed gives nothing. A video item's id is the assignment id, and can equal an exam round id: clients key rows by `kind` and `id`.
- **As built in commit 6.** Assessment gets `api.RoundStandings` (`heads(roundIds)`, `of(roundIds, studentIds)`, with `RoundHead`, `RoundStanding`, `RoundStandingState`), read by `RoundStandingReader` through its own port and two batched queries; no existing assessment class changed. A running paper past its deadline and grace counts as handed in at the deadline, and a round counts as closed by its times even before the worker stores it. Shapes: `POST …/assignments` takes `quizRoundId?` (404 `VIDEO_ASSIGNMENT_QUIZ_NOT_FOUND` for an unknown, foreign or malformed id, 409 `VIDEO_ASSIGNMENT_QUIZ_NOT_USABLE`); the assignment summary has `quiz {roundId, name}?`; roster rows have `quiz?`, `progress` has `quiz {roundId, name, state}?`, states `NONE`, `HANDED_IN`, `MISSED`, `WAITING`; roster status gains `QUIZ_MISSED`. `completedAt` stays the time the steps were done; `finishedAt` and `late` include the exam. In the to-do list a missed exam makes the lesson `MISSED`. The round is checked once, when the lesson is given: later changes to its classes are not watched, and students follow its standing.
- **Limits beyond §3.** A draft: title 500, channel 300, 200 words of 1,000 characters each (the columns and what an autosave may hold). Always: `language` and `convertedFrom` from the transcript language list; word ids are chosen by the editor, at most 64 characters and unique; reading pieces are empty or spell the cue's text, 2,000,000 reading characters in all; no U+0000 or lone surrogate. Saving trims title, words and meanings, keeps each key cue once in order, and refuses a blank caption.
- **Summary**: `id, lessonId, title, classes[]{id, name, archived}, opensAt, dueAt, steps[], quiz, students, completed, overdue, completionRate`.
- `status`: `DRAFT, UNASSIGNED, ACTIVE` (some due date ahead)`, ENDED`; filter also `OVERDUE` (has an overdue student). `sort`: `UPDATED, DUE, TITLE`.
- Error codes: new enum `VideoLessonErrorCode` + factory `VideoLessonErrors` in `api/error`, codes `VIDEO_LESSON_…` and `VIDEO_ASSIGNMENT_…` followed by the names above, plus `…_NOT_FOUND`, `VIDEO_LESSON_VERSION_MISMATCH` (412), `VIDEO_LESSON_INVALID_PRECONDITION`. ETags: `VersionETags` (platform), as in `VideoLibraryController`.
- The database pages the list; assignments, members, progress (and standings) are read in one batch each for the lessons of the page; no query per card.

## 5. What existing things change

| Existing | Change | Breaking? |
| --- | --- | --- |
| `trellis-learning-content/build.gradle.kts` | + `:trellis-classroom`, `:trellis-notification` (commit 2), `:trellis-assessment` (commit 5). ADR 0015 and 0020 allow it; update the module map in `docs/architecture/backend.md` | No |
| `RecordPracticeAnswerUseCase` | Its body moves to a shared `PracticeAnswerLog` in `application/video/support`; same endpoint and answers | No |
| `PracticeAnswer`, `PracticeAnswerRepository`, `JpaPracticeAnswerRepository` | + `clientAnswerId`, + `hasClientAnswer(learnerId, id)` | No |
| `SaveWordUseCase`, `RemoveWordSourceUseCase` | Shared part moves to `WordCards` in `application/review/support` (next to `SentenceCards`); `CardSourceRepository` + `findBySentence(cardId, videoId, startMs)` | No |
| Lesson deck: `DeckKind`, `ReviewCard`, `ReviewCardEntity`, `ReviewCardJpaRepository`, `JpaReviewCardRepository`, `JpaReviewQueries`, `ReviewCardMapper`, `ReviewDecks`, `CardFilter`, `ReviewQueries`, `ListDecksUseCase`, `DeckRefView`, `DeckView` | + `LESSON`, deck id `lesson-<id>`, title = `lesson_title` | **New enum value** in `/api/review/**`: the web's `DECKS` map (`review.mappers.ts:87`) must be released with it |
| `config/web.yml` `large-paths` | + `/api/video-lessons/**`: a long lesson passes the 1 MB cap | No |
| `config/rate-limit.yml`, `VideoRateLimitPolicies`, `VideoRateLimitConfiguration` | + `video-lesson-write` 120/PT1M (autosave), `video-assignment-reminder` 10/PT1M, `video-assignment-progress` 120/PT1M | No |
| Class archive | Can now also be refused for `VIDEO_ASSIGNMENT` (kind already documented in `ClassArchiveBlocker`) | No |
| `/api/me/assignments` | Also returns kind `VIDEO` (commit 5); enum value exists, `ListMyAssignmentsUseCase` merges every `AssignmentFeed`, no change in `trellis-app` | No |

## 6. Code layout and what to copy

Feature `videolesson` in `io.trellis.learningcontent`: `domain/videolesson/{model,policy,value}`, `application/videolesson/{port,support,mapper,view,usecase/{authoring,assigning,studying,reviewing,scheduling}}`, `infrastructure/persistence/videolesson`, `web/rest/{VideoLessonController,VideoAssignmentController,MyVideoAssignmentController}` with `dto/videolesson`. Permissions: `api/security/VideoLessonPermissions`. Pure rules (`LessonProgress`, `RosterStatus`, `WeakSentences`, `LessonContentRules`) live in `domain/videolesson/policy` and are unit-tested.

| New | Copy from `trellis-assessment` `application/round/…` |
| --- | --- |
| `VideoLessonLoader`, `VideoAssignmentLoader` | `support/RoundLoader`; id parsing as `application/support/Caller` |
| `AssignmentRoster` | `support/RoundRoster`, over `ClassRoster`; names from identity's `UserDisplayNames.namesOf` |
| `AssignVideoLessonUseCase` | `support/RoundAudiences` (own, active, held) |
| `OpenDueVideoAssignmentsUseCase`, `VideoAssignmentScheduleWorker` | `usecase/scheduling/SettleDueRoundsUseCase`, `infrastructure/messaging/RoundScheduleWorker` (`@ConditionalOnServingApp`, `@DistributedLock`, every 30 s) |
| `VideoAssignmentNotices` | `support/RoundNotices` (batches of 500, outbox) |
| `RemindVideoAssignmentUseCase` | `usecase/participants/SendRoundReminderUseCase` |
| `VideoAssignmentArchiveBlockers` | `support/RoundArchiveBlockers` |

Notices: `InboxDeliveryRequestedV1`, subject lesson title, context channel, target `InboxTargetType.VIDEO_ASSIGNMENT`. Subject is cut to 200 characters.
**Dedupe keys** `video-assignment-<id>` and `video-assignment-reminder-<id>`: rounds use the bare round id for `ROUND_OPENED`, so a bare assignment id would swallow notices. Save, assign and remind are `@Audited`.

## 7. What makes each write happen once

| Write | Guard |
| --- | --- |
| Create lesson, assign, remind | `@Idempotent` keyed by actor + `Idempotency-Key`, as `CreateQuestionBankUseCase` |
| Draft, save, discard | `UPDATE … WHERE version = :expected`. A repeated save answers 412, never a second revision; unique `(lesson_id, number)` behind it |
| Assign twice at once | One transaction: `ClassRoster.lockClasses`, then the lesson row `FOR UPDATE`, then rule 9. Two assigns of one lesson queue; an archive waits for the class lock and then sees the blocker |
| Opening notice | Row locked, `opened_at` set and outbox appended in one transaction. Assigning with `opensAt ≤ now` does it at once; the job uses `FOR UPDATE SKIP LOCKED`, 50 a batch |
| Student write | `INSERT … ON CONFLICT DO NOTHING` on progress, then that row `FOR UPDATE`. Two devices queue, so both sentences count and `completed_at` is set once |
| Same answer sent again | Under that lock: `clientAnswerId` already stored → return the progress, change nothing. The unique index is the backstop |
| Watched, words | PUT and DELETE state the result, so repeating changes nothing |

Lock order everywhere: classes → lesson → assignment → progress → practice answer → review card.

## 8. Web (`trellis-web`, own branch)

**Live with this ticket:** `/studio/video-lessons`, `/new`, `/[lessonId]`, `/[lessonId]/edit`, `/learn/assignments/video/[assignmentId]`, the video section of the class page, video rows in the to-do list, lesson decks in review.

- `src/mocks/domains.ts`: `MOCK_DOMAIN.VIDEO_LESSONS`; `isVideoLessonsMocked` is also true when classes or video are mocked.
- New `src/entities/videoLessons/videoLessons.{api,constants,mappers,queries,types}.ts`, shaped like `entities/classes`. Types come from the contract package.
- New switches `studio/videoLessons/live/VideoLessonSwitches.tsx` and `learner/assignments/videoLesson/live/VideoAssignmentSwitch.tsx`, as `studio/sessions/live/RoundSwitches.tsx`. The five route files drop the `MOCK_DOMAIN.AUTH` → `notFound` gate and render the switch.
- Reuse the present components by giving them plain props instead of the sample store; live containers do the loading. Five states, 375 px, vi/en/zh in `videoLessons.json`.
- `studio/groups/live/LiveClassDetail.tsx`: add the section. `learner/assignments/live/LiveAssignmentsBoard.tsx`: link `VIDEO` rows. `shared/navigation/appAreas.ts`: open both prefixes when not mocked.
- `useLessonDraft.ts`: live, wait 2 s after typing, one request at a time, carry the ETag; on 412 say it was changed elsewhere and offer to reload. Report player embed errors to `/embedding`.
- Student answers: `clientAnswerId` from `crypto.randomUUID()`, kept until the server confirms; "not saved yet" while offline. Resume = first undone key sentence of the first undone step.
- `AssignVideoDialog`: handle `ALREADY_GIVEN` by naming class and due date. Change the mock too (`videoLessons.preview.ts`): rules 9 and 23.
- `entities/learning/review/review.mappers.ts`: map `LESSON`. Release this together with backend commit 4: without it the review page meets an unknown deck kind.

**Hidden on the real API until commit 6:** exam selector in `AssignVideoDialog`, exam line and `quizMissed` for teacher and student.
**Hidden, not in this ticket:** video upload (TL-205), switching Chinese script and word suggestions (sample data only). Caption files `.vtt`/`.srt` stay: the browser reads them and sends cues without a `transcriptId`. Teacher and student homes stay on sample data (TL-182, TL-216).

## 9. Commits

Each ends with `./gradlew spotlessApply` and `./gradlew build`; endpoint changes also run `./gradlew :trellis-app:exportApiContracts`, `build-logic/scripts/contracts/generate.sh` and `pnpm build` in `contracts/packages/npm`. API tests go to `trellis-app/src/test/java/io/trellis/app/videolesson/`, using `ClassroomApi`, `RoundApi`, `IdentityFixtures`, `MutableClock`.

| # | Commit | Done when, and tests | Size |
| --- | --- | --- | --- |
| 1 | `feat(video-lesson): write and save video lessons` — `018`, lesson endpoints, permissions, `large-paths` | Rules 1–6 except assigning. `VideoLessonApiTest`: limits at and over each edge, other teacher and student 404, stale ETag 412, save twice makes one revision, draft kept apart and discarded. Unit: `LessonContentRules` | L |
| 2 | `feat(video-lesson): give lessons to classes` — `019`, assign, opening job, roster, class page read, archive blocker, list figures | Rules 6–10, 19–20, 24. `VideoAssignmentApiTest`: pinned revision, two classes one student, same lesson before/at due, two assigns at once give one, notice once from job and from assign, a round with the same number still notifies, archive refused then allowed | L |
| 3 | `feat(video-lesson): students work through a lesson` — `020`, student endpoints, `PracticeAnswerLog`, sentence figures, dev seed `data/dev/009-dev-video-lessons.sql` (adds rows only) | Rules 11–17, 21–22. `VideoAssignmentWorkTest`: resume after reload, late joiner, joined after due 404, removed student, on time at due and late one microsecond after, same answer five times in parallel counts one try, two devices. Weak list equals the mock's figures on the same data; one query (`SqlStatementCapture`). No audio field in any response | L |
| 4 | `feat(video-lesson): reminders and lesson words in review` — `021`, lesson deck, `WordCards` | Rules 18, 23. Tests: 500/501 characters, after due, everyone finished 409, finished student 409; word in the lesson deck, known word stays in its deck, remove keeps an answered card; existing review tests stay green | M |
| 5 | `feat(video-lesson): videos in the to-do list` — `VideoAssignmentFeed implements AssignmentFeed`. **After TL-30 merges** | Completed → `HANDED_IN` with `late` and hand-in time; before opening `UPCOMING`; started `IN_PROGRESS`; else `TO_DO`, also after due. `name` = lesson title, `title` = channel, `closesAt` null, attempt and score fields empty. Test in `AssignmentApiTest`: video and exam merged, sorted by due date | S |
| 6 | `feat(video-lesson): end a lesson with an exam` — `022`; new `io.trellis.assessment.api.RoundStandings` (round heads; standing and first hand-in for many rounds and students in one call), implemented in `application/round/support` | Rules 25–27; feed gives `MISSED` when steps are done and the exam is missed. Tests: cancel completes, close without hand-in, steps on time but exam late, second attempt does not move the date, exam not covering a class 409 | M |
| 7 | Web A: studio screens, class page, review deck. After 4 | Real API, no sample data, no ids on screen; checked by hand in three languages at 375 px | L |
| 8 | Web B: student page, to-do rows, then the exam parts. After 5 and 6 | Same, plus the QA cases VID-063 to VID-108 and VID-143 to VID-153 | M |

**Shared with TL-30** (its worktree today)

| File | Who does what |
| --- | --- |
| `contracts/openapi/openapi.json`, `contracts/packages/**` | Both. Never merge by hand: take main, regenerate |
| `docs/architecture/database.dbml`, `db.changelog-schema.yaml` | Both, in different sections. Whoever merges second rebases |
| `assessment/api/AssignmentItem` | TL-30 adds five fields (`late` among them). Commit 5 only constructs it, no new field |
| `RoundRoster`, `StudentRounds`, `RoundParticipants` | Commit 6 reads their patterns; put new code in a new class and leave these unchanged |
| `AttemptRepository`, `JpaAttemptRepository`, `ExamAttemptJpaRepository` | Commit 6 adds one batched read of first hand-ins; TL-30 adds others |
| Web: `LiveAssignmentsBoard.tsx`, `AssignmentStatusBadges.tsx`, contract package | TL-30 changes them now; Web B after it |

Commits 1–4 touch only the first two rows.

## 10. Not here

Uploads and speech recognition (TL-205); pronunciation scoring or stored audio; a notice when a student finishes; changing the due date of or cancelling an assignment ([TL-227](https://tama-nguyen.atlassian.net/browse/TL-227)), deleting one, and deleting or archiving a saved lesson (neither mock nor SRS has them); homes (TL-182, TL-216); IPA for English.

## 11. Open questions

None blocks commit 1. Until the owner answers, build as recommended.

| # | Question | Recommended |
| --- | --- | --- |
| 1 | Who grades a dictation? | The browser, as `/api/video-practice/answers` already does; the server checks 0–100 and keeps counts. No mark depends on it (VID-105). A changed browser could fake a score |
| 2 | How does the server learn that a video refuses embedding? | From the teacher's player (rule 6). A direct API call that never opened the editor is not caught. Let the transcript worker report it in a later ticket |
| 3 | A teacher assigned the wrong class or date: how to correct it? | Not here; without it the only way is to wait until the due date. [TL-227](https://tama-nguyen.atlassian.net/browse/TL-227) "change the due date of an assignment and cancel an assignment" does it |

**Decided.** Making a lesson needs `video-study:use` for the transcript look-up, which teachers had only through `learner`. Owner, 2026-12-24: granted in 018.
