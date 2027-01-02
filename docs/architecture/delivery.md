# Delivery: local images and GitHub build verification

GitHub Actions builds and verifies this repository under
[ADR 0007](../adr/0007-github-build-verification.md). Contract packages are released from tags under
[ADR 0008](../adr/0008-publish-contract-packages.md). Production is deployed from GitHub with an approval
([Deploy from GitHub](#deploy-from-github)) or on the server ([Deploy tool](#deploy-tool)).

## GitHub Actions

[CI workflow](../../.github/workflows/ci.yml) runs on pushes to `main`
and manual dispatch. Pull requests are covered by the local gate, which runs before every merge; CI
on `main` is the after-merge check. A branch can also be selected when dispatching manually.

| Job | Verification and output |
| --- | --- |
| Backend build | JDK 21, Gradle wrapper validation, Spotless, compile, JUnit/ArchUnit, Testcontainers, API contract drift, JaCoCo, boot JAR, local container build |
| Contract packages | Pinned Python/TypeScript generators in check mode, frozen pnpm install, TypeScript compile, Python wheel/sdist build, committed-output drift |

Ubuntu 24.04 hosted runners provide a local Docker daemon. Tests create and clean up their own
containers; neither Docker-in-Docker nor a running shared Compose stack is needed.

Manual **Run workflow** offers boolean `run_tests`, default `true`. With `false`, Gradle uses
`build -x test -x checkApiContracts`: formatting, compilation, packaging and generated-client checks
still run, while JUnit, ArchUnit and the Docker-backed API export check are skipped. Runs on
`main` always run tests. A manual build without tests is not equivalent to a passing full run.

Reports are uploaded even after failure (unless cancelled), with seven-day retention. The JAR and
contract distributions are downloadable artifacts. Container images are built locally and discarded
with the runner. The one exception is `publish-image`: after a push to `main` has passed the other jobs it
pushes the production images to GHCR ([Deploy from GitHub](#deploy-from-github)). CI never deploys.

## Security and maintenance

Tools are installed from `mise.toml`; workflow YAML does not duplicate their versions.
Actions are pinned to full commit SHAs, with weekly Dependabot updates. Workflow tokens have only
`contents: read`, except the `publish` job of the contract release workflow, which declares its own
write permissions inside the protected `contracts-release` environment; checkout credentials are not persisted. No workflow uses `pull_request_target`. Gradle uses the basic GitHub cache provider, with writes restricted to the
default branch. Configuration-cache entries are not shared without an encryption key. No Build Scan
publication is enabled. Superseded runs on other branches are cancelled and every default-branch run can finish.

## Repository setup

1. In **Settings → Actions → General**, enable Actions and permit the pinned `actions/*`,
   `gradle/actions`, `jdx/mise-action`, `docker/*` and `crazy-max/ghaction-github-runtime` actions. Choose read-only workflow
   permissions. CI needs no repository secret.
2. Merge the workflow into the default branch to expose **Actions → CI → Run workflow**.
3. Run once with `run_tests=true`. Do not make CI jobs required checks in the branch ruleset: they do
   not run on pull requests. Require pull requests and prevent direct pushes as appropriate.
4. Review Dependabot action updates. Contract release settings: see below. Deployment settings:
   [Deploy from GitHub](#deploy-from-github).

## Contract releases

[Release workflow](../../.github/workflows/release-contracts.yml), decided in ADR 0008.

| Trigger | What runs |
| --- | --- |
| Push of a tag `contracts-vX.Y.Z` or `contracts-vX.Y.Z-rc.N` | `build`, then `publish` after approval |
| Manual **Run workflow** | `build` only: a dry run with version `0.0.0-dev.<run>`, packages kept as a 7-day artifact |

`build` has a read-only token. It checks that the tagged commit is on `main`, runs the generators in
check mode, stamps the version with `build-logic/scripts/contracts/version.sh`, fails unless the
stamped versions match the tag, packs the npm package, builds the wheel and sdist, fails unless the
wheel contains the event schemas, and writes `SHA256SUMS`.

`publish` runs in the environment `contracts-release` and declares its own permissions
(`contents: write`, `packages: write`, `id-token: write`, `attestations: write`); the repository
default token stays read-only. It attests every file with `actions/attest-build-provenance`,
publishes the npm tarball to GitHub Packages with `GITHUB_TOKEN` (dist-tag `next` for an rc), and
creates the GitHub Release with the wheel, sdist, tarball and `SHA256SUMS` (a pre-release for an rc).

### Owner setup (once, before the first tag)

1. Organization `trellis-lms` → Settings → Packages: allow public packages if creation is restricted.
2. `trellis-backend` → Settings → Environments → **New environment** `contracts-release`: add the
   owner as required reviewer; under deployment branches and tags allow only tags matching
   `contracts-v*`.
3. `trellis-backend` → Settings → Rules → Rulesets → **New tag ruleset** targeting `contracts-v*`:
   restrict creations, updates and deletions, with only the owner on the bypass list.
4. Push the first tag from `main`, for example `git tag contracts-v0.1.0-rc.1 && git push origin
   contracts-v0.1.0-rc.1`, then approve the `publish` job.
5. After the first publish: check that `@trellis-lms/contracts` is public and linked to
   `trellis-backend`, and grant `trellis-web` **read** in the package's **Manage Actions access**.

Verify a release:

```sh
gh release view contracts-v0.1.0-rc.1 --repo trellis-lms/trellis-backend
gh attestation verify trellis_contracts-0.1.0rc1-py3-none-any.whl --repo trellis-lms/trellis-backend
npm view @trellis-lms/contracts@0.1.0-rc.1 --registry https://npm.pkg.github.com   # needs a PAT
```

A broken release is not deleted: mark the GitHub Release with a warning and publish the next patch.

## Production on one server

`build-logic/deploy/` is the only source of what runs in production: `compose.prod.yml` (Caddy,
backend, PostgreSQL 17, Redis, Kafka, the trellis-ai workers, monitoring, backup, one-shot `setup` and
`worker-accounts`), `Caddyfile`, `alerts/`, `.env.example` (every setting), `smoke.sh`,
`build-workers.sh`, `backup/` and [`tool/`](#deploy-tool). The web app runs elsewhere, or beside the
backend on a [shared host](#shared-host). Encrypted backups go off the server ([Backups](#backups)).
`COMPOSE_FILE` in `.env` names the compose files.

Where the deploy tool runs, the running image tags are in `versions.env` beside `.env`, so every
`docker compose` command there names both files:

```sh
dc() { docker compose --env-file .env --env-file versions.env "$@"; }
```

Without the tool the tags go in `.env` and `dc` is plain `docker compose`. Each service carries the
label `trellis.part` (`edge`, `backend`, `web`, `ai`, `data`, `monitor`, `backup`): the deploy tool and
`build-workers.sh` read services and images from that, so a new worker is one service here (with
`trellis.build.extras` if it has its own image) plus its package in trellis-ai. Compose does not notice
an edit inside a mounted file (`alerts/`): restart that service after changing one. The deploy tool has
Caddy reload the `Caddyfile` itself.

- Redis is there because the `prod` profile refuses any other rate-limit store (ADR 0005).
- One backend instance. Events go through a single-node Kafka (KRaft, no replicas, internal network
  only). While the broker is down they wait in the database outbox and are sent when it is back.
- Only Caddy publishes ports: 80 and 443, or on a [shared host](#shared-host) 4100 on the loopback
  address. Management port 8081 stays inside the container, and Caddy drops `X-Internal-Key` and
  `X-User-Id` from outside.
- The `prod` profile stops at once and names every required setting that is missing, and refuses video
  study without Kafka.

### Outside the server

Set up by hand at the provider; nothing here creates them.

| Resource | Set in |
| --- | --- |
| DNS records (Cloudflare) for the API, web app and deploy tool | `TRELLIS_API_DOMAIN`, `TRELLIS_APP_ORIGIN`; `TRELLIS_DEPLOY_DOMAIN` (tool `.env`) |
| R2 media bucket, its CORS rule and a token for it | `TRELLIS_S3_*` |
| R2 backup bucket for the database, token, restic password | `TRELLIS_BACKUP_REPOSITORY`, `..._ACCESS_KEY`, `..._SECRET_KEY`, `..._PASSWORD` |
| R2 backup bucket for the pictures and a token for it | `TRELLIS_BACKUP_MEDIA_*` |
| Google OAuth client | `TRELLIS_GOOGLE_*` |
| Heartbeat checks for backup and alerting | `TRELLIS_BACKUP_HEARTBEAT_URL`, `TRELLIS_ALERT_HEARTBEAT_URL` |
| Caption and translation provider keys | admin screens |

Variables without a file named are in the server's `~/trellis/.env`.

Settings `.env.example` leaves out, with their defaults: `TRELLIS_BACKEND_IMAGE` (`trellis/backend`),
`TRELLIS_WEB_IMAGE` (`trellis/web`), `TRELLIS_DB_NAME` and `TRELLIS_DB_USER` (`trellis`),
`TRELLIS_DB_POOL_SIZE` (16), `TRELLIS_HTTP_PORT`/`TRELLIS_HTTPS_PORT` (80/443), `TRELLIS_EDGE_SUBNET`
and `..._GATEWAY` (172.31.250.0/24, .1), `TRELLIS_HOST_PROXY_CIDR`, `TRELLIS_LOCAL_API_PORT`/`..._WEB_PORT`
(4100/3100), `TRELLIS_WEB_CLIENT_IP_HEADER` (`x-real-ip`), `TRELLIS_SETUP_S3_BUCKET` (`false`),
`TRELLIS_SMOKE_WORKERS_OFF`, `TRELLIS_BACKUP_INTERVAL_SECONDS` (86400), `..._KEEP_DAILY` (7),
`..._KEEP_WEEKLY` (4), `..._MEDIA_KEEP_REMOVED_DAYS` (30), `TRELLIS_*_CPUS` (no limit). A secret is
`openssl rand -base64 32`; a database or backup password `openssl rand -hex 24`.

### Workers

| Worker | Consumes | Acts as role | Needs | Without it |
| --- | --- | --- | --- | --- |
| `video-transcript` | `video.transcript.requested` | `transcript-worker` | Caption source keys, entered in the admin screens (YouTube alone needs none, and often refuses a server) | Every new video stays pending |
| `video-translation` | `...translation.requested` | `transcript-worker` | An AI provider key, entered in the admin screens | Translation requests stay pending; with no key they answer that translation is not set up |
| `transcript-readings` | `...readings.requested` | `transcript-worker` | nothing | No furigana or pinyin |
| `embedding` | `review.word-saved`, `video.public.sort-requested`, `...availability-requested` | `word-topic-worker` and `video-sort-worker`, one per consumer | Apify key in the admin screens for availability; model download | Saved words have no topic; no video is ever listed in the public library |

`notification-stats` is a sample and is left out. One process runs one worker, so there are four:
`embedding` runs the `word-topics` and `video-public-sort` consumers around one copy of the model, and
their Kafka groups carry those names. `worker-accounts` creates the three service accounts (no
password) and hands their ids to the workers. They call `http://backend:8080` with `TRELLIS_INTERNAL_KEY`; caption provider keys are read
from the backend, never from the workers' environment. `embedding` downloads
`Qwen/Qwen3-Embedding-0.6B` (about 1.2 GB, from huggingface.co) once, into the volume `model-state`;
`video-transcript` downloads a punctuation model (about 235 MB) at the first automatic track without
punctuation. `embedding` is in the compose profile `models`; `COMPOSE_PROFILES=models`, the default,
runs it ([Server size](#server-size)).

### Server size

Memory measured on the rehearsal (arm64, almost no traffic). The `embedding` figures are those of one
of the two single-model workers it replaced and have not been measured again:

| Part | Idle | Peak seen |
| --- | --- | --- |
| Backend | 765 MiB | 772 MiB |
| Kafka | 410 MiB | 420 MiB |
| PostgreSQL, Redis, Caddy | 100 MiB | 100 MiB |
| `transcript-readings`, `video-translation` | 390 MiB | 450 MiB |
| `video-transcript` | 60 MiB | 550 MiB punctuating an automatic track; stays near 510 after |
| `embedding` | about 3 GiB | about 3.5 GiB while loading |

| Server | `COMPOSE_PROFILES` | Memory used | What is missing |
| --- | --- | --- | --- |
| 4 GB, the smallest | blank | about 2.4 GiB | No video reaches the public library; saved words have no topic |
| 8 GB or more | `models` (default) | about 5.5 GiB | nothing |

Monitoring (`prometheus`, `alertmanager` and three exporters) takes about 100 MiB of the figures above
at rest; its limits are 256, 96, 64, 64 and 64 MB.

A worker left out is named in `TRELLIS_SMOKE_WORKERS_OFF`, or `smoke.sh` fails. 2 GB is not enough for
video study. Images take about 6 GB of disk and the embedding model 1.1 GB.

### Tuning

Starting values, not yet measured under load. Sizes are set in `.env` only; the defaults in the compose
files suit 4 GB and 8 GB. A JVM heap and its container limit belong together: the deploy tool refuses a
deploy when heap plus what the process needs beside it (backend 512 MB, setup and Kafka 256 MB) exceeds
the limit.

| Setting | Default | Large (shared host, 62 GB) | Why |
| --- | --- | --- | --- |
| `TRELLIS_BACKEND_HEAP` / `..._MEMORY` | 640m / 1152m | 2g / 3072m | The rest of the limit is metaspace, threads, direct and native memory |
| `TRELLIS_DB_SHARED_BUFFERS` / `..._EFFECTIVE_CACHE_SIZE` / `..._MEMORY` | 256MB / 768MB / 640m | 1GB / 4GB / 3g | A quarter of what the database may count on |
| `TRELLIS_DB_POOL_SIZE` | 16 | 16 | Cores, not memory, decide it |
| `TRELLIS_KAFKA_HEAP` / `..._MEMORY` | 384m / 768m | 512m / 1024m | 60 partitions and a few events a second need little |
| `TRELLIS_MODEL_WORKER_MEMORY` | 4096m | 4096m | The model is loaded as 32-bit floats |

Every other limit is `TRELLIS_<SERVICE>_MEMORY` (see `.env.example`). `setup` runs while the backend is
stopped when there is a migration. Add 2 GB of swap.

| Setting | Value | Why |
| --- | --- | --- |
| GC | G1 | Shorter pauses than the serial GC the JVM would pick at this size. `ExitOnOutOfMemoryError` lets Docker restart |
| Virtual threads | on | Waiting requests cost no platform thread; `TRELLIS_WEB_MAX_IN_FLIGHT` (200) sheds the surplus with 503. Open streams do not count |
| Hikari wait | 2 s | A full pool fails fast |
| `max_connections` | 40 | Pool 16, the listen connection, `pg_dump`, `psql` and reserved slots |
| PostgreSQL | `work_mem` 4 MB, `maintenance_work_mem` 64 MB, `jit` off, `random_page_cost` 1.1 | SSD; short queries do not repay JIT |
| Kafka retention | 7 days or 32 MB a partition | About 2 GB of disk at the very most; the outbox is the record |
| Password hashing | default (1 at a time on 2 cores) | Keeps a core free; raise `TRELLIS_IDENTITY_PASSWORD_HASH_MAX_CONCURRENT` only after measuring a sign-in burst |
| Compression | Caddy, gzip or zstd | Not on the live stream or `/api/auth/*` |
| Request size | 8 MB in Caddy | The backend's largest body; pictures go straight to object storage |
| Streams and WebSocket | no write timeout; upstream keep-alive 15 s; `stream_close_delay` 5 m | SSE is flushed at once (heartbeat 25 s); keep-alive stays below Tomcat's 20 s |
| Shutdown | graceful 30 s, `stop_grace_period` 45 s | Running requests finish, streams are closed |
| Logs | JSON files, 5 of 10 MB each | Bounded disk. Caddy writes no access log: a WebSocket ticket is in a header |

Sign-in limits are per client address (`TRELLIS_RATE_LIMIT_HTTP_AUTH`, 60 a minute): a whole school
behind one address shares that.

### First deploy

1. Server: see [Server size](#server-size); Docker with Compose 2.24+, 2 GB swap, firewall open on 22, 80, 443 (TCP) and 443 (UDP).
   Point the DNS record of the API host name at it.
2. On the build machine (compile there, not on the server), with a checkout of `trellis-ai` beside this repository:

   ```sh
   TAG=$(git rev-parse --short HEAD)
   ./gradlew :trellis-app:bootJar
   docker build --platform linux/amd64 -f build-logic/docker/backend.Dockerfile -t trellis/backend:$TAG .
   AI_TAG=$(git -C ../trellis-ai rev-parse --short HEAD)
   build-logic/deploy/build-workers.sh ../trellis-ai $AI_TAG
   docker save trellis/backend:$TAG trellis/worker-{video-transcript,transcript-readings,embedding}:$AI_TAG \
     | gzip | ssh server 'gunzip | docker load'
   ```

3. Copy `build-logic/deploy/` to the server, copy `.env.example` to `.env`, `chmod 600 .env`, fill it,
   set `TRELLIS_VERSION=$TAG` and `TRELLIS_AI_VERSION=$AI_TAG`. Store the encryption keys and peppers outside the server.
4. Object storage: create the bucket and its CORS rule for the web origin (`PUT`, `GET`), or set
   `TRELLIS_SETUP_S3_BUCKET=true` for one run with a token allowed to.
5. `docker build -t trellis/backup:$TAG build-logic/deploy/backup` (save and load it like the others),
   then `dc up -d --wait`, `dc exec backup trellis-backup init` once,
   `dc exec backup trellis-backup run`, then `./smoke.sh`.
6. First accounts: before step 5, set `TRELLIS_FIRST_ADMIN_EMAIL` and `TRELLIS_FIRST_ADMIN_PASSWORD`
   in `.env` (and, if wanted, the `TEACHER` and `STUDENT` pairs). The `setup` job creates the missing
   accounts and logs each address with its outcome (`dc logs setup`). The administrator
   gets `platform-admin` and `notification-admin`, the teacher `instructor`, the student nothing
   beyond what sign-up gives. Each password is temporary: the first sign-in asks for a new one.
   Then sign in as the administrator, set up the mail server under Admin > Email and send a test,
   turn Google sign-in on, and enter the caption provider keys.
   People who sign up can start teaching by themselves; switch that off beside the sign-in methods
   if only an administrator should give the `instructor` role.
   Later grants go through the admin screens.
7. Set the `TRELLIS_ALERT_*` values before step 5 and go through the
   [go-live list](../guide/operations.md#go-live) before inviting anybody.

The web app, at run time: `TRELLIS_BACKEND_URL=https://<api host>` and
`TRELLIS_CLIENT_IP_HEADER=cf-connecting-ip`. At **build** time, since they are written into its content
security policy: `TRELLIS_LIVE_ORIGINS=wss://<api host>` and `TRELLIS_MEDIA_ORIGINS=<origin of the
object storage the browser uploads to and reads from>`. Changing either means building the web app
again. `TRELLIS_WEB_PROXY_CIDRS` lists the ranges it calls from; `0.0.0.0/0` does not work.

### Deploy tool

On a server with Trellis Deploy (`tool/`: a web UI in front of `tool/scripts/`), a deploy builds on the
server and installs the stack files of exactly one backend commit into `~/trellis`: the new one for a
backend deploy or rollback, the running one (`TRELLIS_VERSION`) for AI workers and web. It then runs
`up -d --wait` for the whole stack, prints the recreated containers, and goes back by itself (files and
version) if the stack does not come up. Server-specific values live only in `~/trellis/.env` and
`~/trellis-deploy/.env` (`tool/.env.example`: the tool's settings and the web build arguments). The
tool's nginx site is `nginx/trellis-deploy.conf.example`.

**Install or update**, on the server, from a commit on `origin`:

```sh
git -C ~/trellis-deploy/repos/trellis-backend fetch
git -C ~/trellis-deploy/repos/trellis-backend switch --detach <commit>
~/trellis-deploy/repos/trellis-backend/build-logic/deploy/tool/install.sh --dry-run
~/trellis-deploy/repos/trellis-backend/build-logic/deploy/tool/install.sh
```

It records the commit in `~/trellis-deploy/state/deploy-commit`, deploys no version, and changes the env
files only once: the three version keys move from `~/trellis/.env` to `versions.env` (copy kept in
`state/env.before-versions`), and `~/trellis-deploy/build.env` is appended to the tool's `.env`.
Do not run it while a build runs.

- The tool's UI is not part of this repository (private source). `--ui-src <dir>` builds the image from
  an assembled source directory; without it the existing image stays.
- A first install also needs `TRELLIS_DEPLOY_ADMIN_PIN_HASH`, made where the PIN is kept, in the format
  `scrypt$<salt>$<hash>` of the tool.

**First switch to this layout** (a server still running the hand-copied stack): run the installer, then
deploy the backend at the installed commit. Until that deploy, AI and web deploys refuse. The switch
recreates every container once (they gain labels), so expect a short outage.

**Accepted dead letters.** `kafka.sh dlq-ack "<why>"` records the current end of each dead-letter topic in
`state/dlq-ack.json`; `smoke.sh` then warns about those and fails only on newer ones.

### Deploy from GitHub

CI on `main` of each repository pushes `ghcr.io/trellis-lms/trellis-<name>:<full commit SHA>`
(`backend`, `backup`, `web`, `worker-<name>`), built from the same Dockerfiles and arguments the server
uses. **Actions → Deploy → Run workflow** in `trellis-backend` takes the part and that SHA, waits for the
reviewer of the environment `production`, and sends `deploy <part> <sha>` over SSH. The key can run
nothing but `tool/scripts/remote.sh`, which pulls the images, tags them `trellis/<name>:<short SHA>` and
runs the deploy script of the part without its build: same lock, checks, backup, switch, `smoke.sh` and
way back. The tool and the workflow can be used in turn.

- The server keeps the images of the last 3 deployed versions of each part.
- **Rollback** is the same workflow with an older SHA. A backend rollback does not undo migrations
  ([Rollback](#rollback)).
- A SHA without an image cannot be deployed: re-run its CI run. Pushes in quick succession can leave a
  commit unpublished.
- **Without GitHub**, over your own SSH login: `~/trellis-deploy/scripts/remote.sh deploy <part> <sha>`
  (it still needs the images, on the server or on GHCR), or the deploy tool, which builds.
- The repository is public, so are the run logs. A deploy started this way keeps the logs of `setup` and
  the backend on the server, in `~/trellis-deploy/state/last-setup.log` and `last-backend.log`.
- `remote.sh` and the other scripts change only when `install.sh` runs; a deploy does not update them.

**Owner setup, once**, in this order:

1. `trellis-web` → Settings → Environments → `production-build`, deployment branches `main` only, no
   reviewer, **variables** `TRELLIS_RELEASE_BUILD`, `TRELLIS_LIVE_ORIGINS`, `TRELLIS_MEDIA_ORIGINS`,
   `TRELLIS_PUBLIC_ORIGIN`, `NEXT_PUBLIC_OPERATOR_NAME`, `NEXT_PUBLIC_CONTACT_EMAIL`: the values of the
   server's `~/trellis-deploy/.env`, without the quotes. A changed value needs a new CI run of `main`.
2. Merge `trellis-backend` first (the CI of `trellis-ai` uses its `build-workers.sh`), then the others.
3. After the first publish: organization → Packages → each `trellis-*` container → **public**. The
   workflow and the server read them without a login.
4. On the server, [install or update](#deploy-tool) from a commit with `remote.sh`.
5. Make a key pair for this only, on your own machine: `ssh-keygen -t ed25519 -N '' -C github-deploy -f deploy-key`.
   Add the line `install.sh` printed, with the content of `deploy-key.pub`, to the server's
   `~/.ssh/authorized_keys`:
   `restrict,command="/home/<user>/trellis-deploy/scripts/remote.sh" ssh-ed25519 AAAA... github-deploy`.
6. `trellis-backend` → Settings → Environments → `production`, **before the first run** (GitHub would
   create it unprotected): required reviewer, deployment branches `main` only, and

   | Name | Kind | Value |
   | --- | --- | --- |
   | `TRELLIS_DEPLOY_SSH_KEY` | secret | content of `deploy-key`; then delete both key files |
   | `TRELLIS_DEPLOY_HOST` | secret | the server's address |
   | `TRELLIS_DEPLOY_USER` | variable | the SSH user of the deploy tool |
   | `TRELLIS_DEPLOY_PORT` | variable | only when not 22 |
   | `TRELLIS_DEPLOY_KNOWN_HOSTS` | variable | `ssh-keyscan -t ed25519 <host>` (with `-p <port>`), after comparing its fingerprint with the server's |

### Shared host

For a host that already runs other applications behind its own nginx (ports 80 and 443, certbot).
`compose.shared-host.yml` changes what is published and who terminates TLS; the `Caddyfile` and every
other service are the same. Nothing needs root except nginx and certbot.

| Published | Service | For |
| --- | --- | --- |
| `127.0.0.1:4100` | Caddy, plain HTTP | nginx, API host name |
| `127.0.0.1:3100` | Caddy, plain HTTP, in front of the web app (profile `web`) | nginx, app host name (`www.` of it redirects there) |

Not published, inside Docker only: backend 8080 and management 8081, PostgreSQL 5432, Redis 6379,
Kafka 29092/29093, Caddy admin 2019, Prometheus 9090, Alertmanager 9093, the exporters (9100, 9115,
9308). Outgoing only: SMTP, object and backup storage, providers, heartbeat.

**Web switch without downtime.** The web app is two services, `web-blue` and `web-green`, of which one
runs (`versions.env`: `TRELLIS_WEB_BLUE`, `TRELLIS_WEB_GREEN`). Caddy publishes the web port and sends
requests to whichever answers `/api/health` ([sites/web.caddy](../../build-logic/deploy/sites/web.caddy)). A
deploy or rollback starts the idle colour with the new tag, waits until it is healthy, then stops the old
one, which answers 503 to Caddy's health check (and only to it) for 5 s, finishes its open requests and exits (30 s at most). A copy that
never becomes healthy is removed and the old one keeps serving. The host needs the web memory limit free
for the second copy. Open pages keep working except for scripts of the old version they had not loaded
yet. Not covered: a backend deploy, and a change to Caddy's service definition, which recreates Caddy.
`roll` in [lib.sh](../../build-logic/deploy/tool/scripts/lib.sh) works for any such pair behind Caddy.

A stack that still has the single `web` service is moved over by the next backend deploy: the new copy
starts first, then there are a few seconds without the web app while the port passes to Caddy. Run
`tool/install.sh` with the same commit before it, so the tool has the new scripts.

**Client address.** nginx appends the address it sees to `X-Forwarded-For`. Caddy believes that header
from the gateway of the edge network (where nginx arrives from) and from `TRELLIS_WEB_PROXY_CIDRS`
only, reading from the right, so an address a client wrote itself is never used. The web app in this
stack calls the backend directly and sends the address nginx put in `X-Real-IP`; the backend believes
the edge network. A process of the host that can open `127.0.0.1:4100` or `:3100`, including another
application's container on the host network, can name any client address: on a shared host the
per-address limits protect against the internet, not against the neighbours.

**Sizes.** The large sizes above and these CPU limits suit 32 CPUs and 62 GB: `TRELLIS_BACKEND_CPUS=4`,
`..._DB_CPUS=2.25`, `..._KAFKA_CPUS=1`, `..._WEB_CPUS=1.5`, `..._MODEL_WORKER_CPUS=1.5`,
`..._TRANSCRIPT_WORKER_CPUS=1`, `..._TRANSLATION_WORKER_CPUS=0.25`, `..._READINGS_WORKER_CPUS=0.5`,
`..._CADDY_CPUS=0.5`, `..._REDIS_CPUS=0.25`, `..._MONITOR_CPUS=0.15`, `..._BACKUP_CPUS=1`,
`TRELLIS_WORKER_THREADS=2`. CPU limits that add up to at most half the CPUs, and memory limits of about 19 GB in all. The disk and memory alerts
measure the whole host, so a neighbour can fire them.

**First start.** After [First deploy](#first-deploy) steps 2 and 3, with these differences:

1. Look for collisions first. Both ports must be free and the subnet unused; otherwise set
   `TRELLIS_LOCAL_*_PORT`, or `TRELLIS_EDGE_SUBNET` with `TRELLIS_EDGE_GATEWAY`.

   ```sh
   ss -ltn | grep -E ':(4100|3100)\b'
   docker network ls -q | xargs docker network inspect -f '{{.Name}} {{range .IPAM.Config}}{{.Subnet}} {{end}}'
   ```

2. For the web app, build its image on the build machine in a `trellis-web` checkout. The origins and
   operator settings are fixed at build time (its `docs/guide/release-features.md`):

   ```sh
   WEB_TAG=$(git rev-parse --short HEAD)
   docker build --platform linux/amd64 -t trellis/web:$WEB_TAG \
     --build-arg TRELLIS_RELEASE_BUILD=true \
     --build-arg TRELLIS_LIVE_ORIGINS=wss://api.example.test \
     --build-arg TRELLIS_MEDIA_ORIGINS=https://storage.example.test \
     --build-arg NEXT_PUBLIC_OPERATOR_NAME="<who runs it>" \
     --build-arg NEXT_PUBLIC_CONTACT_EMAIL=<address people write to> .
   docker save trellis/web:$WEB_TAG | gzip | ssh server 'gunzip | docker load'
   ```

3. In `.env` set `COMPOSE_FILE=compose.prod.yml:compose.shared-host.yml`, `COMPOSE_PROFILES=models,web`, `TRELLIS_WEB_VERSION=$WEB_TAG` and `TRELLIS_SESSION_SECRET`. `TRELLIS_ACME_EMAIL` and
   `TRELLIS_WEB_PROXY_CIDRS` stay blank.
4. Certificate and nginx, as root. Point the app name, `www.` of it and the API name at the host, then
   get one certificate for the three, before enabling the file made from `nginx/trellis.conf.example`,
   and run `nginx -t` before every reload:

   ```sh
   sudo certbot certonly --nginx --cert-name trellis --deploy-hook "systemctl reload nginx" \
     -d app.example.test -d www.app.example.test -d api.example.test
   ```

   The hook makes nginx read a renewed certificate. nginx redirects `http://` to `https://` and `www.`
   to the bare name, keeping path and query.
5. `dc up -d --wait`, the backup commands of step 5 above, then `./smoke.sh`.
6. Check the client address once: send 61 sign-ins with a wrong password from one network (the last
   answers 429), then one from another network, which must answer 401. A 429 there means Caddy does
   not see nginx at `TRELLIS_EDGE_GATEWAY`; set `TRELLIS_HOST_PROXY_CIDR` to the address it arrives
   from.

A web app hosted elsewhere (Cloudflare) needs no profile `web`: set `TRELLIS_WEB_PROXY_CIDRS` as for a
server of its own and leave the app server out of the nginx file.

### What to watch

`prometheus` reads the backend's management port (`http://backend:8081/actuator/prometheus`), the
host, the broker's consumer groups, the backup and both public and internal addresses;
`alertmanager` sends what [the rules](../../build-logic/deploy/alerts/rules.yml) find to your webhook
or email, and an always-firing watchdog to a dead man's switch. Neither publishes a port; data is kept
7 days or 512 MB. A standard Prometheus and Alertmanager was chosen over a script of our own: they
already do thresholds over time, grouping, repeats and resolution, and their rules are tested in CI
(`build-logic/scripts/ci/alerts.sh`). What each alert means and what to do:
[operations](../guide/operations.md).

Not covered: a restart loop of Caddy or of the monitoring itself is seen only when a probe fails.

### Upgrade

Short downtime, about one minute; a web deploy has [none](#shared-host) on a shared host. From GitHub or with the deploy tool: deploy the backend, then AI workers and web; it
dumps, installs the commit's files, stops the backend when there is a migration, and runs `smoke.sh`.
By hand: load the new images, copy that commit's `build-logic/deploy/`, set the versions, then

```sh
dc exec -T postgres pg_dump -U trellis -Fc trellis > before-upgrade.dump
dc stop backend
dc up -d --wait   # runs the migrations, then starts the backend
./smoke.sh
```

The old backend is stopped first so it never serves a schema it was not built for.

### Rollback

From GitHub, deploy the older SHA. With the deploy tool, `Rollback - <part>` (or `rollback.sh <part> [tag]`); a backend rollback also
installs that commit's stack files, unless the commit predates the part labels. By hand, set the old versions
(with that commit's files) and repeat `stop backend` and `up -d --wait`.

- No migration ran: nothing else to do.
- A migration only added things: the old image still starts (it ignores extra changelog rows and
  validates only what it maps). Its `setup` job does not undo anything.
- A migration renamed, removed or changed a column: the old image fails validation. Either fix forward,
  or stop the backend, recreate the database from `before-upgrade.dump`
  (`dropdb`, `createdb`, `pg_restore --no-owner`) and start the old image. Writes made since are lost.

`smoke.sh` reports more applied than shipped changesets after an image rollback; that is expected.

### Backups

| What | How | Loss at most |
| --- | --- | --- |
| Database (accounts, classes, papers, grades, cards, audit) | `pg_dump` into a restic repository: encrypted, checksummed, read back through `pg_restore` after every run, 7 daily and 4 weekly kept | 24 hours of writes |
| Pictures | Copy of the media bucket in a second bucket; a picture deleted or replaced is kept 30 more days under `removed/<day>` | 24 hours of uploads |
| Kafka, Redis, model and worker volumes | not backed up | see below |
| `.env`: keys, peppers, passwords | never in the backup; the owner keeps a copy in a password manager | - |

restic was chosen over WAL archiving (pgBackRest, WAL-G): one tool does encryption, checksums,
retention and S3, and a restore is one command. An hourly backup
(`TRELLIS_BACKUP_INTERVAL_SECONDS=3600`) cuts the loss to an hour for a little more storage and
processor time; minutes would need WAL archiving.

Without `TRELLIS_ASSESSMENT_ANSWER_KEYS`, `TRELLIS_PROVIDER_KEY_ENCRYPTION_KEYS`,
`TRELLIS_IDENTITY_MAIL_ENCRYPTION_KEY`, `TRELLIS_ASSESSMENT_DEVICE_PEPPER` and
`TRELLIS_BACKUP_PASSWORD` a backup cannot be used in full (the last: not at all).

A failed run calls the heartbeat URL with `/fail`; a run that never happens sends nothing, so the
receiving service must alert on silence. `smoke.sh` shows the age of the last good backup.
`trellis-backup list` shows the snapshots, `trellis-backup check` reads all of them back.

Whoever holds the server's `.env` can delete both buckets and the backups: give
the backup buckets a retention lock at the provider if it offers one (not checked for R2).

### Restore

On a new server: the images, this directory and the saved `.env`, then

```sh
dc up -d --wait postgres
dc run --rm --build backup restore   # or: restore <snapshot id>
dc up -d --wait
./smoke.sh
rclone copy <copy>/current <media bucket>                            # only if the pictures are gone too
```

`restore` refuses a database that has anything in it, and either loads everything or nothing. A wrong
password, a damaged or a missing file in the storage stops it with an error before anything is loaded.
Rehearsed on a small database (99 tables, under 1 MB of dump): backup 5 s, restore 2 s, empty server
to running stack 85 s, same row counts, the graded paper and its answer keys readable. Then:

- Replay the personal-data register ([personal data](../guide/personal-data.md)): a restore brings
  erased people back. Do it before announcing that the service is back.
- A transcript, translation or reading that was waiting for a worker at the time of the backup may
  stay pending, since its event is already marked sent: the learner asks again.
- Sessions, mail and saved work newer than the backup are gone.

### Rotating a secret

Edit `.env`, then `dc up -d --wait`.

| Secret | What else |
| --- | --- |
| `TRELLIS_DB_PASSWORD` | First `ALTER ROLE trellis PASSWORD '...'` in `psql`, then edit `.env` |
| Answer keys, provider keys | Add `v2:<key>`, set the active id to `v2`, keep `v1` listed: stored values still need it |
| `TRELLIS_INTERNAL_KEY` | Nothing: backend and workers restart together |
| `TRELLIS_IDENTITY_MAIL_ENCRYPTION_KEY` | One key only: change when no mail is waiting to be sent |
| `TRELLIS_ASSESSMENT_DEVICE_PEPPER` | Only with no timed exam running: their browsers become unknown |
| `TRELLIS_CURSOR_SECRET` | Lists being paged restart from the first page |
| `TRELLIS_RATE_LIMIT_KEY_SECRET` | Quotas start again |
| SMTP | Create the new password at the provider, save it under Admin > Email, send a test, revoke the old one |
| S3, Google | Create the new credential at the provider, deploy, then revoke the old one |

### Load scenarios

Run against a rehearsal of this compose file (project name ending `-rehearsal`), never a server with
real data: `python3 build-logic/scripts/load/http_load.py --help` (browse, exam burst, sign-in burst,
open streams) and `build-logic/scripts/load/live_challenge.py`.

## Local image

`trellis-app` is the only executable artifact. Its platform dependency is `:trellis-platform`,
which includes persistence, events/Kafka and the servlet edge (ADR 0014). There are no
separate platform event or HTTP JARs. Setup still uses `SPRING_MAIN_WEB_APPLICATION_TYPE=none`;
servlet-only auto-configurations remain conditional, even though their libraries are on the classpath.
CI report/JAR globs and the Dockerfile already discover modules without naming their old paths.

`build-logic/docker/backend.Dockerfile` packages the boot JAR rather than recompiling Java.
The image uses a non-root user, a pinned JRE base and a management-port readiness probe.

```sh
./gradlew build jacocoTestReport
docker build -f build-logic/docker/backend.Dockerfile -t trellis/backend:local .
build-logic/scripts/ci/smoke.sh
```

The smoke script requires the local Compose stack to be running and is not part of CI.

## Local stack: compose profiles and ports

| Profile | Services | Use |
| --- | --- | --- |
| `minimal` | postgres | apps on the host (`./gradlew :trellis-app:bootRun`, `pnpm dev`, `uv run`) |
| `app` | + setup, backend, worker, web | test the images; events use the in-memory transport |
| `full` | + kafka, redis, minio, keycloak, otel-collector, tempo, loki, prometheus, grafana (+ probe-tools) | local demo and smoke |
| `debug` | full infra + setup + web + `backend-debug` (bind-mounted jar, JDWP) + `worker-debug` (debugpy) | attach a debugger to containers |

Start order: infrastructure healthchecks → `setup` (one-shot: Liquibase update, Kafka topics, S3 bucket,
then exit 0) → apps (`depends_on: setup: service_completed_successfully`). Dependencies on services of
another profile use `required: false` (verified: with profile `app`, a `required: false` dependency
on a `full`-only service is skipped). Needs Docker Compose 2.24+.

Every infra service has a real healthcheck. The distroless images (otel-collector, tempo, loki) have no
shell, so the one-shot `probe-tools` service copies a static busybox into a volume they mount read-only
and their healthchecks run `/probe/busybox wget …`.

### Port map (slot 0; slot N adds N×1000)

All host ports bind to `127.0.0.1` (`TRELLIS_BIND`). The Trellis range was chosen to
avoid the standard ports other projects on the same machine use.

| Service | Container port | Host port | Variable |
| --- | --- | --- | --- |
| postgres | 5432 | 15432 | `TRELLIS_PG_PORT` |
| web | 3000 | 13000 | `TRELLIS_WEB_PORT` |
| backend API | 8080 | 18080 | `TRELLIS_BACKEND_PORT` |
| backend actuator | 8081 | 18081 | `TRELLIS_BACKEND_MGMT_PORT` |
| kafka (EXTERNAL) | 9092 | 19092 | `TRELLIS_KAFKA_PORT` (containers use `kafka:29092`) |
| redis | 6379 | 16379 | `TRELLIS_REDIS_PORT` |
| minio S3 / console | 9000 / 9001 | 19000 / 19001 | `TRELLIS_MINIO_PORT`, `TRELLIS_MINIO_CONSOLE_PORT` |
| keycloak | 8080 | 18180 | `TRELLIS_KEYCLOAK_PORT` |
| otel-collector OTLP gRPC / HTTP | 4317 / 4318 | 14317 / 14318 | `TRELLIS_OTLP_GRPC_PORT`, `TRELLIS_OTLP_HTTP_PORT` |
| prometheus | 9090 | 19090 | `TRELLIS_PROMETHEUS_PORT` |
| grafana | 3000 | 13300 | `TRELLIS_GRAFANA_PORT` |
| tempo | 3200 | 13200 | `TRELLIS_TEMPO_PORT` |
| loki | 3100 | 13100 | `TRELLIS_LOKI_PORT` |
| backend-debug JDWP | 5005 | 15005 | `TRELLIS_BACKEND_DEBUG_PORT` |
| worker-debug debugpy | 5678 | 15678 | `TRELLIS_WORKER_DEBUG_PORT` |

Slots 0–4 use host ports 13000–23092 with no overlap between slots (checked by computing all 85).

### Environment layering

Two separate things:

1. **Compose interpolation** (`${VAR:-default}` in `compose.yml`: images, tags, ports, dev passwords):
   defaults in `compose.yml` → `build-logic/docker/.env` (copy of `build-logic/docker/.env.example`, gitignored) → shell
   environment (what `trellis-dev.sh` and CI export; wins).
2. **Container environment:** `build-logic/docker/env/common.env` → `build-logic/docker/env/<service>.env` (`backend`, `setup`,
   `worker`, `web`; committed, non-secret) → `build-logic/docker/env/.env.local` (gitignored, optional) → the
   `environment:` block in `compose.yml` (values that depend on interpolation, e.g. passwords).

Images and versions are variables: `TRELLIS_REGISTRY` (default `trellis`), `TRELLIS_VERSION` (default
`local`), and per service `TRELLIS_{BACKEND,WORKER,WEB}_IMAGE` / `_VERSION`, so a released backend can
run with a local web. Infra images: `TRELLIS_{POSTGRES,KAFKA,REDIS,MINIO,KEYCLOAK,OTEL_COLLECTOR,TEMPO,
LOKI,PROMETHEUS,GRAFANA,BUSYBOX}_IMAGE`.

MinIO: upstream stopped publishing images in 2025; the stack uses `pgsty/minio` (community build of
the same server, same env vars and API). Replace the image variable if your organisation mirrors another.

### Dev helper

```bash
build-logic/scripts/dev/trellis-dev.sh up --profile full     # rebuilds app images, up -d --wait, prints the port map (--no-build reuses images)
build-logic/scripts/dev/trellis-dev.sh status                # containers + health of this slot
build-logic/scripts/dev/trellis-dev.sh logs backend -f
build-logic/scripts/dev/trellis-dev.sh rebuild backend-debug # after ./gradlew :trellis-app:bootJar
build-logic/scripts/dev/trellis-dev.sh ports                 # port map of this slot
build-logic/scripts/dev/trellis-dev.sh down                  # keep volumes
build-logic/scripts/dev/trellis-dev.sh reset                 # down -v for this slot's project only, asks first
```

**Worktree slots.** The main checkout is slot 0 (project `trellis`). A linked git worktree gets the
lowest free slot 1–4 on first use (project `trellis-s<N>`, ports +N×1000), remembered in
`<worktree git dir>/trellis-dev-slot`, so it is never committed. `--slot N` or `TRELLIS_SLOT=N`
overrides. `up --profile full|debug` also sets `TRELLIS_EVENTS_TRANSPORT=kafka` and asks `setup` to
create topics and the bucket. Ports exported by the helper win over `build-logic/docker/.env`.

## 4. Pipeline

## References

- [GitHub secure use](https://docs.github.com/en/actions/reference/security/secure-use)
- [Gradle on GitHub Actions](https://docs.gradle.org/current/userguide/github-actions.html)
