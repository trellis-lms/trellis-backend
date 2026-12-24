# TL-197 — [R1] Teacher video lessons: lesson from a link, assignment to classes, student progress, weak sentences and reminders

Jira: [TL-197](https://tama-nguyen.atlassian.net/browse/TL-197). Status: To Do (observed 2026-12-24); plan commits 1 (lessons) and 2 (assigning) written.
Roadmap order 8 (`docs/tasks/TL-207/backend-integration-roadmap.md` §4.7).

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [video-lessons-plan.md](video-lessons-plan.md) | Implementation plan, 2026-12-24, from the roadmap, the web mock, SRS v0.7 and `qa-test-cases/06-video`. Open questions in §11 | `trellis-learning-content`, new feature `videolesson`; changesets `learning-content/018`–`021`; dependency on classroom, notification and (last) assessment `api`; `/api/video-lessons`, `/api/video-assignments`, `/api/me/video-assignments`; review deck of a lesson; web `studio/video-lessons`, `learn/assignments/video`, `MOCK_DOMAIN.VIDEO_LESSONS` | `feat(video-lesson): write and save video lessons`, `feat(video-lesson): give lessons to classes` |

Related: [TL-227](https://tama-nguyen.atlassian.net/browse/TL-227) (change the due date of an assignment, cancel an assignment), TL-188 (`ClassRoster`, `ClassArchiveBlockers`), TL-207 (transcripts), TL-50/TL-51 (review cards), TL-189
(to-do list, exam rounds), TL-30 (scoring; merges before plan commits 5 and 6), TL-205 (uploads, not here).
