# TL-228 — [R1] Class posts: a teacher writes announcements for one or more classes and students read them

Jira: [TL-228](https://tama-nguyen.atlassian.net/browse/TL-228). Status: backend finished 2026-12-25 (one commit on `feat/TL-228-class-posts`, stacked on `feat/TL-197-video-lessons`); web on branch `feat/TL-228-class-posts` of `trellis-web`.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [class-posts-plan.md](class-posts-plan.md) | Implementation plan, 2026-12-25 | `trellis-classroom`, new feature `classpost`; changeset `classroom/004`; `CLASS_POST` notice in `trellis-notification`; `/api/class-posts`, `/api/classes/{id}/posts`, `/api/me/class-posts`; web class pages of teacher and student | `feat(classroom): write posts for a class and read them` (drafts, publishing, pinning, student reading, `CLASS_POST` notice) |

Related: TL-188 (classes, rosters, join notices).
