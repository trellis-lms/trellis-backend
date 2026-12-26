# Live class challenge: system design

A teacher opens a room for a class; every student answers the same question at the same time and sees where
they stand. Order of this document: requirements, entities, API, high-level design, deep dives, plan. Numbers
marked *estimate* are calculated, not measured.

## 1. Requirements

**Functional (teacher-led mode, this ticket)**

1. A teacher opens a room for one of their classes from an exam they own, and sees who has joined.
2. The teacher starts, moves to the next question, closes a question early, removes a player, ends the room.
3. Students answer on their own device; the question closes at its time or when everyone still expected answered
   (5.6). A student of the class may join in the middle; questions already closed count 0.
   A room holds 50 players at most (owner's decision). The next one is told that the room is full; a player who dropped
   keeps the seat, a removed one frees it, and the teacher's connections do not count.
4. After each question: right answer, how many chose each option, own points and rank, leaderboard.
5. Someone who drops out comes back to the current question with their points.
6. The result stays readable afterwards. It never enters the gradebook.

Later, not here: students challenging each other, self-paced play, guests and room codes (with the public
link phase), teams, music.

**Non-functional, at 50 players a room and 5 rooms at once (250 connections)**

| Goal | Target |
| --- | --- |
| A question opens on players' screens | p95 within 300 ms of the server opening it |
| An answer is confirmed | p95 within 200 ms |
| Answers | none confirmed is lost, none counted twice |
| Fairness | the server's clock decides; 100 ms of network delay is worth 2.5 of 1,000 points at 20 s, 10 at the shortest limit of 5 s |
| Return after a drop | right screen within 3 s of the network coming back |
| Return after a backend restart | 95% of players within 10 s of the backend answering again |
| Backend restart in the middle | the room continues; at most the open question is voided |

Consistency over availability: if an answer cannot be stored it is refused visibly, never confirmed.

**What the load looks like.** Quiet for 20 s, then everything in a second or two. Per question and room:
50 opens out, 50 answers in, 50 confirmations out, 50 reveals out. Averages mislead; the design is for
the burst. 250 answers in 2 s over 5 rooms is 125 writes/s.

## 2. Entities

- **Challenge** (room): class, owner, exam and its pinned revision, settings, phase, current question.
- **Challenge question**: position, question revision, when it opened and closed, voided or not.
- **Player**: a student in the room, points, removed or not.
- **Answer**: one per question and player: choice, time taken, correct, points.
- **Ticket**: single use, lets one browser open one connection.

## 3. API

REST for what is not live:

| Call | Who | Notes |
| --- | --- | --- |
| `POST /api/live-challenges` | teacher | class, exam, settings; `Idempotency-Key`; tells the class through the inbox |
| `GET /api/live-challenges?classId=&state=` | teacher | keyset page |
| `GET /api/live-challenges/{id}` | teacher | settings; after the end, results by player and by question |
| `GET /api/me/live-challenges?classId=` | student | rooms open now, and finished ones the student played, each with the student's own `points` and, once finished, `rank`; every room head names the teacher and counts the seats |
| `GET /api/me/live-challenges/{id}` | student | the room's head while it runs; after it finished, the player's own result; a cancelled room, head only, for a seated student who was not removed |
| `POST /api/live-challenges/{id}/tickets` | both | `{ticket, url, expiresAt}` |

Live: `GET /ws/live-challenges/{id}` upgraded to WebSocket. Envelope `{type, seq, data}`.

| Client sends | Server sends |
| --- | --- |
| `answer {position, choices[]}` | `room.snapshot` (first message of every connection) |
| `ping {sentAt}` | `lobby.changed`, `question.prepare`, `question.open`, `question.closing`, `question.closed`, `room.paused` |
| `host.start`, `host.next`, `host.close_question`, `host.pause`, `host.resume`, `host.finish`, `host.remove_player` | `answer.accepted`, `answer.refused`, `question.progress` (teacher only) |
| | `room.finished`, `pong {sentAt, serverTime}`, `removed`, `error` |

`question.progress` carries `answeredPlayerIds`, the players whose answer is stored, at most four times a second and
never to players. A board row carries `earned`, the points of the question just closed (0 on the final board). The
teacher receives every seated player in `leaderboard`, also with the board hidden from players, who receive the top
five or, when hidden, nothing. `question.closed` carries `playerCount`, the seats taken then, and the snapshot of a
`REVEAL` room carries `question` as well, so someone reloading can draw the answers.

Every host command carries the phase and position it was pressed in. A command for a phase already left does
nothing and returns a snapshot, so a double click on Next cannot skip a question.

## 4. High-level design

```mermaid
flowchart LR
  T[Teacher screen] & S[Student devices] -->|REST| BFF[Web BFF]
  BFF --> API[Backend REST]
  T & S <-->|wss + ticket| WS[WebSocket handler]
  WS --> R[Room: one queue, one writer]
  R -->|batched writes| PG[(PostgreSQL)]
  API --> PG
  S -->|pictures| OBJ[Object storage]
```

One room is one queue read by one virtual thread. Joins, answers, host commands and timer ticks all enter
that queue, so a room needs no locks and has one order of events. The thread takes what is waiting (up to 100
commands), stores it in one transaction, then confirms and broadcasts. PostgreSQL holds everything needed to
rebuild the room; memory only holds what is cheap to rebuild.

```mermaid
stateDiagram-v2
  [*] --> LOBBY
  LOBBY --> PREPARE: start
  PREPARE --> OPEN: 3 s
  OPEN --> CLOSING: time up, all answered, closed early, or finish
  CLOSING --> REVEAL: cutoff passed and answers stored
  REVEAL --> PREPARE: next, or by itself after 10 s
  REVEAL --> FINISHED: the same after the last question
  LOBBY --> CANCELLED: finish before start
  PREPARE --> FINISHED: finish
  CLOSING --> FINISHED: finish was pressed while open
  REVEAL --> FINISHED: finish
```

## 5. Deep dives

### 5.1 Transport

| Option | For | Against |
| --- | --- | --- |
| Polling | Simplest | 50 players each second is 50 requests/s a room all the time, and still up to 1 s late |
| SSE down, REST up | Already used by the bell; one-way push fits most of the traffic | Every answer is a full request through the BFF, with its own sign-in check, and shares the 200 requests-in-flight cap with everything else. Workable at 50 players, but with no presence, no order between messages and no clock sync |
| **WebSocket** | One signed-in connection, ordered, tiny answers, presence and clock sync for free | New sign-in path, proxy settings, connections to look after |
| WebRTC | Lowest delay | Peer to peer; the server must decide here |

SSE is the right answer when readers far outnumber writers, as in live comments. Here every player writes on
every question at the same moment, so WebSocket. Raw Spring WebSocket with our own messages, not STOMP: its
topics give nothing to a room that sends each player something different. The bell stays on SSE.

### 5.2 Fan-out: send less instead of sending faster

Broadcasting each answer to everyone costs 50 x 50 = 2,500 messages a question. Players do not need it, and
a moving leaderboard would reveal who was right before the question closes. So:

- while a question is open, only the teacher gets the answered count, at most 4 times a second;
- each player gets one `question.closed` with the key, the option counts, the top 5 and their own points and
  rank, together;
- lobby changes are merged the same way.

That is about 200 messages a question and room (prepare, open, confirm, close) instead of 2,500 (*estimate*). Shared parts are serialized
once. A 2 KB question to 50 players is 100 KB, about 8 ms on 100 Mbps.

### 5.3 Time and fairness

- The server sends `opensAt` and `closesAt`; each device draws its own countdown. No message per second.
- `ping`/`pong` every 10 s gives the device its offset to the server clock, used for display only.
- An answer's time is stamped when its frame arrives, before the queue, so a busy room does not cost points.
- Two steps: `question.prepare` shows the prompt for 3 s, `question.open` brings the options. Reading time is
  equal and nobody can answer from an early message.
- **The key leaves only after the last answer is in.** Closing, for whatever reason, sets a cutoff 500 ms later (at
  once when everybody answered). Frames stamped up to the cutoff count, scored at the full time at most. Then
  the room drains its queue, commits, and only then sends `question.closed` with the key. `CLOSING` tells players
  nothing they could use, and no answer is accepted after the reveal began.
- Points for a correct answer: `1000 x (1 - (time / limit) / 2)`, Kahoot's published formula; without the
  speed setting, 1000. At 20 s, 100 ms is 2.5 points, so no latency credit is needed. Wrong is 0. Each question is rounded to a whole
  number. Equal points share a rank (1, 1, 3), listed by name; the board says how many more share the last rank it
  shows. Time never breaks a tie, or it would still decide the order when speed points are off.

### 5.4 An answer is counted exactly once

Unique key (challenge, position, student), written with `INSERT ... ON CONFLICT DO NOTHING`. The first answer
stands; a resend gets the confirmation of the stored one. Confirmation only after commit. The choice is final.
The room has one writer, so contention inside a room does not exist; the key is what still holds if
two processes ever ran the same room.

Batching: 50 answers in a burst are a few multi-row inserts instead of 50 commits, so a room uses one of the
pooled connections (20 by default, 10 proposed for a small server), not all of them.

If the closing transaction fails, the room stays in `CLOSING`, says it is saving, and tries again; it never reveals
unsaved points.

Correctness and points are computed when the answer is stored and told to nobody before the question closes.
The confirmation says "received", never "right".

### 5.5 Leaderboard

At close, one statement adds the question's points to the players; the room ranks them in memory. Sorting
50 rows takes well under a millisecond. A Redis sorted set earns its place with 100,000 contestants and
updates all the time, as in a coding contest, not here.

### 5.6 Leaving, returning, restarting

- **Dropped connection:** the device reconnects with a new ticket; first try after a random 0–1 s, then
  doubling up to 5 s, and at once when the network or the page comes back. Every connection starts with a full snapshot, so there is no message history to
  replay and no gap to detect. An answer not confirmed is sent again; 5.4 makes that safe.
- **Dead connection:** the server sends a protocol ping every 10 s and closes after 25 s without an answer. Browsers
  answer these without running page code, which hidden tabs are throttled in. The JSON `ping` is only for the clock.
- **"Everyone answered"** waits for connected players and for those who dropped within the last 5 s, so a short
  Wi-Fi gap does not cost a question.
- **Second tab of a player:** the new connection replaces the old one, which gets its own close code. The page then
  offers "play here" and does not reconnect by itself; otherwise two tabs would evict each other for ever.
- **The teacher may hold three connections** (a fourth replaces the oldest, which does not reconnect by itself), for a control window and a projector. Commands are safe from both
  because each names its phase.
- **Teacher gone:** the open question closes on time and the room waits in `REVEAL`. After 15 minutes without
  the teacher the room finishes with the points so far. A room lives 3 hours at most.
- **Rooms nobody returns to:** a job every minute finishes rooms past the 15-minute or 3-hour limit straight from the
  database, and creating a room does the same check. Otherwise one abandoned room would block its class.
- **Backend restart:** rooms are rebuilt from PostgreSQL when someone reconnects. A clean shutdown closes with "service
  restart", and clients spread their first try over 0–5 s and honour `Retry-After`: 250 ticket calls within one
  second could hit the 200 in-flight cap. A question that was open is
  voided for everybody, shown as such, and the teacher moves on. Nobody gains or loses from the outage.

### 5.7 Slow devices

Each connection has a bounded outgoing queue (64 KB) and its own virtual thread that sends. The room only puts
messages in the queue and never waits for a socket. A full queue, or a send longer than 5 s, closes the
connection and the device comes back to a snapshot. Spring's `ConcurrentWebSocketSessionDecorator` alone is not
enough: the thread that finds the socket free does the blocking send itself, and its limits are checked only
when another thread sends. The container's own send timeout is set to 5 s as well.

### 5.8 Sign-in and abuse

- The web keeps access tokens in cookies the browser code cannot read, and Next.js routes cannot take a
  WebSocket upgrade. So the page asks for a ticket through the BFF and connects straight to the backend.
- A ticket is random, stored hashed, works once, for one person and room, for 30 s. It travels in
  `Sec-WebSocket-Protocol`, never in the URL, where proxies log it.
- The handshake checks `Origin` against a configured list.
- Membership is read again before every question, so a student removed from the class is disconnected.
- Inbound: 4 KB a message, 10 messages/s a connection.
- **A class shares one address.** 50 students behind one school network connect in the same minute, so tickets
  and handshakes are limited per person, and the per-address baseline must not refuse such a class.
- The key never leaves the server before a question closes.
- **An exam still in use as a test:** playing it shows its answers to the class. Creating a room from an exam that is in a
  scheduled or open round is refused with its own error until the teacher confirms it in the request.

### 5.9 Pictures are the largest load

50 players loading one 200 KB picture is 10 MB, about 0.8 s on 100 Mbps, and five rooms together over the 3 s of reading time. The live
messages are nothing next to that.

- One link per picture for the whole room, so a device loads it once. Read links live 60 s today and every signing
  makes a different address, so a room's links live 15 minutes and are signed again only when under 2 minutes
  are left.
- The next question's prompt pictures are announced during the previous reveal. Option pictures come with
  `question.prepare`, in random order and without saying which option they belong to.
- The page keeps the loaded picture and does not depend on the link afterwards.
- Pictures are readable by the room's players only, through a policy of this feature; the one for attempts asks for an
  exam paper, which a player does not have. Explanation pictures come with the reveal.

### 5.10 More than one server

Start with one instance: 250 connections are far below what one process holds. The room row has an `epoch`; an
instance taking a room over raises it, and every write names it, so an old process cannot write during a
deployment. A process that finds its epoch lost closes its connections and forgets the room.

When one instance is not enough, route by room: the proxy sends `/ws/live-challenges/{id}` by a consistent hash of the id,
so everyone in a room is on one server. The room code does not change and no Redis pub/sub is needed.
Centrifugo stays the alternative if connections must be separated from the backend.

### 5.11 What we watch

Rooms and connections open, time from arrival to confirmation, time to send an opening to a whole room, queue length,
connections closed for being slow, voided questions. No player names or answers in logs.

### 5.12 Rules for the edges

- **Finishing while a question is open** counts that question: it closes as usual and its answer is in the results. One still in
  `PREPARE` counts as not played.
- **Automatic next question (owner's wish, 25 December):** `REVEAL` lasts 10 seconds (4 s answers, 6 s board), then
  the server moves on by itself; after the last question it finishes the game. `question.closed` and the snapshot
  carry `nextAt` (server time, null while held). `host.pause` and `host.resume` hold and release it; a pause may come
  in any phase of a started game and lasts until released, and release gives the full 10 seconds again when in `REVEAL`.
  `host.next` still moves on at once. With no teacher connected the move is held, not run; the first teacher back
  starts a fresh 10 seconds, unless the game is paused. `room.paused {paused, nextAt}` tells everybody. Timer and
  click both name phase and position, so only one of them moves the room.
  The pause is stored on the room, so a restart keeps it.
- **Board rows carry the place before:** every row (and the player's own) has `previousRank`, null on the first
  question or for a new player, so the screens can show who climbed. It is
  worked out from the board before the current question's points, among those still in the room.
- **Teacher away:** 15 minutes in the lobby cancels the room, later it finishes. The 3 hours count from creation.
- **Restart:** during `PREPARE` the question is prepared again; during `CLOSING` the stored answers are scored as usual;
  only a question that was `OPEN` is voided. Voiding is the one case where a confirmed answer earns nothing.
- **Nobody connected:** the question waits for its time limit. An empty room may be started.
- **A frozen but connected device** can hold back "everyone answered"; the time limit still closes the question.
- **Removed by the teacher:** no way back into that room; the student reads their own result, without a rank. Removed
  from the class: same, and the seat is free.
- **More than 50 usable questions:** the first 50 are played and the rest are counted as left out.
- **A malformed answer** is refused and may be sent again correctly. Breaking the size or rate limit closes the
  connection with its own code.
- **Hidden board:** classmates' names and points are never sent to players, also at the end; own rank is.
- **Archiving a class** with an unfinished room is refused, as with an open round.
- **Identity:** the ticket is the identity on the socket. A ticket of another room is refused; whoever holds a valid one
  plays as its owner, which is why it is short and single use.

## 6. Sources

[Delivery framework](https://www.hellointerview.com/learn/system-design/in-a-hurry/delivery) (structure of this
document), [Live Comments](https://www.hellointerview.com/learn/system-design/problem-breakdowns/fb-live-comments)
(SSE against WebSocket, routing viewers of one topic to one server),
[LeetCode](https://www.hellointerview.com/learn/system-design/problem-breakdowns/leetcode) (contest leaderboard),
[Kahoot points](https://support.kahoot.com/hc/articles/115002303908),
[Razzia](https://github.com/Ralex91/Razzia) and [ClassQuiz](https://github.com/mawoka-myblock/ClassQuiz) (code).
The realtime, auction and contention pages of Hello Interview are mostly behind a paywall and were not used.
No engineering write-up by Quizizz was found.

## 7. Plan: teacher-led mode, backend

Feature `livechallenge` in `trellis-assessment`; a teacher's class and exam rules are the ones rounds use.

1. **ADR 0023** "WebSocket for live challenges": the decision of 5.1, one owner per room, tickets. Amends
   ADR 0016, which left WebSocket for this, and ADR 0017, which made REST the only transport; the two lines in
   `AGENTS.md` that say so change with it.
2. **Migration** `assessment/010-live-challenge.sql`: `live_challenge`, `live_challenge_question`,
   `live_challenge_player`, `live_challenge_answer`, `live_challenge_ticket`; `database.dbml` with it. At most
   one unfinished room a class.
3. **Settings:** seconds a question 5–120 (20), speed points (on), leaderboard shown to players (on). Questions:
   single choice, multiple choice (all right or nothing) and true/false, at most 50. Others are left out and
   the response says how many; none left is refused. Option order is the same for everybody.
4. **REST** as in section 3, with the module's permissions, rate limits, audit and errors; inbox kind for "a
   challenge is open".
5. **Room** as in section 4: domain state machine without Spring; a runtime that owns queue, timers and
   connections; use cases that own the transactions. No transaction or lock held while sending.
6. **WebSocket edge:** handshake with ticket and Origin, message records, limits of 5.7 and 5.8, clean closing on
   shutdown. Message types are exported in the OpenAPI components so that the web generates them.
7. **Tests:** state machine and scoring; through a real socket: full game, one answer counted once under resend and
   concurrency, late answer, double Next, reconnect in each phase, second tab, removed student, an answer in the last 500 ms and one after the reveal,
   a player who stops reading, an abandoned room, ticket reuse,
   expiry, another room's ticket, foreign Origin, restart with an open question, slow connection, key absent from every
   message before the close.
8. **Load script** in `build-logic/`: 50 players x 5 rooms against a running stack, reporting the targets of
   section 1, including everyone reconnecting after a restart.

The web follows on the merged contract: teacher's room and projector view, student's play screen, results. It also needs
the backend's `wss:` address in the production content policy, a screen wake lock on phones, and an immediate
reconnect when a hidden page becomes visible.

## 8. Load test, 26 December

`build-logic/scripts/load/live_challenge.py` on `659c2313`: 5 rooms of 50, 10 questions, the backend restarted during
question 6. One laptop (10 cores; Docker 10 CPUs, 7.7 GiB) runs client and stack. Other local stacks were up but idle
(backends below 2% CPU before each run). Events in memory, tracing off. Run 1 started on a freshly created backend.

| Run | 1-minute load before / average / peak | Opening p50 / p95 / p99 | Confirmation p50 / p95 / p99 | Return after restart p95 |
| --- | --- | --- | --- | --- |
| 1 | 3.6 / 6.5 / 9.4 | 21 / 46 / 53 ms | 3 / 7 / 12 ms | 3.5 s |
| 2 | 8.3 / 5.9 / 7.6 | 19 / 30 / 33 ms | 3 / 5 / 9 ms | 3.5 s |
| 3 | 3.7 / 3.7 / 4.3 | 15 / 29 / 31 ms | 3 / 5 / 8 ms | 3.7 s |

Opening meets its target (p95 ≤ 300 ms) in all three, as do confirmation (≤ 200 ms) and return (255 of 255 within
10 s). Each run: 2,375 answers confirmed and stored, none lost or doubled, no wrong total, no refusal, 5 rooms
finished. The backend answered again 14–15 s after the restart was asked for; its memory peaked at 884 MiB.

An earlier run on a busy machine gave 358 ms (another gave 69 ms). It did not come back here, so its cause was not
traced.
