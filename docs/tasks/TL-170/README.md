# TL-170 — [SEC] Harden the platform against request floods and DDoS

Jira: [TL-170](https://tama-nguyen.atlassian.net/browse/TL-170). Observed Jira status: **To Do**,
read 2026-12-15. Repository status: **phases D1, D2, D3 (backend, web) and D5 (ai) are done on
`feat/TL-170-flood-protection` in each repo (branched from `feat/TL-169-audience-preview`); D4 and
D6 are deferred until go-live (owner decision 2026-12-15, the project runs only locally)**. No Jira or Confluence change was
made.

| Document | Purpose and status | Affected modules or contracts | Relevant commits |
| --- | --- | --- | --- |
| [Flood protection plan](plan-flood-protection.md) | Survey of the current limits and the phases D1-D6. D1, D2, D3 and D5 implemented; D4 (edge) and D6 (load test, alerts, runbook) deferred until go-live. Section 4 decisions: see the follow-up below | `trellis-platform` (client address, filters, GraphQL cost), `trellis-platform` (rate-limit engine and stores), `trellis-app` configuration (`config/web.yml`, `config/persistence.yml`, `config/rate-limit.yml`), trellis-web BFF route, trellis-ai SDK and backoff; no API contract change | backend `0432861` (plan) |
| Phase status | D1 done (web BFF forwards only a trusted client address; backend topology documented in [rate limiting](../../guide/rate-limiting.md)). D2 done (Tomcat, Hikari and statement limits, in-flight cap). D3 done (per-IP, per-actor and GraphQL cost quotas). D5 done in trellis-ai. D4, D6 deferred until go-live | backend, web, ai | Backend: D1 `f76c3ae`, D2 `0b32308`, D3 `a068119`, review fixes `49c7d39` (internal-key callers skip the per-IP baseline, `client-quota.enabled`, prod fail-fast without trusted proxies, setup mode without statement timeout, invalid address as problem response, `final` pass). Web: D1 `f02237c`. AI: D5 `8d8c8e7` |
| Breaking-change entry | Operator-facing note in [breaking changes](../../how/breaking-changes.md): production needs `TRELLIS_RATE_LIMIT_TRUSTED_PROXIES` (or the quota off), plus the new timeout, body, and in-flight limits. Done | docs only | Backend: `ec3e5a8` (`docs(how): record the TL-170 deployment configuration changes`); this commit (defers D4 and D6 until go-live) |

Related: [TL-113](../TL-113/README.md) if present in the checkout (layered rate limiting, ADR 0005).

## Follow-up, 27 December 2026

Branch `feat/TL-170-flood-limits`: per-person write quota, env overrides for the HTTP quotas,
Tomcat `accept-count`, class member and invite pages capped at 100, spoofed-address tests, and the
[runbook, alert list and edge notes](../../guide/rate-limiting.md#flood-incident-runbook). The owner
confirmed the quota numbers (3000/min per address, 600/min per actor, 300/min for a person's writes), the Redis-failure policy,
no bot challenge or lockout, and a documented-only edge
([ADR 0005](../../adr/0005-layered-rate-limiting.md)). Feature tests are required by the testing
policy since this date.

Open: the live-challenge handshake's 429 carries no `Retry-After`; per-address buckets key a whole
IPv6 address, so a caller owning a /64 can rotate addresses.

## Next

- Owner approval is needed before pushing the three branches.
- D4 (edge in front of web and API, origin lock) and D6 (staging load test) are deferred until go-live; they need the hosting decision and staging.
