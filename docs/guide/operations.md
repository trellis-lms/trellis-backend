# Operating production

One person runs this. Alerts arrive by webhook or email and each links to its entry below. How the
server is built, deployed, upgraded and backed up is in [delivery](../architecture/delivery.md);
requests for a copy or deletion of personal data are in [personal data](personal-data.md).

Commands run on the server, in the directory that holds `compose.prod.yml` and `.env` (which names the
compose files in `COMPOSE_FILE`; the deploy tool keeps the running tags in `versions.env`):

```sh
dc() { docker compose --env-file .env --env-file versions.env "$@"; }
sql() { dc exec -T postgres psql -U trellis -d trellis -c "$1" </dev/null; }
dc ps                               # what runs and whether it is healthy
dc logs --since 15m backend         # one JSON line per event
./smoke.sh                          # every check at once
```

**Following one request.** Every response carries `X-Correlation-Id`, and the web app shows it on a
server error. The same id is in the backend's logs, in the events it causes and in the logs of the
workers that handle them: `dc logs --since 24h backend worker-video-transcript | grep <id>`.

**Admin API.** Some steps need a signed-in administrator:

```sh
API=https://<api host>
TOKEN=$(curl -s $API/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"<you>","password":"<password>"}' | sed -n 's/.*"accessToken":"\([^"]*\)".*/\1/p')
```

## Alerts

`page` means now, `ticket` means today. Silence means nothing only while the heartbeat service still
receives the watchdog. Prometheus and Alertmanager publish no port; to see what is firing:

```sh
dc exec -T prometheus wget -qO- http://127.0.0.1:9090/api/v1/alerts
```

### Backend not ready

Nobody can use the application. `dc ps`, `dc logs --since 15m backend`. A refused setting is named at
start-up. Database or disk trouble shows in the other alerts. `dc up -d --wait` restarts what stopped.

### Public address failing

The server is up but people cannot reach it: DNS, the certificate, Caddy or the firewall.
`dc logs caddy`, then `curl -v $API/api/app-config` from another machine. On a
[shared host](../architecture/delivery.md#shared-host) also try `curl -v http://127.0.0.1:4100/api/app-config`
on it: an answer there puts the fault in nginx, DNS or the certificate (`sudo nginx -t`,
`systemctl status nginx`; the Trellis servers write no access log and only fatal errors).

### Server errors

Pages show errors. Find the failing path and its id: `dc logs --since 15m backend | grep '"http_status":5'`.
If it started with a release, [roll back](#upgrade-and-rollback).

### Slow requests

Pages hang. Look at [database pool exhausted](#database-pool-exhausted), `docker stats --no-stream`
and, for one slow path, `duration_ms` in the backend log.

### Review scheduling errors

Review answers are refused and the queue does not move. `dc logs backend | grep -i schedul`. Roll back
if a release caused it; otherwise see [stuck review queue](#stuck-review-queue).

### Scheduled job failing

A background job fails on every run (the alert names it): notices, clean-up or exam closing is not
happening. `dc logs --since 1h backend | grep -i <job>`.

### Hand-in failed

A paper whose time ran out could not be handed in. `dc logs backend | grep -i 'hand-in'` names the
attempt. The job tries again; if it keeps failing, keep the log line and fix before the round's
results are released. Answers already saved are kept.

### Rate limit store down

Sign-in and other limited requests answer 503. `dc logs redis`, `dc up -d --wait redis`.

### Database pool exhausted

Requests fail or wait for a connection.
`sql "select pid, state, now()-query_start, left(query,80) from pg_stat_activity where datname='trellis' order by 3 desc nulls last limit 10"`.
`sql "select pg_terminate_backend(<pid>)"` ends one that is stuck; a restart of the backend frees all.

### Backend restarting

Work in progress is lost each time. `dc logs --since 30m backend`, and
[memory](#process-killed-for-memory).

### Account mail failed

Somebody did not get a verification or reset mail. `dc logs backend | grep -i mail`. Check the SMTP
account at the provider (quota, password, sender), then send a test mail under Admin > Email, which
names what fails: cannot connect, certificate, sign-in or sender refused. The person asks for the mail
again.

### Account mail waiting

Mail has waited ten minutes: the mail server refuses or cannot be reached. Same checks as above;
waiting mail is sent by itself once it can be, until its token expires.

### Outbox event refused

The broker refused an event for good, so one notice, transcript or translation never happens.
`sql "select id, event_type, left(last_error,200) from outbox_event where status='FAILED'"`. Fix the
cause, then `sql "update outbox_event set status='NEW', attempts=0, next_attempt_at=now() where status='FAILED'"`.

### Outbox stuck

Events are not leaving. Normally [the broker](#broker-down); otherwise `dc logs backend | grep -i outbox`.

### Broker down

Notifications, transcripts and translations wait in the database and are sent when it is back.
`dc logs --since 30m kafka`, `dc up -d --wait kafka`. A full disk is the usual cause.

### Consumer missing

Nothing consumes a topic: the alert names the group. `dc ps`, then `dc up -d --wait <worker>`; for a
group starting with `trellis.`, restart the backend. A worker left out on purpose belongs in
`COMPOSE_PROFILES`, not here.

### Dead letters

A consumer gave up on an event. Read why in the consumer's log (`grep dead-letter`), fix that, then
replay (the event type is the topic without `.dlq`):

```sh
curl -X POST "$API/api/ops/events/<event type>/dlq/replay?max=100" -H "Authorization: Bearer $TOKEN"
```

The alert stays until no new dead letter arrives for its window. Records that will never be replayed
stay in the topic for its retention; accept them with
[`kafka.sh dlq-ack`](../architecture/delivery.md#deploy-tool) so `smoke.sh` fails only on new ones.

### Transcripts failing

New videos get no subtitles. See [transcript provider outage](#transcript-provider-outage).

### Transcripts waiting

Videos stay pending. Is `video-transcript` running and consuming (`dc ps`, `dc logs worker-video-transcript`)?

### Disk almost full

The database and the broker stop when it fills. `df -h`, `docker system df`. On a shared host the
figure is the whole disk, so the cause may be a neighbour: tell its owner, and never prune. Remove old
application images by name (`docker image ls`, `docker image rm trellis/backend:<old tag>`); keep the previous one.

### Memory almost exhausted

`docker stats --no-stream`. See [server size](../architecture/delivery.md#server-size): leave the
model workers out on a small server. The figure is the whole host: on a shared one, a neighbour can be
the cause.

### Process killed for memory

`dmesg | grep -i 'killed process'` names it. Raise that service's memory setting in `.env` if the host
has room, else use a larger server. The count is the whole host's, so on a shared one the process may
not be ours: then tell its owner.

### Certificate expiring

Caddy renews by itself about a month ahead, so renewal is failing: `dc logs caddy | grep -i acme`.
Ports 80 and 443 must be reachable and the DNS record must point here. On a shared host certbot renews
(`sudo certbot renew --dry-run`, `systemctl list-timers | grep certbot`).

### Backup too old

A failure now would lose more than a day. `dc logs --since 24h backup`, `dc exec backup trellis-backup run`.
`dc exec backup trellis-backup check` reads the stored data back. This alert also covers a failing run.

### Monitoring target down

Part of the monitoring cannot be read, so its alerts are blind. `dc ps`, `dc up -d --wait`.

### Watchdog

Always firing, sent to `TRELLIS_ALERT_HEARTBEAT_URL` when it is set. When that service reports silence, the server,
Prometheus, Alertmanager or the alert channel is broken: log in, `dc ps`, `dc logs alertmanager`. It is
also held back while notifications are failing, so a dead mail server is reported this way.

## Incidents

### Transcript provider outage

`dc logs --since 1h worker-video-transcript | grep 'caption source'` shows which source refuses and why.
In the administration screens, switch the failing source off or put another first, and check its key
and quota at the provider. Videos that already failed: the learner asks again, or replay the
[dead letters](#dead-letters). Videos with subtitles are not affected.

### Stuck review queue

One learner: `sql "select c.state, count(*), min(c.due_at) from review_card c join video_learner l on l.id=c.learner_id where l.user_id=<id> group by 1"`.
A card that blocks them is suspended, reset or deleted by the learner in the word list; there is no
administrator action on another person's cards. Everybody: see
[review scheduling errors](#review-scheduling-errors).

### Bad question set version

Versions are never changed or deleted. The author saves the previous content again, as a new version:
open the set, look at its versions, and copy the good one. Through the API:

```sh
curl $API/api/question-sets/<id>/revisions -H "Authorization: Bearer $TOKEN"        # which was good
curl $API/api/question-sets/<id>/revisions/<n> -H "Authorization: Bearer $TOKEN"    # its content
curl -i $API/api/question-sets/<id> -H "Authorization: Bearer $TOKEN"               # the current ETag
curl -X PUT $API/api/question-sets/<id>/content -H "Authorization: Bearer $TOKEN" \
  -H 'If-Match: <etag>' -H 'Content-Type: application/json' -d @good.json
```

`good.json` holds `title` and `sections` of the good version, each item as `questionRevisionId` and
`points`. An exam round keeps the version it was created with: cancel a round that has not started and
create it again; for papers already written, correct the marks in grading.

### Data export for support

Only for the person themselves, following [personal data](personal-data.md): confirm who asks, then

```sh
dc exec -T postgres psql -U trellis -d trellis -At -v user_id=<id> -f - < export-account.sql > account.json
```

(`build-logic/scripts/ops/personal-data/export-account.sql`, copied to the server.) Delete the file
after sending it.

### Sign-in locked out

| Symptom | Do |
| --- | --- |
| Google sign-in fails for everyone | Password sign-in stays on. Fix the client id, secret and redirect URI, or switch Google off in the administration screens |
| Password sign-in was switched off in the database | `sql "update auth_method_setting set password_enabled=true, version=version+1 where id=1"` |
| An administrator forgot the password | The reset page, which needs mail. With no mail, another administrator sets a temporary one (Users, the account, "Set a new password") |
| No administrator is left | Set `TRELLIS_FIRST_ADMIN_EMAIL` to an address with no account and a temporary password, then `dc up -d`; or insert the `platform-admin` grant for an existing account |
| "Too many attempts" | The limit expires within minutes; a school behind one address shares it (`TRELLIS_RATE_LIMIT_HTTP_AUTH`) |

The application never lets an administrator switch password sign-in off.
`TRELLIS_IDENTITY_BREAK_GLASS_EMAILS` lets the listed administrators sign in by password if it is off
anyway.

To end somebody's sessions (a lost device): the account in the administration screens, or

```sh
curl -X POST $API/api/admin/users/<id>/sessions/revoke -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: $(uuidgen)" -H 'Content-Type: application/json' -d '{"reason":"lost device"}'
```

### Leaked secret

Change it as in [rotating a secret](../architecture/delivery.md#rotating-a-secret), then
`dc up -d --wait` and `./smoke.sh`. Then, by secret:

- `TRELLIS_INTERNAL_KEY`: it can act as any user. Rotate at once and search the backend log for
  requests you cannot explain.
- SMTP, storage, Google, translation or caption keys: revoke the old one at the provider and check its
  usage.
- Alert or heartbeat URL: create new ones; whoever has one can fake a heartbeat.
- A person's password or session: suspend the account or revoke its sessions.

If personal data may have been read, decide within a day who must be told.

### Restore

Follow [delivery, restore](../architecture/delivery.md#restore). To check a backup without touching
production:

```sh
sql "create database restorecheck"
dc run --rm -e PGDATABASE=restorecheck backup restore
dc exec -T postgres psql -U trellis -d restorecheck -c "select count(*) from users" </dev/null
sql "drop database restorecheck"
```

Do this once a month.

### Upgrade and rollback

Follow [delivery, upgrade](../architecture/delivery.md#upgrade) and
[rollback](../architecture/delivery.md#rollback). In short: **Actions → Deploy** in `trellis-backend`
([deploy from GitHub](../architecture/delivery.md#deploy-from-github)), or the deploy tool; both dump first
and run `./smoke.sh`. Rollback is the same run with the older SHA. Without GitHub:
`~/trellis-deploy/scripts/remote.sh deploy <part> <sha>` on the server, or the tool.

## Dictionary lookup

A tapped caption word is looked up on English Wiktionary while the learner waits; nothing is loaded
beforehand and no page is stored. The server asks `/api/rest_v1/page/definition/{word}` for the
meanings and `/api/rest_v1/page/html/{word}` for the pronunciation: usually two requests for a new
word, three for an inflected one, none for a word answered before (`word_meaning`). All the requests
of one tap get 4 seconds; what has not answered by then is left out of that answer (the AI provider
then explains the word alone) but is still kept in memory when it arrives, for the next tap. After a 429 the server stops asking for as long as Wikimedia says; after three failures in
a row, for 30 seconds. An answer made while Wiktionary could not be had is marked, and a tap on the same word and line at
least 5 minutes later makes it again; the old answer stays if that fails.

`TRELLIS_WIKTIONARY_USER_AGENT` is required in production: a name with an email address or a web
address to reach whoever runs the installation, for example `TrellisLMS/1.0 (ops@your-domain)`.
Wikimedia allows such a client 200 requests a minute and one without a contact 10; the `prod` profile
does not start without it. The other settings are `trellis.dictionary.wiktionary` in
`config/video.yml`.

## AI translation of subtitles

An administrator enters the key of Gemini, Anthropic or OpenAI under Admin > AI translation, turns
providers on or off, orders them and names the model. A saved key works from the next translation,
without a restart; "Test" makes one tiny call and says what is wrong. The next provider is asked when
one is out of quota or refuses its key.

What bounds the bill, all on the same page:

- One translation per video transcript and language, shared by everyone; a finished one is never made
  again.
- New translations a day per person (default 10) and for the whole platform (default 200), and the
  longest transcript that is sent (default 60,000 characters). Days are UTC days.
- A failed translation can be asked again after 15 minutes and is sent at most 3 times a day
  (`TRELLIS_VIDEO_TRANSLATION_ATTEMPTS_PER_DAY`).
- "Test" is limited to 5 presses a minute.

The page shows today's translations against the platform limit and the tokens each provider reported.
No other worker calls these providers.

## Go-live

### Go or no-go

All of these, or do not invite anybody:

- [ ] `./smoke.sh` passes on the server.
- [ ] A test alert reached you: `dc stop worker-transcript-readings`, wait for the message (about 10
      minutes), `dc up -d --wait`.
- [ ] Both heartbeat services (alerts, backup) are set to warn you when calls stop, and you saw one warn.
- [ ] A backup was taken and restored into a check database.
- [ ] The keys, peppers and backup password are stored outside the server.
- [ ] Registration mail, password reset and, if used, Google sign-in work with a real address.
- [ ] Web build settings `NEXT_PUBLIC_OPERATOR_NAME` and `NEXT_PUBLIC_CONTACT_EMAIL` are set.
- [ ] You approved the text of the privacy and terms pages, and it matches this deployment: backup
      retention (7 daily and 4 weekly copies, deleted pictures 30 days), and whether machine
      translation is on (a translation key in `.env`) or off.
- [ ] Cloudflare Web Analytics stays off: the privacy page says there is no analytics.
- [ ] The web app is on the Workers Paid plan (recommended).

### Rollout

1. Invited users first: a few teachers and their classes. Watch alerts and feedback for a week.
2. Stop inviting on any `page` alert you cannot explain, a lost or wrong score, or a sign-in failure.
3. Then more classes; open registration to the public only after two quiet weeks.

## Owner settings

Names only; values live in the server's `.env` (see `build-logic/deploy/.env.example`) and in your
password manager.

- Release and addresses: `COMPOSE_FILE`, `TRELLIS_VERSION`, `TRELLIS_AI_VERSION` (in
  `versions.env` with the deploy tool), `COMPOSE_PROFILES`,
  `TRELLIS_API_DOMAIN`, `TRELLIS_ACME_EMAIL`, `TRELLIS_APP_ORIGIN`, `TRELLIS_WEB_PROXY_CIDRS`
- Secrets: `TRELLIS_DB_PASSWORD`, `TRELLIS_RATE_LIMIT_NAMESPACE`, `TRELLIS_RATE_LIMIT_KEY_SECRET`,
  `TRELLIS_CURSOR_SECRET`, `TRELLIS_INTERNAL_KEY`, `TRELLIS_ASSESSMENT_ANSWER_KEYS`,
  `TRELLIS_ASSESSMENT_ANSWER_KEY_ACTIVE_ID`, `TRELLIS_PROVIDER_KEY_ENCRYPTION_KEYS`,
  `TRELLIS_PROVIDER_KEY_ACTIVE_ID`, `TRELLIS_ASSESSMENT_DEVICE_PEPPER`,
  `TRELLIS_IDENTITY_MAIL_ENCRYPTION_KEY`
- Dictionary lookup: `TRELLIS_WIKTIONARY_USER_AGENT` (see below)
- Sign-in and mail links: `TRELLIS_IDENTITY_VERIFY_EMAIL_URI`, `TRELLIS_IDENTITY_WEB_URI`,
  `TRELLIS_IDENTITY_BREAK_GLASS_EMAILS`, `TRELLIS_GOOGLE_*`. The mail server is not one of them: an
  administrator sets it under Admin > Email, and until then sign-up by email is off
- Alerts: `TRELLIS_ALERT_WEBHOOK_URL`, `TRELLIS_ALERT_EMAIL_TO`, `TRELLIS_ALERT_HEARTBEAT_URL`,
  `TRELLIS_ALERT_SMTP_*`, `TRELLIS_ALERT_PROBE_URL`
- Storage and backups: `TRELLIS_S3_*`, `TRELLIS_BACKUP_*`
- Translation needs no variable: an administrator saves the Gemini, Anthropic or OpenAI key under
  Admin > AI translation (see below)
- Web app in this stack (shared host): `TRELLIS_WEB_VERSION`, `TRELLIS_SESSION_SECRET`
- Web build (web repository): `NEXT_PUBLIC_OPERATOR_NAME`, `NEXT_PUBLIC_CONTACT_EMAIL`
