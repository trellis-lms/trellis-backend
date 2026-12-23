# TL-220 — [BE+FE] Remove GraphQL: notification detail and stats over REST

Jira: <https://tama-nguyen.atlassian.net/browse/TL-220>

Observed 2026-12-23: backend work is in PR 27 together with the notification inbox, on branch
`feat/TL-209-notification-inbox`; the web part merges with it.

| Document | Purpose / status | Affected modules and contracts | Commits |
| --- | --- | --- | --- |
| [ADR 0017](../../adr/0017-rest-only.md) | Decision: REST is the only transport. Current. No separate plan document. | trellis-notification, trellis-platform (web), contracts/openapi, npm and PyPI packages; `GET /api/notifications/{code}/stats`; `/api/graphql` removed | the single commit of PR 27 |
