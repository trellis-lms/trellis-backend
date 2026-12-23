# 0018: Answer keys are encrypted by the application

- Status: accepted (owner, 2026-12-23)
- Date: 2026-12-23

## Context

`question_revision.answer_key` held the correct answers as readable JSON, so anyone reading the database, a
backup or a replica had every exam's answers. The key has to be read back: a teacher edits it, and students
see it once results are released. A hash cannot do either.

## Decision

The persistence adapter encrypts the answer key with AES-256-GCM through the `AnswerKeyCipher` port. A row
holds the key id, a random 96-bit nonce and the ciphertext; the question id and revision number are
authenticated with it, so a value copied onto another row does not open. Keys come from
`trellis.assessment.answer-key.keys` with `active-id` naming the one that encrypts.

Creating a question or an exam returns only the new id from the use case, so the record kept for
`Idempotency-Key` replays does not carry answers.

PostgreSQL-side encryption (`pgcrypto`) was not chosen: the key would travel in SQL to the server.

## Consequences

- Rotation: add a key, make it active, keep the old one listed while any row names it. Nothing re-encrypts
  stored rows.
- Losing a key loses the answers sealed with it. Back the keys up apart from the database.
- A deployment without keys does not start.
- SQL can no longer query inside an answer key.
- Question text and options stay readable. So that their order cannot stand in for the key, ordering items and
  the right side of matching are stored sorted by a digest of their text, with renumbered ids; the correct
  order and pairs are in the encrypted key. A reader therefore gets these lists in another order and with
  other ids than were sent.
- Choice options and statements keep the author's order, which is the order learners see; an author who
  always writes the correct choice first is not protected against.
