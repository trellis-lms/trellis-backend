# TL-170 — Flood and DDoS protection plan

Status: D1-D3 and D5 implemented. D4 documented, not applied. D6: runbook and alert list written; load test and alert rules deferred until go-live. The owner decided section 4's Redis-failure policy, bot challenge and quota numbers on 27 December 2026; hosting and target load stay open ([ADR 0005](../../adr/0005-layered-rate-limiting.md)). Jira: TL-170.

## 1. Goal

Keep Trellis available under request floods, credential stuffing and expensive-query abuse. Defences
are layered (edge, BFF, backend, workers). This plan extends the existing rate limiting (ADR 0005,
`docs/guide/rate-limiting.md`, TL-113) and does not replace it.

## 2. Current state (code survey, 2026-12-15; not yet verified on the deployment topology)

| Area | Present | Gap |
| --- | --- | --- |
| Per-operation quota | `@RateLimited` and Bucket4j. Prod stores buckets in Redis, shared across instances. Login, register, forgot, reset, preview, create and video policies in `config/rate-limit.yml`. | Covers only annotated use cases. |
| Per-IP HTTP quota | `HttpRateLimitFilter` on the 7 POST routes under `/api/auth/*`. | No per-IP or per-actor quota on any other route, including `/api/graphql`. |
| Client IP | `ClientAddressResolver` trusts `X-Forwarded-For` only from `trellis.rate-limit.http.trusted-proxies`. The default is empty. | The BFF (`trellis-web` `src/app/api/[...path]/route.ts`) forwards the client's `X-Forwarded-For` unchanged. Trusting the BFF lets a client spoof its IP. Not trusting it puts every user in one bucket. |
| Server limits | Virtual threads. Hikari pool 20. Graceful shutdown 30 s. | No Tomcat header/body/connection limits, no pool-acquire timeout, no `statement_timeout`, no concurrency cap, no global maximum page size. |
| GraphQL | Depth 15 and complexity 200 per request. Introspection off in prod. | No cost quota per caller. |
| Redis failure | The circuit opens and protected routes fail closed (503). | Redis becomes a target. The per-route policy is not decided. |
| Edge | The web app deploys to Cloudflare Workers (OpenNext). | No WAF, rate rules or bot challenge in config, and the origin is not locked to the edge. |
| Workers | Kafka backpressure (`max_pending`). The SDK retries 4 times with backoff and honours `Retry-After`. | No jitter (to verify) and no circuit breaker. |

## 3. Phases

Each phase is one or a few small commits on its own branch, `feat/TL-170-<slug>`.

| Phase | Repo | Work | Exit criteria |
| --- | --- | --- | --- |
| D1 | web, backend | The BFF drops client `X-Forwarded-For`, `X-Real-IP` and `Forwarded`, then sets `X-Forwarded-For` from the trusted edge value (`CF-Connecting-IP` on Workers). The backend's `trusted-proxies` names only the BFF/ingress ranges, and the topology is documented in `rate-limiting.md`. | A spoofed header is ignored. Two clients behind the BFF get distinct buckets. |
| D2 | backend | Explicit Tomcat limits: `max-http-request-header-size`, `max-swallow-size`, `connection-timeout`, `max-connections` and a request body cap. Hikari `connection-timeout` of about 2 s. A `statement_timeout` for the application role. A filter capping in-flight requests, answering 503 with `Retry-After`; actuator is on its own port and is not capped. A global maximum page size clamp. All values as config keys classified in `SensitiveProperties`. | Under overload, the backend sheds load in bounded time and readiness stays responsive. |
| D3 | backend | Baseline quotas through the existing engine and Redis store: per IP for all `/api/*`, per actor for authenticated calls, and GraphQL weighted by computed complexity. | Every public route is covered and 429 responses carry `Retry-After`. |
| D4 (deferred until go-live) | infrastructure, docs | An edge in front of both web and API, with the origin reachable only from it (tunnel or allowlist). WAF managed rules. Rate rules on `/api/auth/*` and `/api/graphql`. A bot challenge on auth flows past a threshold. No account lockout, because lockout is itself a denial vector. | Configuration documented and applied in the target environment. |
| D5 | ai | Jitter on SDK backoff, plus a circuit breaker on repeated 503/429, so workers do not amplify an overload. | Unit test of the retry schedule and the open circuit. |
| D6 (deferred until go-live) | all | A k6 load test against the staging topology. Alerts on 429/503 rate, p95 latency and DB pool saturation. An incident runbook (how to tighten edge rules and enable attack mode). | Load-test report and runbook committed. |

Order: D1 first, because it is a correctness bug in the existing quotas. D2 and D3 follow, then D4
once hosting is known, then D6; D4 and D6 are deferred until go-live (owner decision 2026-12-15). D5 is independent.

## 4. Decisions for the owner

1. Backend hosting, and whether the API sits behind the same edge as the web (needed only at go-live).
2. Redis-failure policy per route: fail closed (today) or fail open for low-risk routes.
   Provisional, implemented 2026-12-15 with D3: the new baseline quotas (per address, per actor,
   GraphQL cost) fail open; the existing `/api/auth` and per-operation policies stay closed.
3. Whether to use a bot challenge (for example Turnstile) on login, register and forgot-password.
4. Quota numbers and the target load for D6 (the target load is needed only at go-live).
5. Whether D1–D3 get feature tests (testing policy T5).

## Review fixes (backend `49c7d39`)

- Per-IP baseline: skipped for callers verified by the internal key; `trellis.rate-limit.http.client-quota.enabled` switches it off; the `prod` profile refuses to start when it is on and `trusted-proxies` is empty.
- D2: the setup job (`trellis.setup.enabled=true`) applies no statement timeout by itself; the manual `TRELLIS_DB_STATEMENT_TIMEOUT=0` step is gone.
- An unparseable client address in the baseline filter is now a problem response (`INVALID_CLIENT_ADDRESS`).
