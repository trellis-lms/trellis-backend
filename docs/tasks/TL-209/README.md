# TL-209 — [BE] Notification inbox: per-user recipients, chain event kinds, unread count and mark read

Jira: [TL-209](https://tama-nguyen.atlassian.net/browse/TL-209). Status: To Do, observed 2026-12-22.
Repository: trellis-backend, branch `feat/TL-209-notification-inbox`, cut from `main` at `59a499a`; phase 1 of the
plan (§8, commits 1 to 5) is implemented there, pull request against `main` pending review. Phase 2 is not.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [notification-inbox-plan.md](notification-inbox-plan.md) | Approved 2026-12-22 with live updates over SSE (§6.1, commit 5); revised against the web mock (§9): `reminder` kind with the teacher's note, video assignment target, `handIn` only for papers to grade, messages moved to TL-211, admin notices moved to phase 2, event shipped alone first. Phase 1 implemented on the branch; phase 2 (§7) is not scheduled | `trellis-notification`; table `inbox_item`; changesets `notification/004` and `005` (`permission` row `notification-inbox:use`), `database.dbml`; event `notification.inbox-delivery.requested` v1; `/api/notification-inbox` (incl. SSE `/stream`, ADR 0016, `pg_notify`/`LISTEN`, `trellis.notification-inbox.*`); access-token expiry on the authentication; OpenAPI and client packages | `5cb2dc9` event, `11adb68` table and consumer, `7e144bf` list and count, `87320a3` read marks, then the SSE commit |

Order: step 1 of the [integration roadmap](../TL-207/backend-integration-roadmap.md).
Related: TL-203 (web mock, flow C8 in trellis-web), TL-206 (R14 reminders); producers TL-188, TL-189,
TL-30, TL-190, TL-197; TL-211 (messages, after go-live); TL-210 (admin list filters, next to phase 2).

Rules recorded for later producers: a `handIn` item is marked read when that paper is graded (the grading
producer applies it); no backfill for late joiners; old items are not deleted.
