# TL-178 — [R1] Item-set access: owner, shared, class and enrollment paths as one read decision

Jira: [TL-178](https://tama-nguyen.atlassian.net/browse/TL-178). Status on 2026-12-26: backend and web on their
branches, not merged. "Item set" means an exam (`question_set`). Reverses the shrink in the TL-207 roadmap §4.5,
where sharing was left out.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| This file | The decisions | `trellis-assessment`, identity `api/UserAccounts`, platform media `api/MediaCopies` (S3 copy); table `question_set_share` (`assessment/019`, `020`); permission `question-set:view`; `/api/question-sets/{id}/shares`, `/api/me/shared-question-sets`, `/api/me/question-sets/{id}`, `question-copies` from a shared source | `feat(assessment): share exams read-only and decide who reads them` |

## Decisions

- One decision, `QuestionSetAccess`: owner, share, enrollment (answers no until courses hold exams). None gives
  404. Writing stays owner-only (`QuestionSetLoader`).
- A class assignment is not a path here: a student sees a paper only inside its round, which decides that itself.
- Sharing is for a colleague who reuses the exam: the recipient must hold the instructor role through a grant.
  `question-set:view` belongs to `instructor` only. A student, an unknown address, an inactive account and the
  owner's own address get the same answer. Success confirms an account, so it is rate limited
  (`assessment.share`).
- No read by a non-owner carries an answer key or an explanation. A colleague may copy questions into their own
  exam: each becomes a new question they own, with its key, explanation and own copies of the pictures. Revoking
  stops further copies and leaves the ones made.
- The share path asks for `question-set:view` at read time too (exam, list, pictures, copying), so a person who
  stops teaching reads nothing through it. A rolled-back copy deletes the objects it stored.
- Share and revoke are audited as `QuestionSetShare` `<exam id>:<recipient id>`.
- Shares are their own rows, not role grants on resource scopes. Practice sets are not shareable.
