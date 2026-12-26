# TL-227 — Change the due date of a video lesson assignment, or cancel it

Jira: [TL-227](https://tama-nguyen.atlassian.net/browse/TL-227). Status: backend and web on branches
`feat/TL-227-assignment-due-cancel`, not merged. Follows [TL-197](../TL-197/README.md).

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| This file | Rules as built | `trellis-learning-content` feature `videolesson`; changeset `learning-content/033`; inbox kinds in `trellis-notification`; `PUT /api/video-assignments/{id}/due-date`, `POST /api/video-assignments/{id}/cancel` | `feat(video-lesson): move the due date of an assignment or cancel it` |

## Rules

- A new due date is after the opening time and ahead; the same date again changes nothing. Late and on
  time are read against the current date for everyone.
- A date that would give a class a second live assignment of the lesson is refused
  (`VIDEO_ASSIGNMENT_ALREADY_GIVEN`).
- A cancelled assignment answers its students 409 `VIDEO_ASSIGNMENT_CANCELLED` (anyone else 404)
  and leaves their to-do list, the finished-lesson
  count, teacher figures, class card figures and archive blockers. The teacher still reads it, with its
  figures as they stood at cancellation. Review cards, streak days and an exam round stay.
- With every class of the assignment archived, both actions and a reminder answer 409
  `VIDEO_ASSIGNMENT_CLASS_ARCHIVED`.
- Students who have the assignment through a class that is not archived get `DUE_DATE_CHANGED` or
  `ASSIGNMENT_CANCELLED` in the inbox.
- `version` guards the two writes (`VIDEO_ASSIGNMENT_CHANGED`); a student's write and a reminder hold
  the row, so each lands before a cancellation or is refused.

## Not here

Changing classes, steps or content of an assignment; deleting one.
