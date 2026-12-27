# TL-237 — [BE+FE] Let users turn every guide on and off

Jira: [TL-237](https://tama-nguyen.atlassian.net/browse/TL-237). Status: In Progress; both halves
are on `feat/TL-237-guide-settings` (one commit per repository), not pushed.

| Document | Purpose and status | Affected modules or contracts | Relevant commits |
| --- | --- | --- | --- |
| This file | Scope, API, decisions | `trellis-identity`, `trellis-app`, `GET/PUT/POST /api/me/guides`, OpenAPI and client packages, changesets `identity-020`, `identity-021`; trellis-web guides, settings, welcome and tours | the commit that adds this file |

## Model

`user_guide_preference(user_id, role, guide_key, enabled)`, unique on the first three. No row means the
guide behaves as by default; `false` is closed or switched off; `true` is switched on again, which
shows a start card even when every step is done. The server does not know the list of guides: the web
registry owns it, so a new guide needs no backend change.

## API

| Endpoint | What |
| --- | --- |
| `GET /api/me/guides` | the caller's stored choices |
| `PUT /api/me/guides/{role}/{key}` `{enabled}` | upsert; `TEACHER` needs `course:create`, else 403 |
| `POST /api/me/guides/import` `{items}` | one-time move from a browser: inserts `false` only where nothing is stored; teacher items from a non-teacher are skipped |

Writes are limited to 30 a minute per user (`identity-guide-write`).

## Decisions

- Welcome and tours previously existed only with the mock backend; they now work against the real one.
- `identity-021` records the welcome as closed for accounts that already exist.
- A start card hidden because every step is done shows its switch as off.
- Finishing or skipping a tour stores nothing; only the switch hides the "show me how" links. "Replay"
  and the account menu item always work.
- A review guide switched on with no cards waits for cards. One overlay at a time: welcome, then tour,
  then review guide.
