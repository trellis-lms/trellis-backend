# TL-268 — [BE/FE] Grade practice answers on the server

Jira: [TL-268](https://tama-nguyen.atlassian.net/browse/TL-268). Status on 2027-01-02:
backend built, not committed; web not started.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [server-grading-plan.md](server-grading-plan.md) | Implementation plan, 2027-01-02 | `trellis-learning-content` new `domain/answer`; `POST /api/video-practice/answers`, lesson sentence answers, `POST /api/review/cards/{id}/check`; `trellis-assessment` practice runs, `MockExamMarking`; `contracts/testdata/answer-text.json`; web `answerText`, `exerciseRegistry`, `review.answers` | — |

Related: TL-269 (the other SRS 0.8 go-live fixes), TL-30 (exam grading, `short-answer.json`),
ADR 0022 (FSRS port and vectors).
