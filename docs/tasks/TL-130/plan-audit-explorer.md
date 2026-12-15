# TL-130 — Audit explorer (runtime)

Jira: [TL-130](https://tama-nguyen.atlassian.net/browse/TL-130).

Status: backend and SDK committed locally for review 2026-12-15, Sprint 01; not pushed. Jira: TL-130.
- The privacy-request status moved to TL-62, and the tracing link moved to TL-63.
- Portal gating stays with TL-125.
- The Jira acceptance criteria require regression tests.

## 1. What exists (survey 2026-12-15)

- `GET /api/platform/audit-events` (`AuditEventController`, `SearchAuditEventsUseCase`, `@RequiresPermission(platform.audit:read)`, `JpaAuditEventStore`).
  - Filters: `aggregateType`, `aggregateId`, `actorId`, `occurredFrom`, `occurredTo`. Keyset by `id` DESC.
  - Returns `AuditEventView` (id, eventId, occurredAt, actorType, actorId, action, aggregateType, aggregateId, correlationId, traceId).
- `audit_event` has no payload, so it holds nothing to redact. It has no `outcome` column. Its indexes are `(aggregate_type, aggregate_id, id)` and `(occurred_at)`.
- Outcomes live in `security_event` (`action`, `outcome`, `error_code`, `correlation_id`). It has no endpoint.
- There is no export and no retention config for either table.
- The web audit page (`features/admin/compliance/AdminAuditPage`) is a mock composed from preview providers. The generated client already has the `search` operation.

## 2. Backend work

1. Add the `action` and `correlationId` filters to the audit search, as `andIfPresent` clauses. Add indexes `(action, id)` and `(correlation_id)` and `(actor_id, id)` in a new platform changeset, after checking the query plans. Follow the database-query-optimization skill and update the DBML.
2. Add `GET /api/platform/security-events`. Filters are actor, action, outcome, errorCode, correlationId and time range; keyset by `id` DESC. Permission `platform.audit:read`. This gives the explorer its outcome dimension without a second engine; reuse the `FilteredSelect` and keyset helpers.
3. Export: `GET /api/platform/audit-events/export` (CSV, same filters).
   - New permission `platform.audit:export` in `PlatformPermissions`, seeded to `platform-admin`.
   - Capped at 10,000 rows, with a 422 problem when the filter matches more.
   - Streamed. `@RateLimited` with a new policy. The export itself is audited (`platform.audit.exported`).
   - CSV injection guard: cells starting with `= + - @` are prefixed.
4. Retention: add `trellis.audit.retention` (default empty = keep forever) and show it through `GET /api/platform/audit-settings`, read-only. The purge job and its value are an owner decision, recorded in the plan; do not delete audit rows in this ticket.
5. Read-only: no write mapping on these paths. Add a test that `PUT/PATCH/DELETE` on `/api/platform/audit-events/**` give 405/404.
6. Scope: the explorer is global-only. A caller with only scoped grants (a course owner) gets 403. Scoped instructor history is a different feature (the TL-3 instructor activity mock) and stays out of scope.
7. Redaction rule, documented and tested: views never include token hashes, secrets or answer keys. The tables hold none, so the test asserts the view field set.

## 3. Web (after TL-114 is merged)

- `entities/audit/` with `audit.api.ts` and `audit.queries.ts` (a key factory) over the generated `search` operation and the new ones.
- `/admin/audit` (real) reuses the `AdminAuditPage` UI:
  - filters for actor, action, aggregate, correlation id and time window;
  - a toggle between business events and security outcomes;
  - cursor "load more" and a technical-details dialog;
  - an Export button gated on `platform.audit:export`;
  - the retention notice.
- `RequirePermission` with `platform.audit:read`. Use the widened `/admin` gate from TL-127.
- MSW handlers for the three endpoints. i18n in vi, en and zh. Remove the admin-preview audit route once it is replaced, if nothing else uses it.

## 4. Tests (backend)

- Each filter narrows the results.
- Keyset paging is stable while rows are inserted concurrently.
- Without `platform.audit:read` the answer is 403; a scoped-only grant gives 403.
- Export:
  - needs `platform.audit:export`;
  - the cap gives 422;
  - the CSV escapes formula cells;
  - the export writes an audit row.
- Security events filter by outcome.
- Write methods are refused.

## 5. Commits

1. `08090a3` — implementation plan.
2. `4fc5b04` — audit-event action and correlation filters.
3. `d24b20f` — Python SDK generator text-response decoding and regression tests.
4. Unrelated refactors split out of the explorer commit: `refactor(web)` controller conventions and
   `refactor(platform)` explicit version ETag parser with its test.
5. Explorer commit — audit explorer, security search, bounded exports, settings, generated
   contracts, database indexes and regression tests, then a `docs(tasks)` commit with review
   documentation. Resolve SHAs with `git log d24b20f..HEAD`.
6. SDK: `2b31efb` — generated audit client and HTTP contract tests; `e5d0c85` — stable worker status comparison.
7. Web remains a separate follow-up after TL-114; no web implementation is included here.

## 6. Implementation decisions and limits (2026-12-15)

- `AuditEventController` moved to `io.trellis.app.platform.web` so the public export method is
  actually advised by `@RateLimited` and satisfies the controller/AOP guardrail.
- Export reads at most `trellis.audit.export.max-rows` (default 10,000) plus one record in one query, rejects over-cap results with 422 before any
  headers/body, then streams CSV from the bounded immutable result. It does not hold a database
  cursor/transaction while a slow client downloads. The audit records preparation/disclosure of
  the authorized snapshot, not confirmation that a client received every byte.
- CSV is documented as `text/csv` / string in OpenAPI. The Python generator now returns response
  text for text media instead of JSON-decoding it. The video worker compares stable status values
  rather than a schema-order-dependent generated enum name.
- Policy name is `platform-audit-export`, following the existing configuration/bean convention.
  It is registered explicitly as a RateLimitPolicy bean (YAML alone does not register policies).
- Retention is bound as a typed Duration and validated at startup as empty or positive; the API renders it in ISO-8601 form. Settings always report
  `purgeEnabled=false`. No retention deletion is introduced.
- Regression evidence covers individual security filters, combined filters, time range refusal,
  safe response fields, authorization, refused writes, CSV escaping/export audit, cap refusal and
  existing audit cursor concurrency. No new portal or privacy/deletion engine is included here.
- See the task README for exact validation commands, query-plan evidence and the separate web scope.

Review addendum: existing operation ids are preserved, new security-event ids are wire strings,
settings no longer return an HTTP DTO from the application layer, and the export cap now has real
PostgreSQL/HTTP boundary tests. See README "Convention review and fixes" for the resolved findings
and verification. No externally released API is renamed by this work.

## 7. Deviations

- The identity changeset for the export permission is `016-audit-export-permission`
  (`identity-016-audit-export-permission`). TL-127 owns identity 012-015 on its own branch, so
  TL-127 must merge first; if it does not, the numbers swap and this file is renumbered.
- The CSV `eventId` column equals `id` on purpose: an audit event has no separate event id, its
  identity column is the event id, and the JSON view maps `eventId` to the decimal string of `id`
  (ADR 0004, no client-generated keys).
