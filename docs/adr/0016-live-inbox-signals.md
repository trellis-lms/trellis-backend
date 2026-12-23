# 0016: Live inbox signals over SSE

- Status: accepted (owner, 2026-12-22)
- Date: 2026-12-22

## Context

The notification bell must change as soon as an item arrives. The flow is one way, server to browser, and the
browser reaches the backend through the web BFF, which turns a cookie into a bearer token. Items are written
by an event consumer that may run on a different instance from the one holding the browser's connection.
Redis is optional in this platform; PostgreSQL is not.

## Decision

Server-sent events (`SseEmitter`), carrying a signal (the unread count) and never item content, so
authorization stays in the list read. WebSocket waits for two-way messaging.

Across instances: the writing transaction runs `pg_notify`, which PostgreSQL delivers only at commit. Each
instance keeps one `LISTEN` connection (`PostgresChannelListener`, platform) and wakes its own streams. That
listener is a named exception to "every statement runs through an entity" (ADR 0004): `LISTEN` reads and
writes no table, and the PostgreSQL driver hands notifications only to the holder of the connection. It
allows no table access outside a repository.

## Consequences

- Each serving instance permanently holds one pooled connection (`TRELLIS_DB_POOL_SIZE` includes it).
- A transaction-mode connection pooler between the application and PostgreSQL breaks `LISTEN`; signals then
  stop while reads keep working.
- Signals are not durable. A client re-reads the count on focus and on a timer.
- The per-user stream cap is per instance. A stream over the cap closes the person's oldest one instead of
  being refused, because a browser that left is only noticed when a write to it fails.
- A proxy in front must not buffer `text/event-stream` responses.
- A stream ends at token expiry, but ending a session earlier does not close it; until then it can learn only
  the unread count.
