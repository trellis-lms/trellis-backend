# Grade practice answers on the server

Jira: [TL-268](https://tama-nguyen.atlassian.net/browse/TL-268). Owner decision 2027-01-02 (SRS 0.8
Q-28): the server grades every answer; the browser only shows the result. Reviewed 2027-01-02
(second Opus pass); its findings are folded in below.

## 1. Today

| Flow | Who grades | What the backend trusts |
| --- | --- | --- |
| Video dictation, fill in the blank (`POST /api/video-practice/answers`) | browser (`answerText`, `exerciseRegistry`) | `sentence`, `correctCount`, `totalCount`, `score` |
| Lesson dictation (`POST /api/video-assignments/{id}/sentences/{cue}/answers`) | browser | `correctCount`, `totalCount`, `score` (sentence from the lesson) |
| Notebook retry of a video sentence (`useMistakePractice.answerSentence`) | browser | as video practice; the notebook's sentence was itself copied from a browser request |
| Live review: typed flashcard (`typedAnswerResult`) and its sentence exercise (`sentence: wire.surface`) | browser | the sentence text; the browser's outcome also caps the ratings offered |
| Notebook retry and TimeAttack game over the learner's own question sets (`isMistakeAnswerRight`, `isTextCorrect`, `option.isCorrect`) → `POST /api/practice-sets/{id}/runs` | browser | `score`, `outcomes[].isKnown` |
| Exam mistakes retry, mock exams, live challenges | server | — |

Self-rated kinds (shadowing, listen and repeat) stay self-rated: the rating is the answer.

## 2. Decisions

### Two graders, one per kind of answer

- **Language answers** (a sentence or word of a video or card): one comparer in
  `trellis-learning-content`, new feature level `domain/answer/policy` (it serves video practice,
  lessons and review cards alike, so it is not `domain/video`). It ports the web's `answerText`
  (traced normalisation, rules for de, en, es, fr, it, ja, ko, pt, ru, vi, zh, number words,
  percent, Han simplified folding, the LCS alignment with SAME/SPOKEN/READING/REPLACED/MISSING/EXTRA
  and kana readings), `matchingPieces`, `compareDictation`, `isClozeAnswerCorrect`,
  `typedAnswerResult` with its `normalizeAnswer` and `isReading` helpers. Graphemes and words use
  **ICU4J**, the engine behind the browser's `Intl.Segmenter` (Node 24 ships ICU 78): the JDK has no
  dictionary word breaks for ja/zh, and dictation shows words as the segmenter groups them.
- **Question answers** (the learner's own question sets) are graded in `trellis-assessment` with the
  exam's rules: choices by key, typed answers by `ShortAnswerText` (TL-30). This replaces the web's
  `isTextCorrect`, so a typed answer now counts exactly as it would in an exam. Assessment does not
  call the language comparer; the two grade different things.

### No regular expressions in the comparer

The browser's rules are about 40 JavaScript regular expressions, several of which Java cannot copy
as written (its `\s` is narrower, look-behinds need a bound, script classes lag the Unicode version).
The port is not a regex transcription but a small pipeline of typed steps, each tested by the
vectors:

1. **Fold** grapheme by grapheme (ICU `BreakIterator`): NFKC, lower case, NFC; each output unit
   keeps its source range (`TracedText`).
2. **Clean** in one scan by character category (ICU `UCharacter`): punctuation dropped except
   `% # & @`, an apostrophe inside a word and a mark between digits; white space collapsed; spaces
   next to kanji or kana dropped in ja/zh.
3. **Cut into words** with their ranges.
4. **Language rules** on the word list: whole-word tables (`Map<String, String>`: mister → mr,
   sólo → solo), letter tables (ß → ss, katakana → hiragana, traditional → simplified Han),
   Vietnamese tone placement by syllable, and number readers that take a run of words (en, vi, ko
   native and Sino, es/it/pt/ru tables) or a run of Han numerals and give digits; percent words
   after a number become `%`.
5. **Units** for the alignment: words, or characters in ja/ko/zh.

Each step is a class with plain loops and lookups, so a rule reads as what it does and a new
language is a table plus, at most, a number reader.

### Vectors

`contracts/testdata/answer-text.json` was recorded once from the web grader at trellis-web
`fe18074e` (every pair of the web's answer tests, sentences per language, readings) and is replayed
by `AnswerTextVectorsTest`. The recorder was not committed: the code it ran is deleted by this
task. From now on the backend owns the file, like `short-answer.json`; a rule change edits the
cases and the port together (ADR 0027).

### The server resolves the original

A request names where the sentence lives, never its text:

The grading language comes from that server sentence, never from the request. The request's
`sentence` is used only for a line the server does not hold, and only by a self-rated kind.

- `transcriptId` + `segmentStartMs/EndMs` → the cue with exactly those times, and the line's reading
  pieces when they spell the cue exactly (`matchingPieces`);
- a lesson answer → the lesson cue (already so);
- live review → the review card (`reviewCardId`): its sentence and pieces;
- a notebook retry → the entry's `transcriptId` and times, resolved as above.

From now on the notebook stores only server-resolved sentences. Entries without a transcript (older
rows, listening mode) offer only self-rated kinds; a typed kind without a source is refused with 422
`PRACTICE_SENTENCE_UNKNOWN`. Listening mode without a transcript keeps shadowing and listen-repeat.

### Fill in the blank

The browser still picks the blanks (presentation) and sends `blanks: [{start, end, typed}]`, UTF-16
offsets into the cue as the server resolved it and returned it to the page. The server checks the
ranges lie on grapheme boundaries, do not overlap, carry no outer white space and number at most
`MAX_BLANKS`; it reads each expected word from its own sentence and grades it. No word-boundary
check (the browser splits elided articles and CJK words by its own rules) and no port of
`buildCloze`.

### Requests and responses

- `score`, `correctCount` and `totalCount` leave the request records and the OpenAPI contract;
  `sentence` stays, optional, for browser-only self-rated lines. A self-rating scores 30, 70 or 100
  in self-study and lessons alike. Jackson ignores unknown properties, so the previous web keeps working for one deploy;
  its scores are recomputed.
- Responses gain an optional `grading`: `score`, `correctCount`, `totalCount`, `outcome`; for
  dictation the tokens (text as written, state CORRECT/WRONG/MISSING/EXTRA/UNCHECKED/ACCENT) and
  accuracy; for fill in the blank each blank's `correct` and `accentSlip`
  (derived, not stored).
- Typed flashcard: `POST /api/review/cards/{id}/check` `{typed}` → `{result: RIGHT|NEAR|WRONG}`;
  nothing stored. The rating cap that follows a sentence exercise's outcome moves into the review
  answer use case.
- Own question sets: `POST /api/me/practice-sets/{id}/questions/{questionId}/check` `{choiceIds |
  typed}` → `{mark, correctChoiceIds, answer}` for the per-question feedback (notebook, TimeAttack),
  nothing stored. A choice id is the 1-based position of the choice in the saved content, as in a
  mock exam. A run sends `answers[]` the same way and the server marks each. A question counts as
  known only when marked CORRECT; PARTIAL counts as missed. A question without a key keeps the
  learner's own `isKnown` (self-check). In a quiz or a race, a keyed question given neither
  `choiceIds` nor `typed` is a miss (WRONG), so a bare `isKnown` on it is ignored.
- A true/false group of an own set may also be answered one statement at a time, on the check and in
  a run: `statementId` (the choice's position) with `choiceIds` `["true"|"false"]`, marked by the
  same code as a released paper's. A race scores each statement turn; the run's `outcomes`, progress
  and the notebook count the statements of a question as one turn, known only when every
  statement of the question was answered right in the run; in a quiz or a race the ones never
  answered are stored as misses.
- Runs: `score` and `outcomes` leave the request. `mode` is `QUIZ` (the default), `RACE` or
  `FLASHCARD`. Quiz and race mark keyed questions as above. A flashcard run is recall rated by the
  learner, like a review card: every reply needs `isKnown` and is stored as SELF_CHECK. Only a race
  is scored, from the marked answers with the game's combo rule (10 points, times 1 to 3, one step
  per three in a row). A run from the previous web records only the practice itself.
- Released-paper review games: no game judges in the browser.
  `POST /api/me/review-games/{roundId}/questions/{questionId}/check` `{statementId?, choiceIds?,
  typed?}` answers in the same shape as the practice-set check, by the exam's marking on the round's
  stored question revisions, only for a question the deck shows. Choice ids are the deck's option
  ids (`true`/`false` for true/false); `statementId` judges one statement of a group with `true` or
  `false`, as the race asks them; without it a group's choices are the statements held true.
  `POST .../{roundId}/runs` `{clientRunId, answers[{questionId, statementId?, choiceIds?, typed?}]}`
  → `{score, bestScore}` replaces `PUT .../best`: the server marks in order (nothing given = WRONG;
  MULTIPLE and questions no longer shown count for nothing), scores by the race rule and keeps the
  best. A question may be answered again, as the race loops its deck; at most 100 answers, so a
  score stays under 3000. A `clientRunId` sent again keeps its first score. Only the run's score is
  stored (`review_game_run`), not its answers.
- The deck (`GET /api/me/review-games/{roundId}`) sends no answer key: options and statements are
  `{id, text}` only and there is no `accepted`. The page learns the key from the check response; an
  empty reply reveals it for a card. The explanation still follows its own release rule, and
  `correct` on a question still says whether the student got it right on the paper.
- The teacher's exam writer plays its games only on a draft held in the browser (sample mode; the
  server-backed builder has none), so there is no endpoint for it. The web must save before playing
  if it ever offers games there.
- Breaking change: `feat!` commit type and an entry in `docs/how/breaking-changes.md`.

### Data model

What the server grades is stored as rows with their own entities, not as JSON; `database.dbml`
follows in the same commit. The two JSON columns the rows replace are dropped here (owner, 2027-01-02: production holds next to
no such data).

| Change | Entity | Why |
| --- | --- | --- |
| `video_practice_answer` + `typed_text VARCHAR(1000)`, `grader_version VARCHAR(32)`, `review_card_id BIGINT` | `PracticeAnswer` | the dictation answer as typed; which rules graded it (like `review_log.algorithm_version`); the card a review exercise was done for, so the review answer can cap the rating from the server's outcome |
| new `video_practice_blank` (own id sequence, `answer_id`, `position`, `start_offset`, `end_offset`, `expected`, `typed`, `is_correct`; unique `(answer_id, position)`) | `PracticeBlank`, child of `PracticeAnswer` | each blank of a fill-in-the-blank answer and its mark |
| new `self_study_run_answer` (own id sequence, `run_id`, `position`, `question_id`, `typed`, `mark`, `is_known`; unique `(run_id, position)`) | `PracticeRunAnswer`, child of `PracticeRun` | what the learner answered per question and how the server marked it |
| new `self_study_run_choice` (own id sequence, `run_id`, `position`, `choice_id`; unique all three) | part of `PracticeRunAnswer` | the chosen options |
| new `review_game_run` (own id sequence, `learner_id`, `round_id`, `client_run_id`, `score`, `played_at`; unique `(learner_id, round_id, client_run_id)`) | `ReviewGameRunEntity` | a run sent again counts once |

No foreign keys (ADR 0004): the application deletes child rows with their parent.

Checks: `mark IN ('CORRECT','PARTIAL','WRONG','SELF_CHECK')`, offsets `0 <= start < end`, one
`typed_text` only for typed kinds. Indexes: `video_practice_answer (learner_id, review_card_id,
answered_at DESC, id DESC) WHERE review_card_id IS NOT NULL`.

`video_practice_answer.answers` and `self_study_run.outcomes` are dropped (044, 036). The history
still answers `answers`, read from `typed_text`, the blank rows or `self_rating`. Stored outcomes
move into `self_study_run_answer` as SELF_CHECK rows, stored dictations keep their text; older
fill-in answers have no blank rows. A mock exam's practice writes the same rows.

## 3. Web

- Checking an answer is a request: the button waits (shared loading component, 10 s timeout),
  keeps the idempotency key across retries, shows the server's grading, and on failure the error
  toast with retry. No local fallback. Self-rated answers keep the background send.
- TimeAttack awaits each check; its timer pauses while a check is in flight.
- Delete `answerText` grading, `compareDictation`, `isClozeAnswerCorrect`, the grading half of
  `exerciseRegistry`, `review.answers.ts`, `isMistakeAnswerRight` and `isTextCorrect`. The language
  constants the UI still uses (`baseLanguageOf`, `ANSWER_LANGUAGES`) move to a non-grading module;
  `normalizeAnswer` stays for search. The preview store (`videoLessons.preview.ts`,
  `videoPractice.fixtures.ts`) and MSW mocks return fixed gradings.
- Regenerate the client; `scripts/contracts.json` pins the backend squash SHA.

## 4. Commits

1. Backend `feat!`: `domain/answer` port + vectors; sentence resolution; practice, lesson, review
   card check, review sentence source and rating cap; question check and server-marked runs;
   contract export; ADR 0027; breaking-change entry.
2. Web: render server grading everywhere above, delete browser grading.

Backend merges and deploys first; the old web keeps working (ignored fields, optional `grading`).

## 5. Checks

- `AnswerTextVectorsTest` replays every vector, plus grapheme cases (emoji ZWJ, Vietnamese
  combining marks).
- Use case tests: a forged `score` is ignored; an unknown cue, a foreign transcript or a typed kind
  without source is refused; an overlapping or mid-grapheme blank is refused; a question run is
  marked by the server, PARTIAL counts as missed.
- Browser on the production build against the real backend: dictation, fill in the blank, lesson
  dictation, notebook retries (video and question), live review typed card and sentence,
  TimeAttack, a self-study run.
