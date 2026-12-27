# 0024. Bind timed exam attempts to a login session and a browser

- Status: accepted
- Date: 2026-12-27
- Builds on: [0009](0009-single-active-session.md) (login sessions) and [0015](0015-assessment-module.md)

## Context

A timed exam could be opened from any number of devices and logins of one account, and one browser could
run the exams of several people in turn or side by side. This makes it easy to hand a paper to someone else.

## Decision

**What is bound.** An attempt of a round with a duration is bound, when it starts, to the native login
session and to a browser token. An attempt without a duration may run for days and is bound to nothing.
Practice sets, review games and live challenges do not use this path.

**The browser token.** The web server keeps a random value of at least 128 bits (base64url) in an HttpOnly
cookie and forwards it in the `Trellis-Device` header. Only its HMAC-SHA-256 under a server pepper is stored.
A missing or malformed header means an unknown browser. An IP address is never used in its place.

**Rules on a running attempt** (start or resume, read, autosave, leaves, hand-in):

| The request comes from | Result |
| --- | --- |
| the same session and browser | allowed; the deadline does not change |
| the same browser with a new session | allowed, the binding moves to the new session, audited |
| another browser, or none, when one is bound | 409 `EXAM_ATTEMPT_DEVICE_MISMATCH` |
| another session when no browser is bound | 409 `EXAM_ATTEMPT_DEVICE_MISMATCH` |

A refusal changes no answer and the clock keeps running. The clock, a teacher closing the round and the
leave limit hand a paper in as before. No grade or penalty follows from a conflict.

**One person per browser.** `exam_device_lock` has at most one open row per browser, enforced by a partial
unique index, so two people starting at once cannot both get it; the loser gets 409 `EXAM_DEVICE_IN_USE`.
The same person may run several papers on it. The lock is released as soon as they can write none of them
there: handed in, restricted or voided. It counts as expired after its latest deadline and the 30 second
grace. Anything else that takes a paper away, such as removal from the class, frees the browser when the
next person asks for it. A restored paper takes the browser again on its next request, unless someone else
holds it by then.

**Recovery.** The teacher who gave the round, or an administrator holding `exam-attempt:recover`, may let
one attempt move once, with a reason: `POST /api/exam-attempts/{id}/device-recovery`. The next request from
another session or browser takes the paper over; answers and deadline stay.

**Watching.** `GET /api/exam-devices/events` and `/api/exam-devices/locks` list the conflicts and the
running bound papers: a teacher those of their own rounds, an administrator holding `exam-device:read`
every round. They name people and rounds and carry no session, address, device token or hash. Ending a
login session stays with user administration (`user:manage`), which refuses the emergency recovery
accounts.

**Records.** Refusals, moves and recoveries are rows of `exam_device_event`; recoveries and moves are also in
`audit_event`, and refused recovery calls in `security_event`.

The binding lives in its own table, not on `exam_attempt`, so that a paper without one (untimed, or started
before this existed) is plainly unbound and the attempt's version does not change when its binding moves.

## Limitations

This is a deterrent, not proof of identity.

- A private window, another browser or profile, or cleared cookies make a new browser. One person can then
  run two accounts, and a student who loses the cookie needs a recovery.
- A hand-made client can send any token or none. Without a token there is no device lock, only the session
  rule. Two copies of one session and token cannot be told apart.
- Identity-provider logins and guests have no session id, so for them only the browser counts.
- A deactivated account keeps its browser until the deadline of its paper.
- Changing the pepper makes running papers unknown to their browsers until recovered.

Stronger controls are separate decisions: managed or locked-down devices, a secure exam browser, and live or
recorded proctoring.
