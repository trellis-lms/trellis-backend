# 0027. The backend owns answer grading

- Status: accepted
- Date: 2027-01-02

## Context

The browser graded dictation, fill in the blank, typed flashcards and practice of own question sets,
and the backend stored whatever score it sent. Streaks, mistakes, review cards and ratings all follow
those scores. The SRS now requires the server to grade every answer.

## Decision

The backend grades every answer; the browser only shows the result. Requests say where a sentence
or question lives and what the learner gave, never the score.

Language answers use a comparer in `trellis-learning-content` (`domain/answer`), a port of the web
grader without regular expressions, on ICU4J 78.3, which matches the ICU of Node 24 behind the
browser's segmenter. `contracts/testdata/answer-text.json` pins it; it was recorded once from web
`fe18074e` and is owned by the backend from now on. Question answers use the exam's marking rules in
`trellis-assessment`. Where recall is the exercise (self-rated video kinds, flashcard runs, review
ratings) the learner's own verdict is the answer.

No game judges in the browser: practice sets and released-paper review games ask the server about
each answer, and a timed score is computed from the server's marks. A released paper's game is sent no keys.

## Consequences

- A change of a comparison rule edits the vectors and the code together and gives a new
  `grader_version`.
- Checking an answer is a request, so the page waits for it.
- An ICU4J upgrade must pass the vectors.
