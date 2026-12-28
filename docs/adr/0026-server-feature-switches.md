# 0026. Server switches for product areas at the web edge

Status: accepted (27 December 2026)

## Context

Classes, exams and My learning could only be hidden in the web build; the server kept answering.
Each needs a switch that closes all of its endpoints. `@RequiresFeature` sits on one application
operation, so covering an area with it means one line on every use case, run only after the request
body is read and the controller's rate limit is spent, with nothing to catch a use case left out.

## Decision

`@FeatureSwitched(flag)` on a controller (or one method) is read by one MVC interceptor, as
`@PublicEndpoint` is read by the security chain. While the flag is off the endpoint answers 404
`FEATURE_DISABLED` to every caller. The flags are `classes`, `exams` and `myLearning`, on by default,
client-visible in `GET /api/app-config`. A test lists every mapped endpoint and fails on a controller
that is neither switched nor listed as having no switch.

`@RequiresFeature` stays for what is not a whole web endpoint: an operation, and one module's part of
a cross-feature read (the exam lines of the to-do list). The video and guest-link flags keep it, so
their behaviour does not change.

| Switch | Endpoints |
| --- | --- |
| `classes` | classes, rosters, invite codes and joining, class posts, a student's classes |
| `exams` | question banks, questions, exams (question sets) and their sharing, rounds, links (guest included), attempts, grading, gradebook, results, exam devices, practice sets, review games, live challenges and their WebSocket, mistake notebook, one exam assignment |
| `myLearning` | review cards, queue, answers, settings, progress and streak, saving words and sentences (from a video lesson too), mistake notebook |

The mistake notebook needs both `exams` and `myLearning`: it is study, made of exam questions.

## Behaviour while a switch is off

- Nothing is changed or deleted. Switching it on again shows everything as it was.
- An exam in progress: saving and handing in are refused; the schedule still hands the paper in at
  its deadline with what was saved, as with `guestExamLinks`. Time does not stop.
- Event consumers, schedulers and the outbox keep running, so rounds still open and close and their
  notices are still sent.
- The to-do list and home pages answer: exam lines are left out, and a switched-off home block is
  `available: false`.
- Switches are independent. Classes off does not take back work already given to class members, and
  a class with an open round still cannot be archived.
- Video, courses, notifications and shared endpoints (pictures under `/api/media`) have no switch
  here. Flashcard review also still needs `videoTranscripts`.
