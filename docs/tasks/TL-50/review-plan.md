# Saved words, sentence cards and FSRS review: plan

Jira: [TL-50](https://tama-nguyen.atlassian.net/browse/TL-50) and
[TL-51](https://tama-nguyen.atlassian.net/browse/TL-51). Roadmap
(`docs/tasks/TL-207/backend-integration-roadmap.md`, order 4, §4.2). Status: plan, 2026-12-24, written
against backend `origin/main` `b199a785` and web `origin/main` `85bc2a1`. It comes after TL-201 and
before TL-184 + TL-187.

## 1. Result

A student saves a word or a sentence from their own video. A sentence they miss once, or get shaky
twice in a row, becomes a card by itself. They review every card in one queue, and the server
schedules each answer with FSRS. The schedule is the same on every device, a retried answer is stored
once, two devices answering the same card get one accepted answer and one 409, and only the last answer
can be undone. The word list, the card page, topics, decks, the 14-day forecast and the sentence card
settings all run on the real API.

**Not here:**
- the streak, the 04:00 change of TL-160's `study_date`, the calendar, retention and the minutes
  estimate (TL-184 + TL-187);
- words saved inside teacher video lessons, and lesson decks (TL-197);
- own sets (TL-217) and review games (TL-218);
- automatic topics (TL-219).

## 2. Where the sources disagree, and what this plan follows

| Topic | Jira | Roadmap + mock + decisions | This plan |
| --- | --- | --- | --- |
| Scheduler | TL-51: SM-2; FSRS stays in TL-52 | FSRS-6, equal to `ts-fsrs` 6.0.1 (§4.2) | **FSRS**. The roadmap is newer and approved by the owner |
| Daily limits | TL-51: the learner's `daily_new_limit` / `daily_review_limit` | Fixed at 10 and 100; drop the columns (§4.2, QA C07) | **Fixed** |
| Event | TL-51: emit `review.completed` | No event without a consumer (§3) | **No event.** The streak lives in the same module and comes in TL-187 |
| Undo | — | Decision 3: mark the row undone | **Mark undone.** The mock deletes the row, so the web changes too |
| "Make cards from my saved items" → item set | TL-50 | Own sets are TL-217 | **Out** |
| Collections | TL-50 (TL-186) | Decks: own words, one per video, lessons later | **Decks as in the mock** |
| Unique save | Same video segment + word saves once | One card per base form, and each sentence is added to it once | Both: one card per `(language, lemma)`, one source per `(video, start ms)` |

## 3. Module and placement

- **Module:** `trellis-learning-content`, new feature `review` (roadmap §3). No new module, so no
  module ADR.
- **ADR 0022 — "FSRS on the server, pinned to ts-fsrs"** (0021 belongs to TL-201; check the number
  when the branch starts). It records:
  - why the algorithm is a Java port and not a library;
  - that `contracts/testdata/fsrs-6.json` is the contract between Java and the web;
  - that the version string `fsrs-6/ts-fsrs-6.0.1` is stored on every log row;
  - how to upgrade: a new version string, the old rows keep theirs, history is never rescheduled.
    This covers TL-51's "parameter updates never rewrite history".
- **Packages:**

| Layer | Package | Holds |
| --- | --- | --- |
| domain | `domain/review/model` | `ReviewCard`, `ReviewLog`, `CardSchedule`, `CardSource`, enums `CardType`, `CardState`, `Rating`, `DeckKind`, `WordTopic` (18), `TopicChoice`, `CardAction` |
| domain | `domain/review/fsrs` | the FSRS-6 port: `FsrsParameters`, `FsrsModel`, `FsrsScheduler` (pure Java, no Spring) |
| domain | `domain/review/policy` | `ReviewQueuePlan` (the mock's `dayQueue` mixing), `SentenceCardRule` (`needsSentenceCard`), `Lemmas`, `SentenceKeys`, `SearchText` |
| domain | `domain/video/value/StudyDay` | the study day (§7) |
| application | `application/review/{usecase/<capability>,port,support,view,mapper,validation}` | capabilities: `saving`, `reviewing`, `managing`, `reading`, `settings` |
| infrastructure | `infrastructure/persistence/review` | entities, Spring Data repositories, `Jpa*` adapters, `*EntityMapper` |
| web | `web/rest/ReviewQueueController`, `ReviewCardController`, `ReviewWordController`, `ReviewSettingsController`, `web/rest/dto/review` | thin controllers |

- **Learner:** `VideoLearners.resolve(ctx)`, the same `video_learner` row that video practice uses.
  `review_card.learner_id` is `video_learner.id`.

## 4. Tables

These follow ADR 0004: Long keys from sequences owned by their column, no foreign keys, `TIMESTAMPTZ`
times, and a `--comment` and a `--rollback` on each changeset. The next free numbers on `main` are
learning-content **011, 012, 013**. TL-201 adds only platform and assessment files; check again on the
branch base.

### 4.1 `learning-content/011-review-card.sql` — `review_card`, `review_card_source`, `review_log`

**`review_card`**

| Column | Type | Note |
| --- | --- | --- |
| `id` | BIGINT seq | |
| `learner_id` | BIGINT NOT NULL | `video_learner.id` |
| `card_type` | VARCHAR(16) | `WORD`, `SENTENCE` |
| `language` | VARCHAR(35) | as `video_practice_answer.language` |
| `card_key` | VARCHAR(1000) | the lemma for a word; the normalized sentence (§8) for a sentence |
| `surface` | VARCHAR(1000) | the form saved, or the sentence |
| `meaning` | VARCHAR(1000) NOT NULL | may be empty for a sentence without a translation |
| `note` | VARCHAR(2000) NOT NULL DEFAULT '' | |
| `part_of_speech` | VARCHAR(16) NULL | `NOUN`, `VERB`, `ADJ`, `ADV` |
| `pronunciation` | JSONB NOT NULL DEFAULT '[]' | array check |
| `search_text` | VARCHAR(4000) NOT NULL | the surface, lemma, meaning and reading with accents and case removed (`đ` → `d`), for the accent-free search |
| `topic` | VARCHAR(32) NULL | one of the 18; CHECK `card_type = 'WORD' OR topic IS NULL` |
| `topic_choice` | VARCHAR(16) NOT NULL DEFAULT 'AUTOMATIC' | `AUTOMATIC`, `LEARNER` |
| `deck_kind` | VARCHAR(16) | `OWN`, `VIDEO` (TL-197 adds `LESSON` and a `lesson_id`) |
| `youtube_video_id` | VARCHAR(11) NULL | the sentence's video; required for `SENTENCE` (CHECK) |
| `transcript_id` | BIGINT NULL | |
| `segment_start_ms`, `segment_end_ms` | BIGINT NULL | required for `SENTENCE` |
| `video_title` | VARCHAR(300) NULL | copied, so the card still names its video after the video leaves the library |
| `spoken_in_video` | BOOLEAN NULL | false when the transcript is a translation |
| `state` | VARCHAR(16) | `NEW`, `LEARNING`, `REVIEW`, `RELEARNING` (FSRS state) |
| `suspended_at` | TIMESTAMPTZ NULL | suspended when set; the FSRS state is kept, so no `resume_state` is needed |
| `buried_until` | TIMESTAMPTZ NULL | |
| `due_at` | TIMESTAMPTZ NOT NULL | |
| `stability`, `difficulty` | DOUBLE PRECISION | |
| `reps`, `lapses`, `learning_step`, `scheduled_days` | INTEGER, CHECK ≥ 0 | |
| `last_reviewed_at` | TIMESTAMPTZ NULL | |
| `created_at`, `updated_at` | TIMESTAMPTZ | |
| `version` | BIGINT | every change bumps it, as the mock's `revision` |

Indexes:
- partial unique `uq_review_card_word (learner_id, language, card_key) WHERE card_type = 'WORD'`;
- partial unique `uq_review_card_sentence (learner_id, youtube_video_id, md5(card_key)) WHERE card_type =
  'SENTENCE'`. A 1000-character CJK key can pass the btree size limit, hence the hash;
- `ix_review_card_learner_due (learner_id, due_at, id)`: the queue, the forecast, the "due" sort;
- `ix_review_card_learner_created (learner_id, created_at, id)`: new cards in age order, the "added" sort.

**`review_card_source`** holds the sentences a word was met in. One card has many sources.

| Column | Note |
| --- | --- |
| `id`, `card_id`, `learner_id` | `learner_id` is copied so every read is scoped without a join |
| `sentence` VARCHAR(1000) | |
| `youtube_video_id` VARCHAR(11) | |
| `transcript_id` BIGINT NULL | |
| `segment_start_ms`, `segment_end_ms` | |
| `created_at` | |

Indexes: unique `(card_id, youtube_video_id, segment_start_ms)` (the Jira duplicate rule); index
`(learner_id, youtube_video_id)` for "what have I saved in this video".

**`review_log`** is append-only. Undo sets `undone_at`. No other column is ever updated.

| Column | Note |
| --- | --- |
| `id`, `learner_id`, `card_id` | `card_id` stays when the card is deleted |
| `client_review_id` VARCHAR(64) | |
| `card_type` VARCHAR(16), `word` VARCHAR(1000) | copied, so today's counts and the history survive a deleted card |
| `rating` | `AGAIN`, `HARD`, `GOOD`, `EASY` |
| `state_before`, `state_after` | |
| `reviewed_at` TIMESTAMPTZ, `study_date` DATE | `study_date` uses the 04:00 study day (§7), fixed at write time |
| `elapsed_days` NUMERIC(9,2), `scheduled_days` INTEGER, `due_after` TIMESTAMPTZ | |
| `duration_ms` INTEGER | 0 to 300 000 |
| `algorithm_version` VARCHAR(40) | |
| `schedule_before` JSONB NOT NULL | the card's FSRS fields before the answer; what undo puts back; object check |
| `version_after` BIGINT | the card version this answer produced; undo requires the card still to be at it |
| `undone_at` TIMESTAMPTZ NULL | |

Indexes:
- unique `uq_review_log_client (learner_id, client_review_id)`;
- `ix_review_log_learner_time (learner_id, reviewed_at DESC, id DESC)`: the last answer, and TL-184's
  calendar;
- `ix_review_log_learner_day (learner_id, study_date)`: today's counts;
- `ix_review_log_card (card_id, reviewed_at)`: the card's history.

### 4.2 `learning-content/012-video-learner-review-settings.sql`

- Drop `ck_video_learner_limits`, `daily_new_limit` and `daily_review_limit`.
- Add `sentence_cards_automatic BOOLEAN NOT NULL DEFAULT true` and
  `sentence_cards_per_day INTEGER NOT NULL DEFAULT 5`, with CHECK `BETWEEN 0 AND 20`.
- The rollback adds the old columns back with 20 / 200 and drops the new ones.

### 4.3 `learning-content/013-practice-answer-outcome.sql` (commit 3)

`video_practice_answer` gains:
- `outcome VARCHAR(16) NOT NULL` (`MISSED`, `SHAKY`, `FINE`);
- `self_rating VARCHAR(8) NULL` (`HARD`, `OK`, `GOOD`);
- `context VARCHAR(16) NOT NULL DEFAULT 'SELF_STUDY'` (`SELF_STUDY`, `REVIEW`, `LESSON`);
- `sentence_key VARCHAR(1000) NULL`.

In the same changeset:
- **Backfill existing rows in SQL:**
  - `DICTATION`: ≥ 90 is fine, ≥ 60 is shaky, otherwise missed;
  - `FILL_BLANK`: 100 is fine, ≥ 1 is shaky, otherwise missed;
  - `SHADOWING`: `answers->>0` `good` / `ok` / `hard` gives the outcome and `self_rating`.
- Old rows keep `sentence_key` null. The card rule ignores them, so a sentence missed before the
  upgrade needs one more miss. No real users exist yet.
- Widen `ck_video_practice_answer_kind` with `LISTEN_REPEAT` if question 1 is accepted.
- Add index `ix_video_practice_answer_sentence (learner_id, youtube_video_id, md5(sentence_key),
  answered_at DESC) WHERE sentence_key IS NOT NULL`.

### 4.4 Permissions, data and docs

- **Permissions:** none new. Every endpoint uses `video-study:use`, which `learner` and `platform-admin`
  hold already (`005-learning-content-roles.sql`). Access is decided by ownership, so a card that is not
  the caller's is 404 (roadmap §5). There is no grant scope, because a teacher never reads a student's
  cards (TL-51, QA VID-104).
- **Dev seed `data/dev/004-dev-review-cards.sql`** for `member@example.test`: about 12 cards across every
  state, `passion` with two sources, `harbor` never answered, one sentence card, and a few log rows. It
  supports the browser QA in §12.
- **`docs/architecture/database.dbml`** changes in the same commit as each changeset.

## 5. FSRS on the server

- **Port, not a library.** No Java library follows `ts-fsrs` 6's middleware chain. `DefaultScheduler`
  with `version: "FSRS-6"` runs these steps in order: desired retention → fuzz (off) → stats → scheduled
  days → learning steps → maximum interval → monotonic interval. It also uses the FSRS-6 default weights,
  `fractionalDays = false`, and short-term on. The builder ports
  `node_modules/ts-fsrs/dist/fsrs-6-*.mjs` and the default middleware chain from `dist/index.mjs` at
  exactly 6.0.1, into `domain/review/fsrs`. It is MIT-licensed: keep the copyright line in the file
  headers and add an entry to `NOTICE.txt`.
- **Parameters** are constants in `FsrsParameters`: retention 0.9, learning steps 1 min and 10 min,
  relearning 10 min, at most 365 days, no fuzz, `ALGORITHM_VERSION = "fsrs-6/ts-fsrs-6.0.1"`.
- **Same mapping as `reviewScheduler.ts`:**
  - `RELEARNING` uses learning scheduling status;
  - `learningStep`, `scheduledDays`, `reps` and `lapses` are carried over;
  - a suspended card is never scheduled (409).
- **Vectors:**
  - **Generator.** The web repo already pins `ts-fsrs` 6.0.1, so the generator lives there:
    `scripts/generate-fsrs-vectors.mjs`. It writes `contracts/testdata/fsrs-6.json` into the backend
    checkout given by `TRELLIS_BACKEND_DIR`, and the file's header names the script, says "do not edit"
    and gives the ts-fsrs version.
  - **Content.** It starts with the parameter set, then about 200 cases from a fixed seed. Each case
    starts from a new card or a given schedule and takes 1 to 15 answers, with gaps from 30 seconds to
    400 days. Cases cover:
    - all four ratings on a new card;
    - both learning steps;
    - a lapse into relearning;
    - an early review;
    - long overdue cards;
    - the 365-day cap;
    - the four previews from one state.

    After each answer the case gives the expected state, `dueAt` (ms), `reps`, `lapses`, `learningStep`,
    `scheduledDays`, `stability` and `difficulty`.
  - **Java.** `FsrsVectorsTest` in learning-content reads it through `trellis.contracts.dir`, as
    `SharedVectorsTest` does. Everything matches exactly, except stability and difficulty, which may differ
    by at most 1e-9 absolute (the last bit of `Math.pow` can differ between V8 and the JVM).
  - **Web.** `npm run contracts:check` also runs the generator with `--check` against the pinned backend
    copy, so a ts-fsrs bump or a change to `reviewScheduler.ts` that would split the two sides fails.
    A vitest case runs `scheduleAnswer` from `reviewScheduler.ts` over the same file, so the web's own
    wrapper matches too.
- **Order:** the builder writes the generator on the web branch first and runs it, and backend commit 1
  commits the JSON. The web commit that adds the script and the check follows after the backend merges.

## 6. API

Every endpoint uses `video-study:use` and the signed-in learner; another learner's card is 404
`REVIEW_CARD_NOT_FOUND`. Wire ids are decimal strings, enums are upper case (the web mapper lowers them),
and times are UTC instants.

### 6.1 Queue, answer, undo

| Method and path | Request | Response |
| --- | --- | --- |
| `GET /api/review/queue?deck&topic&language&extraNew` | filters optional | the `batch` (at most 20 card views, each with `previews`: the four ratings' `dueAt` and `scheduledDays`, computed now on the server); `counts` (`new`, `learning`, `review` over the whole day queue); `left` (`new`, `sentences`, `reviews` of today's limits); `studyDay` |
| `POST /api/review/answers` | `clientReviewId` (1–64), `cardId`, `rating`, `expectedVersion`, `durationMs` | 200: `card` (new version, with fresh `previews`), `answer` (`rating`, `reviewedAt`, `dueAfter`, `scheduledDays`) |
| `POST /api/review/answers/{clientReviewId}/undo` | — | 200: `card` restored |

**Queue.** This is the mock's `dayQueue` and the same SQL serves the home's counts.
1. **Learning:** cards in `LEARNING` or `RELEARNING` due within now + 20 min.
2. **Reviews:** cards in `REVIEW` due before the next study day's start, most overdue first, at most
   100 minus today's reviews.
3. **New sentence cards:** oldest first, at most the smaller of (10 − today's new) and (the sentence
   setting − today's new sentences).
4. **New words:** the rest of the new allowance.

Each list is one SQL query with a `LIMIT`. Every list excludes suspended and buried cards.
`ReviewQueuePlan` then puts one new card after every four due ones. `extraNew=true` allows 20 new cards
and 20 new sentences. Today's counts read `review_log` by `(learner_id, study_date)` with
`undone_at IS NULL`:
- new = `state_before = NEW`;
- new sentences = the same with `card_type = SENTENCE`;
- reviews = `state_before = REVIEW`.

**Answer**, in one transaction. `@RateLimited("review-answer")` is `120/PT1M` per actor.
1. Look up `(learner, clientReviewId)` in the log first.
   - Found with the same card and rating: replay 200 with the stored answer and the card as it is now.
   - Found with a different card or rating: 409 `REVIEW_ANSWER_ID_REUSED` (REV-033).
2. Lock the card with `SELECT … FOR UPDATE` (owner-scoped).
   - Missing: 404.
   - Suspended: 409 `REVIEW_CARD_CHANGED`.
   - `version ≠ expectedVersion`: 409 `REVIEW_CARD_CHANGED`, with the current version in the problem.
3. `now = DatabaseInstants.now(clock)`; `FsrsScheduler.review(schedule, rating, now)`. The server
   ignores any schedule the client sends (REV-019); unknown fields are dropped by Jackson.
4. Insert the log row. The card lock queues retries of the same answer behind each other, so a retry
   reaches step 1 after the first commit and replays. A unique violation on `uq_review_log_client` is
   still caught and turned into the replay.
5. Update the card `WHERE version = :v` (`requireUpdated`), clear `buried_until`, bump `version`.

**Why 409 and not 412 here.** An answer is a POST that appends a log row, so the expected version
travels in the body, and the roadmap's done-when asks for 409. The card's own edits (§6.2) use
`If-Match` and 412, as everywhere else.

**Undo.**
- Only the learner's newest log row can be undone, and only while it is not undone yet.
- Unknown id: 404.
- Not the newest, already undone, card deleted, or card no longer at `version_after` (changed in
  another tab): 409 `REVIEW_UNDO_REFUSED`.
- Otherwise restore `schedule_before`, bump the version, set `undone_at`.
- Counts, and later the streak, skip undone rows (decision 3). A second undo finds the newest row already
  undone, so it is refused (REV-035).

### 6.2 Saving and managing cards

| Method and path | Request | Response / rule |
| --- | --- | --- |
| `POST /api/review/words` | `surface`, `meaning`, `language`, `partOfSpeech?`, `pronunciation?`, `source` (`videoId`, `transcriptId?`, `startMs`, `endMs`, `sentence`) | 201 new card; 200 when the lemma's card exists (the source is added once; an empty meaning takes the new one). Deck `OWN`, topic none |
| `DELETE /api/review/cards/{id}/sources/{sourceId}` | — | removes one sentence. A card never answered and left with no source is deleted; an answered card stays with its history (REV-011..013) |
| `POST /api/review/sentences` | `videoId`, `transcriptId?`, `startMs`, `endMs`, `sentence`, `translation`, `language`, `videoTitle`, `spokenInVideo` | 201 / 200 (one card per learner, video and normalized sentence). A save always makes the card, even when automatic is off |
| `DELETE /api/review/sentences/{cardId}` | — | un-save: deletes a card never answered, unless a miss would make it anyway (mock `removeSentenceCard`); otherwise 409 `REVIEW_SENTENCE_KEPT` |
| `GET /api/review/videos/{videoId}/saved` | — | the player's saved state: words (`cardId`, `sourceId`, `surface`, `startMs`) and sentence cards (`cardId`, `startMs`, `endMs`) |
| `GET /api/review/cards?q&state&cardType&deck&topic&language&forgetful&sort&first&after` | `sort` = `DUE`, `ADDED`, `LAPSES`, `NAME`; `topic=NONE` for unsorted | keyset page `{items, nextCursor, hasNext}`, cursor = sort value + id; `q` matches `search_text` with accents removed |
| `GET /api/review/cards/totals` | — | counts per bucket (`new`, `learning`, `young`, `mature` at 21 days, `suspended`), total, languages |
| `GET /api/review/cards/{id}` | — | card view, sources, history (`rating`, `stateBefore`, `reviewedAt`, `studyDate`, `scheduledDays`, `dueAfter`, `durationMs`, `undone`), with an `ETag` |
| `PUT /api/review/cards/{id}` with `If-Match` | `meaning` (required, ≤ 1000), `note` (≤ 2000) | 200, or 412 when stale |
| `POST /api/review/cards/actions` | `cardIds` (1–200), `action` = `SUSPEND`, `RESUME`, `BURY`, `RESET`, `DELETE` | `{changed}`; cards that are gone or not the caller's are skipped, as in the mock. `BURY` = until the next study day's start. `RESET` = a new schedule. `DELETE` removes the card and its sources and keeps the log |
| `PUT /api/review/cards/topic` | `cardIds`, `topic` (one of 18, or null) | sets `topic` and `topic_choice = LEARNER` on word cards; sentences are skipped |

**Card view:** `id`, `version`, `cardType`, `surface`, `lemma`, `meaning`, `note`, `partOfSpeech`,
`pronunciation`, `language`, `topic`, `topicChoice`, `deck` (`id` `own` or `video-{videoId}`, `kind`,
`title`), `sentence` (video fields) or null, `sources`, `state` (the FSRS state, or `SUSPENDED`), `dueAt`,
`buriedUntil`, `stability`, `difficulty`, `reps`, `lapses`, `learningStep`, `scheduledDays`,
`lastReviewedAt`, `createdAt`. The card's face (word to meaning, cloze, listening) stays a client rule.

### 6.3 Topics, decks, forecast, settings

| Method and path | Response |
| --- | --- |
| `GET /api/review/topics` | per topic with words: `count`, `known` (interval ≥ 21 days), `latestAt`, `languages`, `today` (due words in the topic, capped by the reviews left, plus new words, capped by the new cards left); plus the unsorted count. One `GROUP BY`, caps applied in the use case |
| `GET /api/review/decks` | `own` and one per video: `kind`, `title`, `due` (before the next day's start), `fresh`, `total`. One `GROUP BY` |
| `GET /api/review/forecast?days=14` | `[{day, count}]` of the active cards' effective due (later of `due_at` and `buried_until`), grouped in SQL by `((due AT TIME ZONE :zone) - INTERVAL '4 hours')::date`. Overdue goes to today |
| `GET /api/review/settings` | `sentenceCardsAutomatic`, `sentenceCardsPerDay`, and the fixed `newPerDay` 10 / `reviewsPerDay` 100 for display; `ETag` = learner version |
| `PUT /api/review/settings` with `If-Match` | the first two; `sentenceCardsPerDay` 0–20, otherwise 400 (REV-010); 412 when stale |

Rate limits in `config/rate-limit.yml` (with `SensitiveProperties`): `review-answer: 120/PT1M`,
`review-write: 60/PT1M` for saves, edits, actions and settings. Reads are not limited.

## 7. Limits change and the study day

- **`video_learner`:**
  - remove `dailyNewLimit`, `dailyReviewLimit`, their defaults, maximums, checks and messages from
    `VideoLearner`, the entity, `UpdateVideoLearnerSettingsCommand` / `Request` / `Validator`,
    `VideoLearnerView` and `VideoLearnerMapper`;
  - add the two sentence card fields to the domain record (not to `/api/video-study/me`);
  - `PUT /api/video-study/me/settings` keeps only `timeZone`. Jackson ignores unknown fields, so a web
    build still sending the old two fields keeps working during the rollout.
- **Breaking change** (`feat(learning-content)!`). New entry "The daily card limits are fixed" in
  `docs/how/breaking-changes.md`:
  - what changed: the two fields left the API; every student gets 10 new cards and 100 reviews a day;
  - who is affected: web and the Python SDK (`trellis-ai` regenerates `video_study_me`);
  - what to do: stop sending them.
- **Study day:** `domain/video/value/StudyDay` in learning-content, the only module that needs it today
  (`trellis-common` rule 1). It has three parts:
  - `STARTS_AT = LocalTime.of(4, 0)`;
  - `of(Instant, ZoneId)` = `LocalDateTime.ofInstant(instant, zone).minusHours(4).toLocalDate()`;
  - `start(LocalDate, ZoneId)` = `date.atTime(STARTS_AT).atZone(zone).toInstant()`.

  It is wall-clock based, so it equals the SQL twin used by the forecast. The mock instead shifts the
  instant by 4 hours; the two differ only on a daylight-saving night, never in `Asia/Ho_Chi_Minh`. This
  phase uses it for `review_log.study_date`, today's counts, bury and the forecast. TL-184 points
  `RecordPracticeAnswerUseCase` and the TL-160 recompute at the same class. Here, the practice study date
  and the streak keep midnight.

## 8. Sentence cards and `video_practice_answer`

- **Outcome is computed on the server** from the kind and the score or self-rating (thresholds in §4.3,
  constants in `PracticeOutcomes`). The client cannot claim one.
- **`RecordPracticeAnswerRequest` gains:**
  - `selfRating`: required for `SHADOWING` (and `LISTEN_REPEAT`), refused for the typed kinds;
  - `context`: optional, default `SELF_STUDY`. The review session sends `REVIEW`.
- **`PracticeAnswerView` gains** `outcome`, and `sentenceCard` (`cardId`, `created`) or null, so the
  player can say "added to review". Both changes are additive.
- **Sentence key:** `SentenceKeys.of(text)` = NFC, lower case (`Locale.ROOT`), each run of
  non-letters/non-digits (`[^\p{L}\p{N}]+`) becomes one space, trimmed. It is the mock's `sentenceKey`;
  the same key is the card's `card_key`. Changed words make a new card (REV-008).
- **Rule**, in the same transaction as the answer:
  1. append the answer with `outcome` and `sentence_key`;
  2. read the last two answers of `(learner, video, md5(key))`;
  3. if the learner's `sentence_cards_automatic` is on and `SentenceCardRule` holds (the last answer is
     `MISSED`, or both of the last two are `SHAKY`), insert the sentence card with
     `ON CONFLICT DO NOTHING` on `uq_review_card_sentence`.

  The video title and the translation come from the request when the client sends them (new optional
  `videoTitle`, `translation`), otherwise from the library entry and empty. A sentence missed many times
  has one card (REV-008); shaky, fine, shaky makes none (REV-007); automatic off makes none, but a
  manual save still does (REV-009).
- **Lemma:** `Lemmas.of(surface, language)` = NFC, trim, single spaces, lower case.
  - English adds the mock's plural rule plus a table of irregular plurals (children, men, women, people,
    feet, teeth, geese, mice, …) (REV-004).
  - Other languages keep the word as written (REV-005).

## 9. Topics

- `WordTopic` holds the 18 fixed values of `review.topics.constants.ts`, upper case on the wire.
- A new word has `topic = null`, `topic_choice = AUTOMATIC`. Nothing sets an automatic topic until TL-219.
- Adding a source to an existing word never touches its topic. The learner's choice (also "none") sets
  `LEARNER`.
- TL-219's worker must update only `WHERE topic_choice = 'AUTOMATIC'`. ADR 0022 and the column comment
  say so.
- Topic suggestions are not stored yet. The column comes with TL-219.

## 10. Web

**Flag.** Add `MOCK_DOMAIN.REVIEW = "review"` and `isReviewMocked()` like `isClassesMocked` (a mocked
sign-in keeps review mocked). Mocked, everything stays on the preview store as today. Real, the screens
use:
- `src/entities/learning/review/review.api.ts` (paths and calls through the BFF);
- `review.queries.ts` (TanStack keys per learner: queue, cards, card, totals, topics, decks, forecast,
  settings, saved-by-video; an answer invalidates queue, decks, forecast and totals);
- `review.mappers.ts` (wire → the existing `ReviewCard` / `ReviewDeck` / `TopicGroup` view types, enum
  case, deck ids).

The types come from the generated OpenAPI, pinned to the merged backend commit (`scripts/contracts.json`).

| Screen | What it needs | Real in this phase |
| --- | --- | --- |
| `/learn/review` home | `TodayCard`: due and new counts; `DeckList`; `ForecastChart`; `ProgressBlock` buckets; settings dialog; guide | Counts from `queue.counts`, decks, forecast, totals, settings. **Hidden when real:** streak, retention, minutes, `ReviewCalendar` (TL-184/187). The guide's "seen" flag stays in `localStorage` |
| `/learn/review/session` | queue batch, previews on the buttons, answer, undo, bury/suspend/delete from the session, sentence-card exercise | Yes. Previews come from the server; `ts-fsrs` loads only when mocked. A sentence card's exercise posts to `/api/video-practice/answers` with `context: REVIEW`. On 409 the session reloads that card and says so; on a replay it moves on. The client keeps the "Again comes back at the end" rule |
| `/learn/review/words` | list with filters, sorts, paging, totals, bulk suspend/resume/reset/delete, topic board, topic selector, unsorted words | Yes. **Hidden when real:** "Chuyển bộ" (no other word deck until TL-197) |
| `/learn/review/words/[cardId]` | detail, edit meaning and note (412 keeps the form), sources with "Xem đoạn", history, interval chart, actions, un-save a source | Yes |
| Own video `StudyScreen` word popover | save / un-save a word, saved state | Yes: `POST /api/review/words`, `DELETE …/sources/{id}`, `GET …/videos/{videoId}/saved`. Replaces the in-memory `useVideoStudySession` words |
| Own video `PracticeTab` / `useSentencePractice` | record the answer, card made, save / un-save sentence, `hasCard` | Yes. Send `selfRating` and `context`; read `sentenceCard`. Mastery and the practice set keep reading the preview store until a later ticket serves the attempt history per sentence |
| `SavedSentencesPanel` (IndexedDB) | the student's saved sentences of a video | Reads the server's sentence cards of that video (question 3) |
| `LearnerTimeZoneSync` | settings PUT | Sends `timeZone` only |

**Stays mock:**
- lesson word saves and lesson decks (TL-197);
- `ExamCardPractice`, `ExamGames`, `ExamsToRevisit` (TL-218);
- own-set runs (TL-217);
- topic suggestions (TL-219);
- the streak and calendar (TL-184/187);
- the mistakes notebook.

**Mock changes from the decisions:**
- `undoReviewAnswer` marks the log `undoneAt` instead of deleting it;
- `todayCounts`, `reviewsByDay`, `streakDays` and `batchSummary` skip undone rows (decision 3).

**UI rules:** five states, vi/en/zh, keyboard (1–4, space, z), 375 px, no raw ids on screen (card ids
appear only in the URL), no side stripes, toasts through the app toast.

## 11. Commits

Backend branch `feat/TL-50-review-cards`.

| # | Message (no ticket id) | Content | Done when |
| --- | --- | --- | --- |
| 1 | `feat(learning-content)!: schedule review answers on the server with FSRS` | ADR 0022; `StudyDay`; FSRS port and `contracts/testdata/fsrs-6.json`; changesets 011 and 012; queue, answer, undo and settings endpoints; limits removed; breaking-changes entry; `NOTICE.txt`; dbml; contracts exported and regenerated | The vectors match; a retried answer is stored once (20 sends, one row); two devices answering one card give one 200 and one 409 with one log row; undo works only on the last answer and marks it undone; counts skip undone rows; a sentence setting of 21 is 400 |
| 2 | `feat(learning-content): save words and sentences as review cards` | word and sentence saves and un-saves; saved-by-video; card list, totals, detail, edit, actions, topic; topics, decks, forecast; dev seed 004 | "passions" joins "passion" with two sources; another learner gets 404 on every card path; deleting a card keeps its log and today's count; a learner's topic survives a later save; un-saving an answered card keeps it |
| 3 | `feat(learning-content): make sentence cards from missed practice` | changeset 013 with backfill; outcome, `selfRating`, `context`, `sentenceCard` on practice answers; the sentence card rule; `LISTEN_REPEAT` if accepted | One miss makes one card; shaky, shaky makes one; shaky, fine, shaky makes none; automatic off makes none, a save still does; a repeated miss keeps one card; the backfill gives the right outcome per kind |

Web branch `feat/TL-50-review-web`, after the backend merges, pinned to the merged commit.

| # | Message | Content |
| --- | --- | --- |
| 1 | `feat(review): run review sessions and settings on the backend` | `MOCK_DOMAIN.REVIEW`; api, queries, mappers; session, home (partial), settings; vectors generator and check; mock undo marks rows undone |
| 2 | `feat(review): saved words list, card page and topics on the backend` | words page, card page, bulk actions, topics |
| 3 | `feat(video): save words and sentences to review from own videos` | popover save, practice tab cards, practice answer fields, saved sentences panel, time zone sync without limits |

## 12. Tests and QA

**Tests.** The owner allows the roadmap's tests: shared vectors, authorization, and the "done when"
rows. One test per "done when" row in §11, plus:
- `FsrsVectorsTest`;
- `StudyDayTest`: 03:59 and 04:01 at UTC+7 are two days, and the start of a day;
- a migration test for 012 and 013 (old rows backfilled, check constraints).

Concurrency tests use two threads on one card, as TL-188 does. Gate, run one after another:
`./gradlew spotlessApply`, the targeted tests, `./gradlew build`; on the web, the repo's gate plus
`contracts:check` and the budget check.

**QA cases in scope** (`qa-test-cases/data/07-review-streak.json` unless named):

| Group | Cases |
| --- | --- |
| Saving | REV-002–013, REV-014 (regression: exams make no cards) |
| Scheduling and answers | REV-015–019, REV-028, REV-030–036 |
| Queue | REV-020–027 (tagged TL-184, but the queue is built here), REV-041 |
| Word list and card page | REV-043, 044, 045 without "chuyển bộ", 046–050 |
| Forecast | the forecast half of REV-042 |
| Other files | XCT-025 (cards and log part), XCT-037, VID-048, VID-055 (practice answer regression) |

**Out of scope:**
- REV-001 (TL-197) and REV-029 (TL-215);
- REV-037–040 and the calendar half of REV-042 (homes, TL-184);
- REV-051–059 (TL-184/187);
- REV-060–074 (TL-217).

**Update:** REV-035 expected "bỏ dòng nhật ký" becomes "dòng nhật ký được đánh dấu hoàn tác, số hôm
nay giảm 1".

**New cases:**
1. A card deleted and saved again starts new, without the old history, and today's count is unchanged.
2. Un-saving a sentence that a miss would make again keeps the card.
3. A dictation scored 59 is recorded as missed whatever the client sends.
4. An old client sending `dailyNewLimit` to the settings still succeeds, and the limits stay 10 / 100.
5. The 365-day cap and no fuzz shown on the "Dễ" button of a mature card.
6. If question 1 is accepted, a "hard" listen-and-repeat makes a card.

**Browser QA** (backend `trellis-dev.sh up --profile full` plus `bootRun` with the dev seed; web with
`NEXT_PUBLIC_MOCK_DOMAINS` not listing `auth` or `review`; `member@example.test`):
1. **Own video.** Open one. Save "passions", then "passion" from another sentence. `/learn/review/words`
   shows one card with two sources. Reload, and open it on a second browser profile: it is there.
2. **Missed sentence.** Write a dictation badly: a toast says it was added to review. Do it again: still
   one card. In settings set new sentences to 0: no new sentence card shows in the session.
3. **Session.** Open `/learn/review/session`. The buttons show 1 phút / 10 phút / … for a new card.
   Answer, undo (z), then undo again: the second undo is refused. Answer the same card on both profiles:
   the second gets the conflict message and the card reloads.
4. **Card page.** Edit the meaning. Bury: the card leaves today's queue until 04:00. Suspend, resume,
   reset, then delete three cards with the count in the dialog. Today's count does not change.
5. **Topics.** Put two words in "Đồ ăn", then save one of them again from another video: the topic stays.
6. **Every screen.** Check vi/en/zh, 375 px, the empty, loading, error and offline states, and that no
   ids or technical text show.

## 13. Decided by the owner (2026-12-24)

All five proposals accepted:

1. Add `LISTEN_REPEAT`, self-rated like shadowing, so that a "hard" answer there makes a card on the
   server too.
2. A word saved from the student's own video goes to the student's own deck ("Từ của tôi"). Video
   decks keep sentence cards only.
3. The "saved sentences" panel reads the video's sentence cards from the server. The browser copy is
   dropped without migration.
4. English base forms for Release 1 are plurals only, with a table of irregular plurals. Verb forms
   stay separate cards until TL-219.
5. The review home hides the streak, retention, minutes and calendar when it runs on the real API,
   until TL-184. Counts, decks, forecast and card buckets are real now.
