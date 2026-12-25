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
