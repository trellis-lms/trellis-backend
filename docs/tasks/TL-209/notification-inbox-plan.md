# Notification inbox: plan

Jira: [TL-209](https://tama-nguyen.atlassian.net/browse/TL-209)

Status: approved 2026-12-22 (owner: build it, with live updates over SSE, §6.1); revised the same day against the web mock (§9). Step 1 of
the [integration roadmap](../TL-207/backend-integration-roadmap.md).

Base: `origin/main` at `46654b7` (includes TL-202, so permissions are rows of the `permission` table).

## 1. Result

Every signed-in teacher and student has one inbox: the things that happened to them (a student
joined, work was given, a reminder, a result was released, a paper waits for grading). The bell shows
the unread count and the 8 latest; the page lists, filters by read state and kind, and marks as read.

Out of scope here:

- email and phone push (the bell updates live over SSE, §6.1);
- the modules that send the events (each producer is its own ticket, see the roadmap);
- **admin notices in the bell** (owner, 2026-12-22: queued as later work). Phase 2 of this plan
  describes it so the tables do not need to change later, but it is not built in phase 1;
- messages (`NEW_MESSAGE`): messaging is hidden until after go-live (owner), so TL-211 adds the kind
  when it ships.

Until classes and assignments exist on the backend, real inboxes stay empty. The web keeps its mock
inbox until the first producer (TL-188 classes) is live.

## 2. What exists on `main`

- `notification` holds notices for an audience, `ALL` or `STAFF`. There is no recipient and no read
  mark.
- A learner cannot read notices today: `notification:read` belongs to `notification-reader`, `staff`
  and `notification-admin` (`notification/003`), while a new account gets `learner` and `instructor`.
- `NotificationStatsProjection` already consumes an event with the inbox guard: the pattern to copy.

## 3. What the mock defines (source of truth)

From `trellis-web` `src/entities/instructor/inbox/` and the chain C8 of TL-203:

| Kind (mock value) | Who gets it | When | Points to |
| --- | --- | --- | --- |
| `studentJoined` | the class's teacher | a student accepts an invite code | the class |
| `roundOpened` | each student the work is for | when an exam round **or** a video lesson assignment opens: at its opening time for a scheduled one, not when the teacher presses "Giao" | the round, or the video assignment |
| `reminder` | the students the teacher picked | the teacher sends a reminder from a round or a video assignment (R14) | the round or the video assignment; carries the teacher's text (`note`, at most 500 characters) |
| `resultReleased` | the student | the teacher releases that student's result | the result (attempt) |
| `handIn` | the teacher | a hand-in that has something the teacher must grade by hand | the hand-in to grade |
| `newMessage` | — | after go-live (TL-211) | — |

Rules the mock also fixes:

- A student finishing a video lesson does **not** notify the teacher (owner).
- A guest who took an exam from a public link has no account and no bell (R14).
- A reminder is only possible while the round is open (R14); that check belongs to the producer.
- Item fields: `kind`, `at`, `subject` (who or what: a student, a round), `context` (the class or
  the exam), `note` (reminder text), and a link the web builds from the target. Grouping by day,
  8 in the bell, 10 per page are web concerns.

## 4. Tables

Changeset `notification/004-inbox-item.sql`.

| Table | Main columns | Notes |
| --- | --- | --- |
| `inbox_item` | `id` (sequence), `recipient_id`, `kind`, `subject`, `context`, `note`, `target_type`, `target_id`, `dedupe_key`, `occurred_at`, `read_at`, `created_at` | unique (`recipient_id`, `kind`, `dedupe_key`) |

Indexes: `inbox_item (recipient_id, occurred_at DESC, id DESC)` and a partial one on
`(recipient_id)` where `read_at IS NULL`.

- `recipient_id` is the `users.id`, without a foreign key (ADR 0004).
- `subject` and `context` are a snapshot of the names at that moment; a later rename does not rewrite them.
- The API returns `targetType` and `targetId`, not a URL: the web owns its routes.
- Target types: `CLASS`, `EXAM_ROUND`, `VIDEO_ASSIGNMENT`, `EXAM_ATTEMPT`. `CONVERSATION` and `NOTICE`
  come with TL-211 and phase 2.

## 5. How other modules deliver

They append one event to the outbox inside their own transaction:
`notification.inbox-delivery.requested` v1 with `kind`, `recipientIds` (1 to 500; a larger group is
split), `subject`, `context`, `note`, `targetType`, `targetId`, `dedupeKey`, `occurredAt`. The payload
record lives in `trellis-notification`'s `api` package, so no module touches the inbox tables.

- The consumer inserts all recipients in one statement (`INSERT ... SELECT unnest(...) ON CONFLICT DO
  NOTHING`). The inbox guard stops a redelivered event; the unique constraint also stops the same fact
  sent twice.
- `dedupeKey` per kind: `studentJoined` the invite id; `roundOpened` the round or assignment id;
  `reminder` the reminder id; `resultReleased` the attempt id; `handIn` the attempt id.
- A slow or failed delivery never blocks the teacher's or the student's action.
- The **event schema and its Java payload record ship in the first commit** and are merged early, so
  producers (TL-188 first) can append the event even before the consumer is merged; the outbox keeps
  it until a consumer exists.

## 6. API

Base path `/api/notification-inbox`; permission `notification-inbox:use` (new).

| Method and path | What |
| --- | --- |
| `GET /items?first&after&unread&kind` | Keyset page, newest first. The bell uses `first=8` |
| `GET /unread-count` | `{count, hasMore}`; counting stops at 100, the bell shows "99+" |
| `PUT /items/{itemId}/read` | Marks one; repeating it changes nothing. Someone else's item is 404 |
| `PUT /read-until` with `{at}` | "Mark all read": everything up to that time (the `loadedAt` of the list page), so an item that arrives while the page is open stays unread |

`itemId` is the decimal Long id. Everything is for the caller only; no request names a user. The
list and the count are rate limited per actor. REST only: the items are plain per-user rows, not a
composed read model.

Permissions, changeset `notification/005-inbox-permission.sql`: a row in `permission` and
`notification-inbox:use` for `learner`, `instructor`, `staff`, `notification-reader`,
`notification-admin` and `platform-admin`.

Preview as student (TL-169): the existing read-only rule refuses the two writes, so a preview never
marks anything as read.

### 6.1 Live updates over SSE (owner, 2026-12-22)

The bell must change as soon as an item arrives. The owner chose SSE over WebSocket: the flow is one way
(server to browser), SSE is plain HTTP so it passes the web BFF proxy and its cookie-to-bearer exchange
unchanged, `EventSource` reconnects by itself, and Spring MVC has `SseEmitter`. WebSocket waits for
two-way messaging (TL-211).

- `GET /api/notification-inbox/stream`, `text/event-stream`, same permission. One stream per signed-in
  tab; the caller's own events only.
- An event carries a **signal, not content**: `event: inbox-changed`, `data: {"unreadCount": n,
  "hasMore": b}`. The browser then reads `/items` as usual, so authorization stays in one place and a
  stream never leaks an item. A comment heartbeat every 25 s keeps proxies from closing it.
- **Across instances:** the transaction that writes `inbox_item` (consumer) or a read mark runs
  `SELECT pg_notify(:channel, :userId)` through the owning entity's repository. PostgreSQL delivers a
  `NOTIFY` only at commit, so a signal never announces a row that was rolled back. One listener per
  instance holds a dedicated connection with `LISTEN` and wakes that instance's emitters for the user.
  No Redis. The listener is platform infrastructure; if it needs a JDBC connection that the
  persistence guardrail forbids, it gets a named, tested exception and a short ADR.
- **Expiry:** the stream closes when the caller's access token expires (15 min). The web refreshes the
  session as it does today and reopens it. The server also caps streams per user (5) and closes
  emitters on timeout, error and shutdown.
- **Safety net:** the web still reads the unread count when the tab regains focus and every 60 s, so
  a dropped stream heals within a minute.

## 7. Phase 2 (later, owner-queued): admin notices in the bell

Notices are joined on read, not copied (a copy per user would write one row for every account at
each publish). The list then reads two indexed branches, the person's items and the notices they may
see, each limited to one page, and merges them by time. Visibility is the existing
`NotificationVisibility` rule; a notice is unread when it was published within 30 days, after the
person's "read until" mark and after their own mark. Tables added then: `inbox_notice_read`
(`user_id`, `notification_id`, `read_at`) and `inbox_reader` (`user_id` unique,
`notices_read_until`), plus an index `notification (published_at DESC, id DESC)`. `itemId` then
needs a prefix that tells an item from a notice. Not built until the owner schedules it; TL-210
(admin list filters) is the natural neighbour.

## 8. Order of work

One branch, `feat/TL-209-notification-inbox`; each commit builds alone.

| Commit | Content | Done when |
| --- | --- | --- |
| 1 | Event schema, example, payload record in `api` | Contract check passes; a producer can compile against the record |
| 2 | `inbox_item`, consumer | The same event delivered twice gives one item per recipient |
| 3 | List, unread count, permission | A learner and a teacher get 200 and only their own items |
| 4 | Read marks | One person's mark never changes another's; an item that arrives after `at` stays unread |
| 5 | SSE stream and the `pg_notify` listener (§6.1) | A delivery to user A signals A's open stream and not B's |

Each commit updates `database.dbml` and the contracts, and regenerates the packages. Gate:
`./gradlew spotlessApply`, the targeted tests, then `./gradlew build`.

Tests: `NotificationFlowTest` and the guardrails always run. New behaviour tests need the owner's yes
(T5); this plan asks for four, one per "Done when" of commits 2 to 5 (owner yes, 2026-12-22).

One pull request: no producer is in flight, so commit 1 need not merge alone.

**Can start now.** It shares no table or Java package with TL-207. Both touch the changelog master, the
DBML and the generated contracts, so the branch that merges second regenerates those.

After this, in trellis-web: the bell and the page read this API once a producer is live; the mock's
derived inbox goes.

## 9. Changes after the mock review (2026-12-22)

| Mock rule | Plan of 2026-12-21 | Now |
| --- | --- | --- |
| `reminder` kind with the teacher's text (R14) | Missing | Added, with `note` |
| `roundOpened` covers video lessons too, and fires at the opening time | `ROUND` target only, no timing rule | `VIDEO_ASSIGNMENT` target added; the producer sends it when the work opens (roadmap: a scheduled job in each producer) |
| `handIn` only for papers the teacher must grade | "Hand-in" for any hand-in | Narrowed |
| Finishing a video does not notify the teacher; guests have no bell | Not stated | Stated in §3 |
| Messaging hidden until after go-live | `NEW_MESSAGE` in phase 1 | Moved to TL-211 |
| Admin notices in the bell queued as later work (owner) | Notices joined into the inbox in phase 1 | Moved to phase 2 (§7); phase 1 has one table |
| Event needed by producers early | Event and consumer in one commit | Event alone in commit 1 |

## 10. Questions for the owner

Settled 2026-12-22: the proposals below are taken as written, and question 4 is yes.

1. Old items: **proposed** no deletion now, revisited when a year of data exists.
2. A `handIn` item stays in the inbox after the paper is graded (the mock hides it once graded).
   **Proposed:** keep it as history and mark it read when the teacher grades that paper, so the
   unread count still means "papers waiting".
3. A student who joins a class late (R10) gets the work that is still open, but no `roundOpened`
   items for it: **proposed** no backfill; the to-do list already shows the work.
4. May the four tests in §8 be written? **Proposed: yes.**
