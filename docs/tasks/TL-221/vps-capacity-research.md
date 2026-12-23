# VPS capacity research (2 vCPU, 2 GB)

Research, 2026-12-23. **All the numbers here are estimates from code and published benchmarks, not
measurements.** Section 7 says how to measure them.

## 1. Target

| Item | Value |
| --- | --- |
| VPS | 2 vCPU, 2 GB RAM, 50 GB disk, 100 Mbps, unmetered traffic |
| Load | 500–1000 users online at once |
| Hard case | a whole class (up to 500) starting the same exam together |

## 2. What the code does today (facts)

| Area | Setting | Where |
| --- | --- | --- |
| Threads | virtual threads on; at most 200 requests in flight, then 503 + `Retry-After` | `application.yml`, `config/web.yml` |
| Connections | Tomcat `max-connections` 8192, idle timeout 20 s | `config/web.yml` |
| DB pool | Hikari 20, 2 s connection wait, 15 s statement timeout | `config/persistence.yml` |
| Passwords | bcrypt strength **12** at the time of the research; now 10 (F1) | `config/identity.yml` |
| Tokens | access 15 min, refresh 30 days (SHA-256, cheap) | `config/identity.yml` |
| SSE inbox | heartbeat 25 s, 5 streams per user, closes at token expiry (≤ 15 min) | `config/notification.yml` |
| Rate limits | per actor 1200/min; per IP 600/min (BFF calls carry the internal key and are exempt); auth 60/min | `config/rate-limit.yml` |
| Rate-limit store | `redis` by default in prod; `memory` is supported (one instance) | `application-prod.yml` |
| Events | `inmemory` (one process) or `kafka`; `postgres` is planned | `docs/architecture/backend.md` |
| Image JVM | `MaxRAMPercentage=75`, G1, `ExitOnOutOfMemoryError` | `build-logic/docker/backend.Dockerfile` |
| Web | Next.js on Cloudflare Workers through OpenNext; static assets served by Cloudflare | `trellis-web/wrangler.jsonc` |
| S3 / MinIO | used only by the setup job, not at runtime | `trellis-app/.../setup/S3*` |

## 3. Topology for this VPS

```mermaid
flowchart LR
  U[Browsers] -->|HTML, JS, CSS from the edge| CF[Cloudflare Worker: trellis-web BFF]
  CF -->|HTTPS /api + SSE| C[Caddy :443]
  subgraph VPS 2 vCPU / 2 GB
    C --> B[Backend JVM]
    B --> P[(PostgreSQL 17)]
  end
  B -. backups .-> R[(Off-box storage, e.g. Cloudflare R2)]
```

- **On the box:** Caddy (TLS), the backend and PostgreSQL. Nothing else.
- **Off the box:**
  - Kafka (needs about 1 GB on its own);
  - Redis (use the `memory` rate-limit store; one instance);
  - MinIO;
  - Keycloak;
  - the Grafana, Loki, Tempo and Prometheus stack;
  - the trellis-ai workers.
- **Events:** `TRELLIS_EVENTS_TRANSPORT=inmemory`. Caveat: Python consumers then get no events. That
  means the notification stats projection and the video transcript workers. See decision D1.

## 4. Memory budget (2 GB)

| Process | Setting | Expected RSS |
| --- | --- | --- |
| OS, Docker, sshd, Caddy | journald capped at 100 MB | 250–300 MB |
| PostgreSQL | `shared_buffers=256MB`, `max_connections=30`, `work_mem=4MB` | 350–500 MB |
| Backend | `-Xmx512m -XX:MaxMetaspaceSize=192m -XX:ReservedCodeCacheSize=64m`, container limit 900 MB | 700–850 MB |
| **Total** | | **1.3–1.65 GB** |
| Headroom | page cache for PostgreSQL | 350–700 MB |

Required:
- Do **not** run the image's `MaxRAMPercentage=75` under a 900 MB container limit. The heap would be about 675 MB, and non-heap memory then pushes the process past the limit, so it gets OOM-killed. Set an explicit `-Xmx`.
- Add 2 GB of swap with `vm.swappiness=10`, only as a safety net.
- Set a `mem_limit` on every container.

## 5. Load per scenario

Assumptions:
- one VPS vCPU does about 60–70% of the work of a dedicated modern core;
- an indexed API call costs 5–15 ms of CPU (JWT check, 1–3 queries, JSON), PostgreSQL included.

| Scenario | Requests | CPU | Verdict |
| --- | --- | --- | --- |
| 1000 online, mixed use (1 call / 15 s each) | ~70 rps | 0.4–1.0 core | OK |
| 500 start one exam within 60 s (list, start, paper) | ~25 rps average | < 0.5 core | OK |
| The same 500 within 10 s | ~150 rps peak | ~2 cores for ~10 s | Holds, with 1–3 s latency during the spike; the in-flight cap queues the rest |
| Autosave during the exam (every 20 s) | ~25 writes/s | < 0.3 core | OK |
| 500 submit within 30 s | ~17 rps | < 0.5 core | OK (objective grading is cheap) |
| **500 sign-ins within 1 min, bcrypt 12** | 500 hashes × ~300–400 ms | **150–200 core-seconds** | **Fails**: both cores are pegged for 75–100 s and every other request waits |
| 500 sign-ins within 1 min, bcrypt 10 | 500 × ~75–100 ms | 40–50 core-seconds | Holds (about 20–25 s of full load) |
| 1000 open SSE streams | heartbeats 40/s, reconnects ~1/s | negligible; ~50 MB of memory | OK |

**Network:**
- API traffic averages about 3 Mbps.
- An exam burst is about 12 Mbps for a few seconds (500 × 30 KB gzipped).
- 100 Mbps is plenty, as long as static files never come from the VPS. 500 × 500 KB of JS would take about 20 s on this link.

**Disk:** 50 GB is far more than the data needs. Cap the WAL and the logs; backups go off the box.

## 6. Cloudflare side (the web)

The **Workers Paid plan ($5/month) is required**:
- the free plan allows 10 ms of CPU per request, too little for Next.js server rendering;
- the free plan allows 100,000 requests per day, while 1000 active users make about 200,000 or more.
- The paid plan includes 10 million requests a month; 1000 users × 200 requests × 30 days is about 6 million.

SSE through the Worker:
- An HTTP Worker has no wall-time cap while the client stays connected, and waiting on `fetch` does not count as CPU.
- An idle stream is dropped after about 100 s. The 25 s heartbeat already covers that.

Sources:
- [Workers limits](https://developers.cloudflare.com/workers/platform/limits/)
- [Workers pricing](https://developers.cloudflare.com/workers/platform/pricing/)
- [Idle streams behind Cloudflare](https://levelup.gitconnected.com/the-125-second-silence-why-your-ai-stream-dies-behind-cloudflare-40f776d9e055)
- bcrypt timing: [PHP RFC bcrypt cost 2023](https://wiki.php.net/rfc/bcrypt_cost_2023), [MojoAuth](https://mojoauth.com/blog/password-hashing-performance-cpu-bottlenecks-high-traffic)

## 7. Findings to act on

| # | Finding | Proposal |
| --- | --- | --- |
| F1 | bcrypt 12 makes a class-wide sign-in burst take the whole box for over a minute | Strength 10 (OWASP minimum), plus a hashing concurrency cap of one core, so other requests keep running; existing hashes upgrade on the next sign-in |
| F2 | JVM `MaxRAMPercentage=75` will be OOM-killed under a 900 MB limit | Explicit `-Xmx512m` and metaspace/code cache caps in the VPS compose file |
| F3 | Hikari pool 20 on 2 cores, with PostgreSQL on the same box | `TRELLIS_DB_POOL_SIZE=10`, PostgreSQL `max_connections=30` |
| F4 | Auth limit is 60/min per IP; a school behind one NAT address signs in from one IP | Raise the auth limit per IP (e.g. 300/min) and keep the per-account limits; confirm `TRELLIS_CLIENT_IP_HEADER=CF-Connecting-IP` on the BFF |
| F5 | The prod rate-limit store defaults to Redis | `TRELLIS_RATE_LIMIT_STORE=memory` on a single instance |
| F6 | No backups exist | Nightly `pg_dump` to off-box storage (R2 has a free tier), 14 days kept, monthly restore test |
| F7 | Observability stack does not fit | Backend Prometheus endpoint scraped from outside, or a free hosted tier; alerts on CPU, RAM, disk, p95 and 5xx |

## 8. Decisions for the owner

- **D1. Events without Kafka.**
  - With `inmemory`, the trellis-ai workers (video transcripts) and the Python notification stats get no events.
  - Options:
    - (a) build the planned `postgres` transport, where workers read the outbox: no new server;
    - (b) a second small box for Kafka and the AI workers;
    - (c) a managed Kafka free tier.
  - Recommended: (a).
- **D2. Sign-in hash cost. Decided 2026-12-23: bcrypt 10** (F1).
- **D3. Plan for 1000.**
  - On paper, 1000 people in normal use fits this plan.
  - Two cases leave little margin: 500 people starting the same exam within a few seconds, and any growth (AI, observability).
  - Keep a 4 GB / 4 vCPU plan as the next step and move to it when the measured p95 or memory crosses the targets below.

## 9. How to measure (the rest of TL-221)

1. A `compose.vps.yml` with the topology in section 3 and the settings in sections 4 and 7.
2. Committed k6 scripts:
   - `mixed.js`: 1000 virtual users;
   - `exam-burst.js`: 500 students start within 10 s and within 60 s, autosave, submit;
   - `login-burst.js`: 500 sign-ins within 60 s;
   - `sse.js`: 1000 streams with a teacher posting to a class.
   - The exam scripts can only run once phases 4A and 5A exist.
3. Pass when:
   - reads p95 < 300 ms, writes p95 < 800 ms;
   - errors < 0.1%;
   - CPU < 80% sustained;
   - no OOM kill, no swap thrash.
4. Run k6 from a second machine, never from the VPS itself. Record the numbers here, replacing the estimates in section 5.

## 10. Everything in Docker containers (owner, 2026-12-23)

The owner wants every part to run as a Docker container on the VPS. Every container gets a
`mem_limit`, and the JVM and Node heaps are set explicitly below it.

| Container | Role | Limit | Typical RSS | CPU (normal / burst) |
| --- | --- | --- | --- | --- |
| `caddy` | TLS, gzip, static cache headers | 64 MB | 30 MB | ~0 |
| `postgres` | PostgreSQL 17, `shared_buffers=192MB`, `max_connections=30` | 640 MB | 400–500 MB | 0.1 / 0.5 |
| `backend` | `-Xmx512m`, metaspace 192 MB, code cache 64 MB | 900 MB | 700–800 MB | 0.4 / 2.0 |
| `web` | Next.js standalone, `NODE_OPTIONS=--max-old-space-size=384`; BFF, SSR and 1000 SSE streams | 512 MB | 250–400 MB | 0.3 / 1.0 |
| `backup` | nightly `pg_dump` to off-box storage | 64 MB | 15 MB | ~0 |
| `ai-video-transcript` | Python worker (httpx, confluent-kafka) | 192 MB | 100–150 MB | ~0 |
| `ai-notification-stats` | Python worker | 160 MB | 80–120 MB | ~0 |
| `kafka` (only if D1 = Kafka) | KRaft single node, `-Xmx256m` | 768 MB | 500–650 MB | 0.1 |
| `monitoring` (light) | node-exporter + Uptime Kuma, or Prometheus + Grafana | 128 MB / 512 MB | 80 MB / 350–450 MB | ~0 / 0.1 |
| OS, Docker daemon, sshd | — | — | 300 MB | — |

Totals:

| Set | Typical | Sum of limits | Fits on |
| --- | --- | --- | --- |
| A. Core only (caddy, postgres, backend, backup); web on Cloudflare | 1.45–1.65 GB | 1.7 GB + OS | **2 GB / 2 vCPU** (the pictured plan) |
| B. A + `web` in Docker | 1.7–2.05 GB | 2.2 GB + OS | Does not fit 2 GB safely; **4 GB / 2 vCPU** minimum, and the exam burst needs about 3 cores (backend 2 + web 1) |
| C. B + both AI workers + light monitoring, events through Postgres (D1 = a) | 1.95–2.4 GB | 2.75 GB + OS | **4 GB / 4 vCPU** |
| D. C + Kafka + Prometheus/Grafana | 2.8–3.3 GB | 3.9 GB + OS | 4 GB is too tight; **6–8 GB / 4 vCPU** |

Notes:
- **Static files.** With `web` in Docker, the JS and CSS come from the VPS. 500 cold loads of about 500 KB each are 250 MB, about 20 s on 100 Mbps. Put Cloudflare's free proxy (the orange-cloud DNS record) in front of the domain so `/_next/static/*` is cached at the edge. Everything still runs in containers on the VPS.
- **Disk.** Images for set D are about 3 GB; keeping two image versions for rollback makes about 6 GB. Prometheus for 15 days takes 1–2 GB. With the logs capped, everything fits easily in 50 GB.
- **Burst CPU.** In sets B to D the BFF adds about 3–5 ms of Node CPU to every API call. At an exam burst of 150 rps that is about 0.6 core on top of the backend's 2 cores, so 2 vCPU queues requests for several seconds.
- **Do not co-host on another project's small VPS.** A 4 GB host that already runs another stack near its limits has no room for Trellis, and its ports may clash with Trellis' actuator (8081).

## 11. The server actually provided (checked 2026-12-23)

A shared server was provided, much larger than the 2 GB plan studied above, with memory and CPU
well to spare. Its details are kept out of this repository.

Consequences:
- Set D (everything, Kafka and Prometheus/Grafana included) uses about 3–4 GB, so memory and CPU are no longer the limit.
- Because the server is shared, Trellis still gets a `mem_limit` and `cpus` on every container, so neither side can starve the other. The `cpus` limit also sets what the JVM reports as available processors, and with it the default hashing cap.
- Trellis gets its own compose project and network.
- Host ports bind to `127.0.0.1` only, on free ports. PostgreSQL and Kafka get no host port.
- Public traffic goes through the host's existing reverse proxy, not Caddy.
- Not measured yet: the real uplink bandwidth and disk speed.
