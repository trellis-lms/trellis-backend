# TL-217 — [BE] "Ôn bài": students' own practice sets and runs

Jira: https://tama-nguyen.atlassian.net/browse/TL-217. Roadmap §4.11 in [the integration roadmap](../TL-207/backend-integration-roadmap.md).
Status: backend implemented on `feat/TL-217-practice-sets`, in review.

| Document | Purpose / status | Affects | Commits |
| --- | --- | --- | --- |
| This file | Decisions of the backend, current | `trellis-assessment`, `trellis-learning-content`, changesets `assessment-017`, `assessment-018`, `learning-content-026`, `/api/me/practice-sets`, event `assessment.practice-run.recorded` v1 | the branch head |

## Decisions

- **Module: assessment.** The text of a set is the exam format, and assessment owns it. It is its own
  feature (`selfstudy`) with its own tables and the permission `practice-set:use` (role `learner`);
  it shares no table or permission with question sets. learning-content already depends on
  assessment's `api/`, so it consumes the event without a new module edge.
- **Question ids are the server's.** The browser parses the text and sends each question's canonical
  content; the server only compares them: same content keeps its id, new or edited content takes a
  number never used in the set.
- **Progress is computed from the runs** on each read; the set keeps only the last practice and the
  best score, for the list.
- **Run time** is the client's `practisedAt` (absent: now). A time ahead of the server counts as now;
  more than 7 days back is refused.
- **Study day** follows the platform rule (04:00 in the learner's zone). The day stays when the set is
  deleted; the mock, which reads the streak from the runs, would take it back.
- **Streak event:** the Jira description (2026-12-22) lists "an event" under Never; the later roadmap
  §4.11 asks for `assessment.practice-run.recorded`, which is what is built.
- **404 vs 403:** another person's set is 404. An account without the `learner` role gets 403 on every
  set, existing or not.

## Mock exams

`/api/me/practice-sets/{id}/mock-exams` (changesets `assessment-032`, `assessment-033`, table `self_study_mock`).

- **The exam keeps its own questions and keys**, copied from the set at the start, so a later edit
  changes neither the marking nor the history. The server reads the browser's canonical question
  string for this; a string it cannot read is shown as written and left to the learner.
- **The server marks**, by the rules of a class exam with partial scale for statement groups; every
  question weighs the same and the score is out of ten. Essays are self-checked and not counted.
- **Time is the server's.** Saves and hand-ins later than the deadline (plus 5 s) are dropped; an
  exam nobody handed in is closed, dated at its deadline, by the round schedule job (or by a read of
  the set's exams that comes first). Both take the set's lock, so it is handed in once.
- **A handed-in exam counts as a practice run** (progress, mistakes, streak), without a race score.
  Essays count for the streak, never for the mistakes notebook, also when the exam has nothing else.
