# 0023. WebSocket for live challenges

- Status: accepted
- Date: 2026-12-25
- Amends: [0017](0017-rest-only.md) (REST is the only API transport) and [0016](0016-live-inbox-signals.md)

## Context

A teacher-led live challenge sends the same moment to a whole class and takes a burst of answers back within
seconds. It needs presence, one order of messages and a shared clock. SSE with REST uploads gives none of
these, and every answer would pass through the web server's sign-in check and the requests-in-flight cap.

## Decision

The live part of a challenge runs over one WebSocket per device, connected to the backend directly. Everything
stored is still REST. The upgrade carries no bearer token: it needs a listed `Origin` and a single-use,
30-second ticket, bound to a person and a room, sent as the second subprotocol. One process serves a room; its
single thread takes commands from one queue. PostgreSQL owns the state: an answer is confirmed after it
committed, and an epoch on the room row fences a process that lost the room.

The WebSocket is for live challenges only. Any other use needs its own decision. The inbox signal stays on SSE.

## Consequences

- A reverse proxy must pass the upgrade and keep idle connections open
  ([running guide](../guide/running.md)).
- A restart voids at most the question that was open; rooms are rebuilt when someone reconnects.
- Running several instances needs a proxy that sends one room to one instance, for example by consistent
  hashing on the room id in the path. It is not built; the epoch only stops a stale process from writing.
- Message types are not part of any REST operation and are listed in the OpenAPI components so that clients
  generate them.
