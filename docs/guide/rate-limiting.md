# Rate limiting

Native auth POST routes consume an HTTP IP quota before bearer authentication. Controller login,
register and reset methods consume a separate canonical email quota before calling the use case. Recovery
declares SKIP_VOID on its controller annotation. The aspect checks email quota before the use-case transaction. Exhausted recovery
email quota returns 202 and sends no mail. HTTP exhaustion returns 429 and Retry-After. Limiter
store failures return 503 on covered routes and operations.

Configuration uses Spring field @Value. Profiles document all initial bandwidths as
capacity/ISO-duration, with comma-separated bandwidths in one atomic bucket. HTTP action and session
defaults are provisional 60/minute and 120/minute. Measure client retries and NAT traffic before
production rollout. These are greedy token buckets. A capacity is available immediately, then
tokens refill continuously.

Production requires TRELLIS_RATE_LIMIT_KEY_SECRET, TRELLIS_RATE_LIMIT_NAMESPACE and a Redis URI
in TRELLIS_REDIS_URI. Use a dedicated high-entropy HMAC secret shared by serving instances.
The prod store defaults to Redis and rejects memory. Dev/test use bounded memory storage, where
eviction and restart reset quota.

Set TRELLIS_RATE_LIMIT_TRUSTED_PROXIES to comma-separated proxy CIDRs only for proxies controlled by
the deployment. Keep server.forward-headers-strategy=none and disable servlet-container remote-IP
rewriting. The limiter must inspect the real TCP peer before trusting X-Forwarded-For.
The ingress must overwrite untrusted incoming headers and restrict backend origin access.
With an empty trust list the limiter uses the peer address.

### Client address topology (TL-170 D1)

Every per-client quota keys on the address `ClientAddressResolver` derives. It starts at the TCP
peer and, while the current hop is a trusted proxy, steps left through `X-Forwarded-For` (all
header lines, rightmost first) until it reaches an untrusted address, which becomes the client. A
client behind an untrusted peer can therefore never choose its address.

- The BFF (trellis-web) drops every client-supplied address header (`X-Forwarded-For`,
  `X-Real-IP`, `Forwarded`, `CF-Connecting-IP`, `True-Client-IP`). When `TRELLIS_CLIENT_IP_HEADER`
  names a header the platform sets and clients cannot spoof (`cf-connecting-ip` on Cloudflare
  Workers) and its value is a valid IP, the BFF sends exactly that as `X-Forwarded-For`; otherwise
  it sends none.
- Put the BFF or ingress egress ranges, and only those, in `TRELLIS_RATE_LIMIT_TRUSTED_PROXIES`. If
  the list is empty the backend sees the BFF's address, and all users share one bucket. If it
  holds ranges a client can reach directly, the client can pick its own bucket.
- Restrict the backend origin to those ranges at the network level (D4); a direct caller outside
  them is limited by its own peer address.

## Baseline quotas (TL-170 D3)

Besides the route and operation policies above, every `/api` request spends tokens from
shared buckets, all through the same engine and store, configured under `trellis.rate-limit.http`:

| Policy | Default | Subject and hook |
| --- | --- | --- |
| `client` | 3000/PT1M | the resolved client address; `ClientQuotaFilter`, in the security chain right after the internal-key filter and before the auth route policies. OPTIONS is not counted. |
| `guest` | 3000/PT1M | the resolved client address, **instead of** `client` on `/api/guest/**`: a class behind one address takes an exam there with no account to be counted by. Attempt writes are further bounded per guest. |
| `actor` | 600/PT1M | the authenticated actor (`USER:<id>` or `SERVICE:<id>`); `ActorQuotaFilter`, a servlet filter ordered right after the request-context filter, so it runs after bearer and internal-key authentication and the preview lens. Anonymous and system callers are skipped. |
| `actor-write` | 300/PT1M | on top of `actor`, a signed-in person's writes (every method but GET, HEAD and OPTIONS). Services are not charged. |

Each number is overridden by `TRELLIS_RATE_LIMIT_HTTP_<NAME>` (for example
`TRELLIS_RATE_LIMIT_HTTP_ACTOR_WRITE`). The owner confirmed the defaults on 27 December 2026
([ADR 0005](../adr/0005-layered-rate-limiting.md)). Everyone behind one address shares the
`client` bucket, which is why it is sized for a school class.

A refused request is 429 with `Retry-After`. A request pays the client bucket, then the route policy (auth routes), then
the actor bucket: a flood from one address is refused before it reaches authentication, and one
account cannot spend another's quota. Size the numbers against the BFF topology above: if every
user shares the BFF's address, the client bucket becomes a global limit.

### Per-address baseline and the web proxy

The per-address bucket is only meaningful when the backend can tell callers apart. Three rules
keep it from becoming a global limit:

- A caller verified by the internal key (a worker or the BFF's service delegation) is **not**
  charged to the address bucket: workers share a pod address and the BFF shares its own. The
  per-actor bucket still bounds them.
- `trellis.rate-limit.http.client-quota.enabled` (`TRELLIS_RATE_LIMIT_CLIENT_QUOTA_ENABLED`,
  default `true`) switches the per-address baseline off. The route policies and the actor quota are
  unaffected.
- The `prod` profile refuses to start when the client quota is enabled and `trusted-proxies` is
  empty (`WebMessages.CLIENT_QUOTA_REQUIRES_TRUSTED_PROXIES`). Declare the BFF or ingress ranges in
  `TRELLIS_RATE_LIMIT_TRUSTED_PROXIES`, or set `TRELLIS_RATE_LIMIT_CLIENT_QUOTA_ENABLED=false`
  knowing that no per-address baseline then applies. Dev and test keep the defaults.

An address that cannot be parsed is answered 400 `INVALID_CLIENT_ADDRESS` as a problem response.

The new policies have new ids, so existing keys, the revision and the namespace are unchanged and
no cutover is needed. Setting a different bandwidth for an existing policy follows the release
rules below.

**Redis failure policy (owner decision, 27 December 2026).** The baseline policies fail
open: when the store is down the request is allowed, `trellis.rate.limit` counts it with outcome
`fail_open`, and one WARNING is logged per open circuit. The `/api/auth` route policies and every
`@RateLimited` operation keep failing closed (503), because a login or reset flood is the abuse
the limit exists for.

## Server resource limits (TL-170 D2)

Rate limits do not bound what an admitted request can cost, so the server also limits resources.
Every value is a key in `config/web.yml`, `config/persistence.yml` or `config/identity.yml` with a
`TRELLIS_*` override.

| Limit | Default | Effect |
| --- | --- | --- |
| `server.max-http-request-header-size` | 16KB | larger headers get 431 |
| `server.tomcat.max-swallow-size` | 2MB | an unread body past this closes the connection |
| `server.tomcat.connection-timeout` | 20s | slow or idle connections are dropped |
| `server.tomcat.max-connections` | 8192 | Tomcat's own default, unchanged |
| `server.tomcat.accept-count` | 100 | connections queued past `max-connections`; further ones are refused |
| `server.tomcat.max-http-form-post-size` | 64KB | the API takes no forms |
| `trellis.web.request-body.max-size` | 1MB | larger `/api` body gets 413 (declared or streamed) |
| `trellis.web.request-body.large-max-size` / `large-paths` | 8MB / `/api/video-transcripts/**` | worker and browser transcript uploads carry up to 1,000,000 characters of text |
| `trellis.web.concurrency.max-in-flight` | 200 | the next `/api` request is answered 503 `SERVER_OVERLOADED` with `Retry-After` |
| `trellis.web.concurrency.retry-after` | PT1S | the `Retry-After` of a shed request |
| `spring.datasource.hikari.maximum-pool-size` (`TRELLIS_DB_POOL_SIZE`) | 20 | set 10 on a small host that PostgreSQL shares with the application |
| `spring.datasource.hikari.connection-timeout` | 2000 ms | a saturated pool fails fast |
| `trellis.identity.password-hash.max-concurrent` | 0 (processors - 1, from 1 to 8) | bcrypt runs at once; further requests wait. The ceiling protects a shared many-core host |
| `trellis.identity.password-hash.wait-timeout` | PT5S | a longer wait is answered 503 `SERVER_OVERLOADED` with `Retry-After` |
| `trellis.persistence.statement-timeout` | 15s | PostgreSQL `statement_timeout` on every pooled connection |

Virtual threads give no backpressure, so the in-flight cap is what keeps latency bounded under a
flood; the management port serves its own context and is never counted. Watch
`trellis.http.in.flight` (gauge) and `trellis.http.shed` (counter). The one-shot setup job runs
Liquibase on the application pool, so `config/persistence.yml` sets the statement timeout to 0
whenever `trellis.setup.enabled=true`; a slow migration is never cut off and nothing needs to be
set by hand. List pages are clamped to `PageSize.MAX` (100) in one place.

## Edge layer (not applied)

Nothing in this repository configures an edge, and the hosting is not chosen. Before go-live:

- Put web and API behind the same edge, with WAF managed rules and a rate rule on `/api/auth/*`.
- Let the origin accept traffic only from the edge (tunnel or address allowlist).
- Set `TRELLIS_CLIENT_IP_HEADER` on the web app to the header the platform sets
  (`cf-connecting-ip` on Cloudflare Workers), and `TRELLIS_RATE_LIMIT_TRUSTED_PROXIES` here to the
  web app's egress ranges.
- The live-challenge WebSocket connects straight to the API, so the edge must cover it too.

## Flood incident runbook

1. Find what is refusing: `trellis_http_shed_total` rising means the server is at its in-flight
   cap; `trellis_rate_limit_total{outcome="exceeded"}` by `policy` shows which quota is working;
   `hikaricp_connections_pending` above zero means the database is the bottleneck.
2. Find the source in the edge and request logs: one address, one account or many.
3. One address: block it at the edge. Without an edge, block it at the host firewall.
4. One account: suspend it and end its sessions from the admin user screen.
5. Many addresses: turn on the edge's attack mode and tighten its `/api/auth/*` rule.
6. Still overloaded: lower `TRELLIS_WEB_MAX_IN_FLIGHT` so admitted requests stay fast, or the
   `TRELLIS_RATE_LIMIT_HTTP_*` numbers, then restart. A changed quota follows the release rules
   below. Raising the database pool only helps when PostgreSQL has spare capacity.
7. Redis down: sign-in and other protected operations answer 503 while general traffic is
   **unthrottled** by the baseline quotas. Restore Redis first, and rate limit at the edge meanwhile.
8. Afterwards, record what tripped, what was changed and whether to keep it.

## Alerts to add

No alert rule exists yet. The thresholds are starting points to tune against a load test, which has
not been run.

| Alert | Signal | Starting threshold |
| --- | --- | --- |
| Shedding | `rate(trellis_http_shed_total[5m])` | above 0 for 5 minutes |
| 429 share | `http_server_requests_seconds_count{status="429"}` over all requests | above 5% for 10 minutes |
| 503 share | the same with `status="503"` | above 1% for 5 minutes |
| Limiter store down | `trellis_rate_limit_total{outcome=~"store_error\|fail_open"}` | any for 1 minute |
| Latency | p95 of `http_server_requests_seconds` on `/api` | above 1 s for 10 minutes |
| Pool saturation | `hikaricp_connections_pending` | above 0 for 2 minutes |
| Pool timeouts | `rate(hikaricp_connections_timeout_total[5m])` | above 0 |

The latency alert needs histogram buckets, which are off: set
`management.metrics.distribution.percentiles-histogram.http.server.requests=true` when the alerts
are deployed. A request refused inside the security filters may be recorded with `uri="UNKNOWN"`,
so group 429s by `trellis_rate_limit_total{policy}` and not by route.

## Release and rollback

1. Deploy compatible binary versions with exactly the same active policy values, revision,
   namespace and secret version. Include non-HTTP adapters when inventorying callers.
2. For a policy, namespace or secret change, stop admission to affected operations at every
   adapter. Drain in-flight requests and record the last consume time.
3. Wait the longest full-refill interval of the active bandwidths, measured from completion of
   draining. The initial recovery bandwidth needs one hour. Preserve the old Redis keys and secret
   version through the rollback window.
4. Apply the new configuration to every instance, confirm readiness and version equality, then
   resume admission. Record maintenance duration and configuration versions.
5. Before admission resumes, rollback can restore all old configuration. After admission resumes,
   prefer a compatible binary rollback using the current active configuration. Changing namespace,
   revision or secret again requires repeating the drain and full-refill wait for the active policy.

The initial migration from in-memory or legacy raw keys also requires this cutover for existing
operation quotas. Do not serve two namespaces simultaneously during a configuration transition.

## Operations

Monitor trellis.rate.limit counters by policy, outcome and store. Exceeded recovery email quota
appears under identity.account-mail/exceeded. Subject values never become metric labels. Monitor Redis
latency, key count, memory/eviction and 429/503 response rates independently. A Redis outage opens
a five-second circuit after a failed consume, with a two-second command timeout. Shared circuit
state protects the store across covered policies. Management remains available through its
existing security chain.

Run the JDK 21 Gradle build before deployment. Testcontainers verifies Redis concurrent quota and
restart persistence. Production load, BFF forwarding, mixed-version deployment and cutover drills
must be run against the deployment topology before rollout.
