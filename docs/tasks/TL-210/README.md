# TL-210 — Admin list filters

Jira: [TL-210](https://tama-nguyen.atlassian.net/browse/TL-210). The heading is a working title: it was
not checked against Jira. Repository status: backend committed on `feat/TL-210-admin-list-filters`,
not pushed. The web screens are a separate change in trellis-web.

| Document | Purpose and status | Affected modules or contracts | Relevant commits |
| --- | --- | --- | --- |
| This file | Backend scope, API, decisions and evidence | `trellis-common`, `trellis-identity`, `trellis-notification`, `GET /api/notifications`, `GET /api/admin/users`, OpenAPI and client packages, changesets `identity-019`, `notification-006` | the commit that adds this file |

## API

All parameters are optional and combine with AND. Ranges include both ends and take ISO-8601
date-times with an offset (`Z` or `+07:00`, sent as `%2B07:00`). A blank value does not filter.

| Endpoint | Parameter | Values |
| --- | --- | --- |
| `GET /api/notifications` | `status` | `DRAFT`, `PUBLISHED`, `ARCHIVED` |
| | `severity` | `INFO`, `WARNING`, `CRITICAL` |
| | `createdFrom`, `createdTo` | date-time |
| | `publishedFrom`, `publishedTo` | date-time of the latest publication |
| | `audience`, `query` (existing) | `ALL`, `STAFF`; title text |
| `GET /api/admin/users` | `role` | name of a system role, such as `platform-admin` |
| | `createdFrom`, `createdTo` | date-time |
| | `lastSignInFrom`, `lastSignInTo` | date-time |
| | `neverSignedIn` | `true`, `false` |
| | `status`, `type`, `q` (existing) | unchanged |

A bad value is `400` `VALIDATION_FAILED` with one entry per parameter in `errors`:

```json
{"code": "VALIDATION_FAILED", "status": 400,
 "errors": [{"field": "createdFrom", "code": "INVALID_RANGE",
             "message": "createdFrom must not be after createdTo"}]}
```

## Decisions

- One value per filter: the screens offer single choices.
- `status`, `type` and `audience` used to answer a bad value with `TYPE_MISMATCH` and no field list.
  They now answer `VALIDATION_FAILED` like the other filters; the status code is still 400.
- A role counts when the grant is global, of a system role and unexpired: the same condition, in the
  same SQL constant, as the user detail.
- Last sign-in is the newest row of `user_session_history`, as on the user detail. Nothing new is
  written. Accounts that sign in only through an external identity provider have no native session, so
  they appear as never signed in.
- `neverSignedIn` exists because the screen offers it and a range cannot say it. It cannot be combined
  with a sign-in range.
- A publication range matches `published_at`: drafts never match, a re-published notice counts at its
  latest publication, and an archived notice keeps its date.
- The caller's visibility rule still applies: a reader filtering by `DRAFT` sees only their own.
- **Source module is not implemented.** A notification stores no source; only an administrator creates
  one. When another module starts to post notices, add `notification.source_module` (not null, set by
  the creating use case, existing rows `notification`) and the filter with it.
- The list rows do not carry roles or last sign-in yet.

## Evidence

PostgreSQL 17 in a disposable Testcontainers database: 200,000 users, about 201,000 global grants,
480,000 session rows, 200,000 notices. `EXPLAIN (ANALYZE)` of one page of 21, third run; the machine
was under heavy load, so read the times as orders of magnitude.

| Query | Before | After | Change |
| --- | --- | --- | --- |
| Holders of a role with 10 of 200,000 accounts | 143 ms joining on the role name; 10 ms by role id | 0.06 ms | filter by id and `ix_role_grant_role_user` |
| Publication range, one old week | 23 ms (walks the created index) | 0.4 ms | `ix_notification_published` |
| Created range, one old week (users) | 17 ms | 17 ms | no index: the planner keeps the id order |
| Signed in within the last days | 0.06 ms | | none needed |
| Idle for a month | 25 ms | | none needed |
| Last sign-in inside an old window that matches nobody | 320 ms | | none helps: an index on `(created_at, user_id)` was not used |
| Status, severity and audience that match nothing | 12 ms | | none needed |

The old sign-in window is the slow case: it grows with the number of accounts. If it starts to matter,
store `users.last_sign_in_at` in the transaction that already writes the session history.

Tests: `UserDirectoryFilterTest`, `NotificationListFilterTest`.
