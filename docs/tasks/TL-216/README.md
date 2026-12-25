# TL-216 — [BE] Teacher home read model: papers to grade, live rounds, running video lessons, overdue students

Jira: [TL-216](https://tama-nguyen.atlassian.net/browse/TL-216), shared with
[TL-182](https://tama-nguyen.atlassian.net/browse/TL-182) "[R1] My learning page shell and read model: due
count, continue watching, streak and goal". Status: In Progress since 2026-12-25.
Repository: trellis-backend, branch `feat/TL-216-homes`. The web screens are separate work.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| this README | composition design and block list; implemented 2026-12-25 | `trellis-app` (`platform`, `/api/home/*`); `api` of `trellis-assessment`, `trellis-learning-content`, `trellis-classroom`; changeset `learning-content/027`; OpenAPI and client packages | branch `feat/TL-216-homes` |

## Composition

- `GET /api/home/teacher` (`exam-round:read`) and `GET /api/home/learner` (`assignment:read`), both about the
  signed-in user only. They replace the GraphQL read the tickets mention (ADR 0017).
- Every block is `{"available": true, "data": {...}}`, or `{"available": false}` when it failed. Each is read
  in its own transaction, so one broken read cannot take the others with it.
- Every block takes a fixed number of statements, whatever the number of classes, rounds or lessons.
- Lists are short previews with a total; the whole lists stay on their paged screens.
- Modules are reached through their `api` interfaces. The exam figures of the teacher are the gradebook's
  own rows added up, and the student's results are the results page's lines, so they cannot disagree.

## Blocks

Teacher:

| Block | Holds |
| --- | --- |
| `rounds` | papers to grade, rounds scheduled or open, total needing attention, first 5 (to grade, then running, then ready to release) |
| `lessons` | running lessons, students overdue in them, first 4 (most overdue, then due first) |
| `classes` | classes not archived (newest 20), members, papers to grade per class (null while `rounds` failed) |

Student:

| Block | Holds |
| --- | --- |
| `assignments` | to do (first 5), upcoming (first 3), video lessons finished |
| `results` | exams handed in, waiting, average share, latest 4 |
| `classes` | name, teacher, work to do per class, archived last (20) |
| `review` | cards due today (the review queue's own count), cards learned (past their learning steps), next 5 |
| `streak` | days in a row and whether today counts |
| `videos` | the video opened last with its saved position, 4 before it |
| `studyTime` | minutes today against the daily goal |

## Study time and goal

- The goal is `video_learner.daily_goal_minutes` (default 15, 5 to 240), saved with
  `PUT /api/review/settings` (`dailyGoalMinutes`, optional).
- Watched time is added by the player's existing position save: the time since the previous save counts when
  the position moved and no more than 60 seconds passed. Today's minutes are that plus the durations of the
  day's review answers. Practice answers carry no duration and are not counted.
- "Today" is the study day, which starts at 04:00 in the learner's time zone.
