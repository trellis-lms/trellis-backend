# Breaking changes

Every change that breaks something a user of Trellis (or of a product generated from it) relies on gets
an entry here, newest first. Write it for someone who does not read code: what changed, who is affected,
what they have to do. This file is also the source for the changelog.

A change is breaking when it changes a public API or contract, renames or removes a configuration key or
environment variable, changes a URL, or requires a manual migration step.

## Template

```markdown
## Next release

### The server grades practice answers

- **What changed:** answers to video practice and lesson dictation no longer take `score`,
  `correctCount`, `totalCount` or `answers`; they say where the sentence is (`transcriptId` or
  `reviewCardId`) and what was typed (`typed`, `blanks`, `selfRating`), and the reply adds `grading`.
  A typed answer on a line the server does not hold is refused (`PRACTICE_SENTENCE_UNKNOWN`). Runs of
  a student's own question set send `answers` and `mode` (`QUIZ`, `RACE` or `FLASHCARD`) instead of
  `score` and `outcomes`. The server marks quiz and race answers and scores races; flashcard runs keep
  the student's own verdicts. A
  true/false group may be answered one statement at a time (`statementId`). New: `POST /api/review/cards/{id}/check` and
  `POST /api/me/practice-sets/{id}/questions/{questionId}/check`. A sentence card can no longer be
  rated better or worse than its exercise went. A released paper's game no longer takes a score:
  `PUT /api/me/review-games/{roundId}/best` is removed. The game sends its answers to
  `POST /api/me/review-games/{roundId}/runs`, and the server marks and scores them; one answer is
  checked with `POST /api/me/review-games/{roundId}/questions/{questionId}/check`. The game's
  questions (`GET /api/me/review-games/{roundId}`) no longer carry `accepted` or `correct` on their
  options; only the check reply says what is right.
  Two stored JSON columns are gone (`video_practice_answer.answers`, `self_study_run.outcomes`); the
  upgrade moves practice turns into rows. Reports reading them directly must read the rows. Fill-in
  answers recorded before the upgrade list no typed words.
- **Who is affected:** every client of these endpoints. Until the web app is updated, video dictation
  and fill in the blank are refused or lack their text, runs of own sets are recorded as practice
  without marks, and a released paper's game cannot save its best score.
- **What to do:** upgrade the web app together with the backend.

### The mail server is set in the admin screens

- **What changed:** `TRELLIS_SMTP_HOST`, `TRELLIS_SMTP_PORT`, `TRELLIS_SMTP_USERNAME`,
  `TRELLIS_SMTP_PASSWORD` and `TRELLIS_IDENTITY_MAIL_FROM` are no longer read; an administrator sets the
  server under Admin > Email. Until then sign-up by email, resend and forgot password answer
  `MAIL_NOT_AVAILABLE`, and `GET /api/app-config` says `mailAvailable: false`. `TRELLIS_ALERT_SMTP_*`
  no longer fall back to the application's mail settings. `TRELLIS_ALERT_HEARTBEAT_URL` and
  `TRELLIS_BACKUP_HEARTBEAT_URL` are optional, and `smoke.sh` warns instead of failing without an alert
  channel.
- **Who is affected:** whoever runs `build-logic/deploy/compose.prod.yml`, and development setups that
  set `TRELLIS_SMTP_HOST` (now `TRELLIS_DEV_SMTP_HOST`).
- **What to do:** remove the old names from `.env`, give alert email its own `TRELLIS_ALERT_SMTP_*`,
  upgrade, then sign in as administrator and set up Admin > Email.

### Tighter limits per person, and class rosters come at most 100 at a time

- **What changed:** one signed-in person may now make 600 requests a minute (was 1200), of which at
  most 300 may change something. A request over a limit is answered "too many requests" with the
  time to wait. A class's member and invite lists return at most 100 lines a page (was 200). The
  limit per network address is higher than before (3000 a minute, was 600), so a class sharing one
  address has more room.
- **Who is affected:** programs that send many requests under one account, and programs that read
  more than 100 members or invites in one request.
- **What to do:** wait as long as the answer says before retrying, or raise
  `TRELLIS_RATE_LIMIT_HTTP_ACTOR` and `TRELLIS_RATE_LIMIT_HTTP_ACTOR_WRITE`. Read long lists page
  by page.

### A student's classmates come a page at a time, on their own address

- **What changed:** a student's class no longer carries the list of classmates, only how many
  students it has (`studentCount`). The names are read from `/api/me/classes/{id}/classmates` in
  pages of 20 (up to 100), ordered by name without regard to case or Vietnamese marks, and can be
  searched with `q`.
- **Who is affected:** programs that read the classmates of a class.
- **What to do:** read `items` page by page.

### A student's to-do list comes a page at a time

- **What changed:** `/api/me/assignments` returns pages of 20 (up to 100) instead of the whole list,
  and can be narrowed to one group with `group=TO_DO`, `AGAIN`, `UPCOMING` or `DONE`. The numbers per
  group are read from `/api/me/assignments/counts`. Lines with the same date are ordered by kind,
  then by number.
- **Who is affected:** programs that read the list and expect everything in one answer.
- **What to do:** read `items`, and ask for the next page with `after=<nextCursor>` while `hasNext`
  is true.

### A video assignment's students come a page at a time, on their own address

- **What changed:** an assignment no longer carries its students. They are read from
  `.../video-assignments/{id}/students` in pages of 20 (up to 100), ordered by name without regard to
  case or Vietnamese marks, and can be searched by name and filtered by status. The assignment carries
  their totals (`rosterCounts`). Students are no longer ordered "those to chase first". A reminder
  sent without a list of students now goes to everyone who can still do the lesson.
- **Who is affected:** programs that read the students of an assignment.
- **What to do:** read the totals from the assignment and the students page by page.

### A lesson's and a class's video assignments come a page at a time

- **What changed:** the video lessons given to a class, and the times one lesson was given, are
  returned newest first in pages of 20 (up to 100) instead of as one plain list.
- **Who is affected:** programs that read either list and expect everything in one answer.
- **What to do:** read `items`, and ask for the next page with `after=<nextCursor>` while `hasNext`
  is true.

### A round with unfinished papers can no longer be archived

- **What changed:** archiving a closed exam round is now refused while a paper still waits to be
  marked, or to have its result released (again, after a changed score). A round whose settings show
  students nothing has nothing to release. A paper in the teacher's list can now also read "changed":
  released, and its score has changed since.
- **Who is affected:** teachers who archive rounds, and programs that read the list of a round's
  students and expect only "to mark", "ready" and "released".
- **What to do:** mark and release the waiting papers (or void them) before archiving.

### New accounts are students; an administrator makes someone a teacher

- **What changed:** an account made by signing up can join classes but no longer gets the teacher's
  tools (classes, question banks, exams, courses). An administrator gives the "instructor" role to
  each teacher. The upgrade gives that role to every account that already owns a question bank, an
  exam or a course, so existing teachers keep their tools.
- **Who is affected:** teachers who sign up after the upgrade, and deployments that relied on every
  account being a teacher.
- **What to do:** grant the "instructor" role to new teachers. To keep the old behaviour, set
  `TRELLIS_IDENTITY_DEFAULT_ROLES=learner,instructor`.

### <Short title>

- **What changed:**
- **Who is affected:**
- **What to do:**
```

## Next release

### Production needs a contact for Wiktionary

- **What changed:** a tapped caption word is looked up on English Wiktionary, and
  `TRELLIS_WIKTIONARY_USER_AGENT` is required in production. It must carry an email address or a web
  address.
- **Who is affected:** whoever deploys production.
- **What to do:** set it in `.env` before upgrading, for example `TrellisLMS/1.0 (ops@your-domain)`.

### AI translation keys are set in the admin screens

- **What changed:** `TRELLIS_GEMINI_API_KEY`, `TRELLIS_ANTHROPIC_API_KEY` and `TRELLIS_OPENAI_API_KEY`
  are no longer passed to the translation worker; an administrator saves the keys under Admin > AI
  translation. New translations are limited per person (10 a day), for the platform (200 a day) and by
  transcript length (60,000 characters), and a failed one is retried at most 3 times a day. The default
  models are `gemini-3.5-flash-lite`, `claude-haiku-5-5` and `gpt-6-luna`; `gemini-2.5-flash` and
  `gpt-5-mini` are being retired by their providers.
- **Who is affected:** whoever runs `build-logic/deploy/compose.prod.yml` with one of those variables.
- **What to do:** upgrade the backend and the workers together, sign in as administrator, save the key
  under Admin > AI translation and press Test, then remove the three variables from `.env`.

### A production server needs somewhere to send alerts

- **What changed:** the production setup now watches itself and sends alerts.
  `TRELLIS_ALERT_HEARTBEAT_URL` is a new required setting, and `smoke.sh` fails unless
  `TRELLIS_ALERT_WEBHOOK_URL` or `TRELLIS_ALERT_EMAIL_TO` is set.
- **Who is affected:** whoever runs `build-logic/deploy/compose.prod.yml`.
- **What to do:** create a dead man's switch, set the values in `.env` (see `.env.example` and
  [operations](../guide/operations.md)), then `up -d --wait`.

### Registering no longer says whether an address has an account

- **What changed:** registering answers "accepted" (202, was 201 "created") with nothing else,
  whether or not the address already has an account. The "user already exists" error
  (`USER_ALREADY_EXISTS`, 409) is gone. The owner of a known address gets a mail instead: for an
  address never confirmed, a code to choose a password. Resetting a password now also confirms the
  email address. Forgot password, resend verification and registering again now share one limit per
  address, one mail a minute and three an hour; the settings
  `trellis.rate-limit.policies.identity-forgot` and `identity-resend-verification` became
  `identity-account-mail`. A new setting, `TRELLIS_IDENTITY_WEB_URI`, is required in production.
- **Who is affected:** the web app's sign-up screen, programs that relied on the 409, and whoever
  deploys production.
- **What to do:** after any accepted registration say "check your email"; drop the "already
  registered" message. Set `TRELLIS_IDENTITY_WEB_URI` to the web app's address before upgrading.

### Secrets in web addresses are no longer written down

- **What changed:** the request log, traces and the `instance` field of an error answer no longer
  repeat an address as it was sent. Record numbers stay; every other variable part shows its name
  (`/api/guest/exam-links/:code`), and an address the server does not know ends in `***`. The
  production proxy no longer records the address or headers of a request in its error log.
- **Who is affected:** anyone who searches logs or traces by a course or notification code, and
  programs that read `instance`.
- **What to do:** search by the correlation id or the record number instead.

### Production refuses mail settings that cannot work

- **What changed:** the server no longer starts in production when the mail server, its user or its
  password is missing, when the address put into verification links is not a public `https` address,
  or when the sender is not an email address. Mail is now sent only over an encrypted connection.
- **Who is affected:** whoever deploys the server.
- **What to do:** set the variables listed in the "Email" section of
  `docs/architecture/configuration.md`, and use a mail server that offers STARTTLS.

### Sign in with Google works directly, and its old setting is gone

- **What changed:** the server now signs people in with Google itself, without Keycloak. The setting
  `TRELLIS_IDENTITY_GOOGLE_IDP_CONFIGURED` no longer exists. "Google is configured" now means the
  server has a Google client id, client secret and allowed redirect addresses. A new setting can
  refuse Keycloak tokens altogether; it is on by default, so nothing changes there unless you turn
  it off.
- **Who is affected:** operators who set the removed variable, and anyone who had switched Google
  sign-in on in the administration settings on the strength of it.
- **What to do:** delete the variable. To offer Google sign-in, set `TRELLIS_GOOGLE_CLIENT_ID`,
  `TRELLIS_GOOGLE_CLIENT_SECRET` and `TRELLIS_GOOGLE_REDIRECT_URIS` together (the server does not
  start with only some of them) and switch Google on in the administration settings. Without a
  Keycloak, set `TRELLIS_EXTERNAL_JWT_ENABLED=false`. Run the setup job first: there is one new table.

### The emergency recovery account can no longer be signed out or suspended by an administrator

- **What changed:** ending one or all sessions of an account listed in
  `TRELLIS_IDENTITY_BREAK_GLASS_EMAILS`, or suspending it, is now refused.
- **Who is affected:** administrators and support scripts that managed that account this way.
- **What to do:** to lock the account, first remove its address from the setting and restart.

### A timed exam stays on the browser it was started in

- **What changed:** an exam with a time limit can no longer be continued from another browser or sign-in,
  and one browser cannot run the exams of two people at the same time. The teacher of the exam, or an
  administrator, can let a student move once. The server needs one more secret and does not start in
  production without it.
- **Who is affected:** whoever deploys the backend; students who switch devices during an exam; the web app.
- **What to do:** before the start set `TRELLIS_ASSESSMENT_DEVICE_PEPPER` to 32 or more random characters
  (for example `openssl rand -base64 32`) and keep it unchanged. The web app sends each browser's own random
  token in the `Trellis-Device` header on exam calls. Until it does, a student who signs in again during a
  timed exam needs the teacher to let them continue.

### Video caption settings list a new source, and new transcripts have a daily number

- **What changed:** the caption sources now include `AVAILABILITY` (the paid check of whether a
  public video can be shown, capped at $0.05 a day), and a save must list it too. A person can have
  30 new video transcripts queued per day (an admin can change the number); the next one answers
  429 `VIDEO_TRANSCRIPT_DAILY_LIMIT`. Videos already transcribed still open.
- **Who is affected:** the admin page of the caption sources and programs that save those settings.
- **What to do:** update the web app and the workers with this release; an older admin page cannot
  show the new source. Deploy the backend before the sorting worker.

### The sorting worker pays with the connected Apify account

- **What changed:** `video-public-sort` reads the Apify key saved on the admin page and no longer
  reads `TRELLIS_APIFY_TOKEN`. Its role gains `caption-source-key:read`, for that account only.
- **Who is affected:** deployments of the sorting worker.
- **What to do:** connect Apify on the admin page. Until then its checks are put off day by day.

### A transcript result must name the request it answers

- **What changed:** `attempt` is required on `PUT /api/video-transcripts/{id}/result`.
- **Who is affected:** workers that report transcripts.
- **What to do:** send the `attempt` of the request event, or 1 for an event written without it.

### An exam round can be for its link alone

- **What changed:** a teacher can give a round to no class and no student, so that only its public
  link leads to it. Such a round's audience reads `LINK`, beside `CLASSES` and `STUDENTS`, and its
  lists of classes and students are empty. Its link is switched on with it and cannot be switched off
  while the round is scheduled or open.
- **Who is affected:** programs that read a round's audience and expect only `CLASSES` or `STUDENTS`.
- **What to do:** handle `LINK`.

### A round's participants come a page at a time

- **What changed:** the list of an exam round's participants is returned in pages of 20 (up to 100),
  ordered by name without regard to case or Vietnamese marks, and can be searched and filtered. The
  totals the screen needs have their own address, `.../participants/counts`. Restricting, restoring,
  renaming, voiding and releasing now answer with only the rows they changed, not the whole list.
- **Who is affected:** programs that read the participants list and expect everyone in one answer,
  or refresh their whole list from the answer to one of those commands.
- **What to do:** follow `nextCursor` while `hasNext` is true, and replace only the returned rows.
  To remind everyone who can still do a round, leave `studentIds` out of the reminder.

### A teacher's lists can hold people without an account

- **What changed:** an exam round's participants, a handed-in paper and the gradebook can now show a
  guest, someone who took the round through its link without an account. Such a row has a `guestId`
  and no `studentId`; a student's row has a `studentId` and no `guestId`.
- **Who is affected:** programs that read these lists and expect every row to have a `studentId`.
- **What to do:** tell the two apart by which id is set. Commands that take `studentIds` take
  guests in `guestIds`.

### The audit download no longer has an `eventId` column

- **What changed:** the CSV file of audit events had two columns, `id` and `eventId`, that always
  held the same number. `eventId` is gone; `id` is unchanged. The columns after it move one place to
  the left.
- **Who is affected:** anyone whose spreadsheet or script reads this file by column position or
  expects an `eventId` column.
- **What to do:** use `id`, and read columns by their header name.

### A study day starts at 04:00, and a time zone must be a place name

- **What changed:** an exercise done between midnight and 04:00 counts for the day before, and exercises
  already done are dated again by that rule. The student's time zone must be a name such as
  `Asia/Ho_Chi_Minh`, or `UTC`; a value such as `+07:00` or `CET` is refused. One stored earlier is read
  as UTC.
- **Who is affected:** students who study after midnight may see an exercise move to the day before.
  Programs that send a time zone as an offset or an abbreviation get an error.
- **What to do:** send the time zone as a place name. The web app already does.

### The daily card limits are fixed

- **What changed:** a student no longer chooses how many new cards and reviews a day they get:
  everyone gets 10 new cards and 100 reviews. `dailyNewLimit` and `dailyReviewLimit` left
  `/api/video-study/me` and its settings. A student now chooses only whether practice makes sentence
  cards by itself, and how many a day (0 to 20), at `/api/review/settings`. Review answers are now
  scheduled by the server.
- **Who is affected:** the web app and the Python SDK (`trellis-ai`, model `video_study_me`), and any
  script that read or sent the two fields.
- **What to do:** stop sending the two fields (a request that still sends them is accepted and they are
  ignored) and stop reading them. Regenerate clients from the new contract.

### A shadowing answer must say how it went

- **What changed:** the server now decides whether a practice answer was missed, shaky or fine, and a
  missed sentence becomes a review card by itself. For that, an answer of a shadowing exercise (and of
  the new listen-and-repeat exercise) must carry `selfRating` (`HARD`, `OK` or `GOOD`) at
  `POST /api/video-practice/answers`; a dictation or fill-in answer must not carry one. The answer's
  reply now also says `outcome` and, when a card was made or found, `sentenceCard`.
- **Who is affected:** the web app's video player, and any script that records shadowing answers.
- **What to do:** send `selfRating` with every shadowing answer. An answer without it is refused with
  a validation error instead of being stored.

### The server needs two secret keys: exam answers and caption provider keys

- **What changed:** the correct answers of questions, and the keys of the paying caption accounts that
  an administrator types on the "Caption sources" screen, are stored encrypted. The server needs one
  secret for each, and does not start in production without them.
- **Who is affected:** whoever deploys the backend.
- **What to do:** before the first start set `TRELLIS_ASSESSMENT_ANSWER_KEYS` and
  `TRELLIS_PROVIDER_KEY_ENCRYPTION_KEYS`, each to `v1:<32 random bytes in Base64>` (for example the output
  of `openssl rand -base64 32`, run once for each; do not reuse one value). Keep a copy of both: without
  the first the stored answers cannot be read, and without the second the provider keys have to be typed
  in again.

### The transcript worker role is for service accounts only

- **What changed:** the `transcript-worker` role now reads the provider keys, so it works only for a
  service account. A person who holds it, by a grant or by a role in the identity provider's token,
  gets nothing from it, and the upgrade deletes the grants people held.
- **Who is affected:** anyone who runs the transcript worker under a personal account.
- **What to do:** give the worker a service account (`users.type` `SERVICE`, or a token with the
  service claim) and grant the role to that.

### The GraphQL endpoint is gone

- **What changed:** `/api/graphql` and GraphiQL no longer exist. Everything is served by the REST API. A
  notice is read with `GET /api/notifications/{code}`, its publication numbers with the new
  `GET /api/notifications/{code}/stats`, and lists with `GET /api/notifications`. The published npm package no
  longer contains the GraphQL types or the schema file. The settings `TRELLIS_GRAPHQL_MAX_DEPTH`,
  `TRELLIS_GRAPHQL_MAX_COMPLEXITY`, `trellis.graphql.*` and `trellis.rate-limit.http.graphql-cost` are no
  longer read.
- **Who is affected:** The web application, whose notice detail screen used GraphQL, and anyone who calls
  `/api/graphql` directly or imports the GraphQL types from the package.
- **What to do:** Release the web change that reads over REST before this backend, or together with it;
  otherwise the notice detail screen stops working. Delete the removed settings from your environment.

### Permissions are now a database table, and each catalog names its module

- **What changed:** The list of permissions that exist is now the `permission` table, written only by
  Liquibase changesets (`identity-018-permission`). `GET /api/permissions` reads it. At startup the
  application compares the table with the permission classes in code and refuses to start when code
  declares a permission with no row, or when the two name different modules; a row no code declares
  only produces a warning. Every `@PermissionCatalog` class must now say which module it belongs to
  (`@PermissionCatalog(module = ...)`), and `PermissionRegistry` exposes `modules()` instead of `all()` as
  its single method.
- **Who is affected:** Products generated from Trellis that declare their own permission classes or
  implement `PermissionRegistry`.
- **What to do:** Add `module = <your module slug>` to each `@PermissionCatalog`. For every permission
  your code declares, add a changeset that inserts `(code, module)` into `permission`, in the same
  changeset that grants it to roles. The new-module generator does this for new modules.

### One active sign-in session per account

- **What changed:** Trellis can now allow only one signed-in session per account. The setting is off by
  default (`TRELLIS_IDENTITY_SINGLE_SESSION_ENABLED`), so nothing changes until you turn it on. When it
  is on, the newest sign-in always wins: the older session is signed out and its next request, or its
  attempt to renew, is answered with the error code `SESSION_REPLACED`. The sign-in response of the
  new session carries `previousSessionReplaced: true`, so a screen can warn that another session was
  ended. If two browser tabs renew the same session at the same moment, the slower one may get
  `REFRESH_TOKEN_SUPERSEDED`; the session is still valid and the tab should reload its stored
  credentials. Repeating an old renewal after the 30-second grace window ends the session. Each
  replacement is audited and published as the event `identity.session.replaced` (version 1). Expired
  sessions are now cleaned up by a background job; the history of who replaced whom is kept.
  Accounts that sign in through Keycloak or another OIDC provider are not covered yet.
- **Who is affected:** Operators who enable the setting, and web or mobile clients, which would
  otherwise show a generic error when a session is replaced. Consumers of the event stream see a new
  event type. Generated API clients gain the new response field.
- **What to do:** Before enabling, make sure every client treats `SESSION_REPLACED` as "signed out
  elsewhere, ask the user to sign in again" and `REFRESH_TOKEN_SUPERSEDED` as "read the current
  credentials again, do not sign out". Refresh the generated clients. Then set
  `TRELLIS_IDENTITY_SINGLE_SESSION_ENABLED=true`. Details and limits:
  [security remediation guide](../guide/security-remediation.md#one-active-sign-in-session-per-account).

### Spring infrastructure now uses one Gradle module

- **What changed:** The Gradle modules `:trellis-platform-events` and `:trellis-platform-web`
  no longer exist. Their event, Kafka, HTTP and GraphQL code now ships in `:trellis-platform`.
- **Who is affected:** Products that copy these modules or name their Gradle paths in dependencies,
  scripts or IDE configurations, and Java code importing the transaction helpers.
- **What to do:** Depend on `project(":trellis-platform")` once instead of either removed module,
  and refresh the Gradle project. Event and HTTP Java packages, bean names and
  configuration keys are unchanged.
  The platform artifact includes Kafka and servlet libraries; non-web runs still suppress HTTP beans.
  Transaction helper imports also move from `io.trellis.platform.persistence.tx` to
  `io.trellis.platform.persistence.transaction`. Update imports of `RetryingTransactions`,
  `TransactionResult` and `TransactionRetryProperties`; retry configuration and metric names stay unchanged.

### Production now refuses to start without trusted proxy ranges, and requests have new limits

- **What changed:** Every `/api` route now has a baseline quota of 600 requests a minute per client
  address. Because that quota needs the real address of each caller, a production backend refuses to
  start when `TRELLIS_RATE_LIMIT_TRUSTED_PROXIES` is empty and the quota is enabled, which is the
  default. Without the proxy ranges every user behind the web proxy would share one address and one
  quota, so a single client could throttle everyone. In the same change, production requests also get
  these limits: a 15 s database statement timeout (`TRELLIS_DB_STATEMENT_TIMEOUT`, set to `0` to
  disable; the one-shot setup job never applies it, so migrations are not cut short), a 2 s wait for a
  pooled database connection (`TRELLIS_DB_CONNECTION_TIMEOUT_MS`, `2000`), a 1 MB request body cap
  (`TRELLIS_WEB_REQUEST_BODY_MAX_SIZE`; 8 MB, `TRELLIS_WEB_REQUEST_BODY_LARGE_MAX_SIZE`, on the video
  transcript result paths listed in `TRELLIS_WEB_REQUEST_BODY_LARGE_PATHS`), and a cap of 200 requests
  in flight at once (`TRELLIS_WEB_MAX_IN_FLIGHT`), beyond which the server answers 503 with a
  `Retry-After` header (`TRELLIS_WEB_SHED_RETRY_AFTER`).
- **Who is affected:** Operators of a production deployment. Anyone who sends bodies over 1 MB, runs
  queries longer than 15 s, or expects more than 200 simultaneous requests should check the new limits.
- **What to do:** Either set `TRELLIS_RATE_LIMIT_TRUSTED_PROXIES` to the CIDR ranges of the web proxy or
  ingress, and set `TRELLIS_CLIENT_IP_HEADER` on the web app to the header that carries the real client
  address (for example `cf-connecting-ip` on Cloudflare); or turn the quota off with
  `TRELLIS_RATE_LIMIT_CLIENT_QUOTA_ENABLED=false`. Raise a limit through its variable only after
  measuring. Details: [rate limiting](../guide/rate-limiting.md).

### Grants, course owners and authors now point at account rows, and external ids are numbers

- **What changed:** A person or service that signs in through the identity provider is now identified
  everywhere by the numeric id of its account row, the same kind of id native accounts have. The long
  `oidc-user:...` and `oidc-service:...` ids are gone from responses, grants, course owners, event
  payloads and the `X-User-Id` header. Role grants, course owners, notification authors and the video
  learner now store that numeric id (an account must exist and, for a grant, have signed in once). A
  grant's `subjectType` is no longer stored: it follows the account (`USER` for a person, `SERVICE` for an
  automated program), and creating a grant whose stated type differs is refused with a 400. The list
  filter `subjectId` must be a numeric id, otherwise the request is refused with a 400. A disabled
  external account can no longer act through `X-User-Id` either. The principal-mapping operator scripts
  were removed because nothing was deployed under the old ids. The database still has no foreign keys, so
  the application is what rejects a grant to a missing account.
- **Who is affected:** Anyone who stored or sent the old `oidc-...` ids (scripts that grant roles to an
  external user, tools that pass `X-User-Id`), and everyone with a local database.
- **What to do:** Let the person or service sign in once, read its numeric id from `GET /api/auth/me`
  or the grant list, and use that id. Recreate local databases (the original table definitions were
  edited, so their checksums changed).

### Every external user and service now has an account row, and an email can be empty

- **What changed:** The first time a person or service signs in through the identity provider, Trellis
  creates an account row for them. Accounts now have a type (`USER` for a person, `SERVICE` for an automated program) and an email that may be
  empty: external accounts keep the provider's email for reference only and never use it to sign in, so an
  equal email never links to a native account. Service accounts no longer receive the starting learner and
  instructor roles, only the grants they hold. A token from a disabled external account is now refused.
- **Who is affected:** Anyone with a local database (the original table definitions were edited, so it must be recreated),
  operators who relied on the dev transcript worker receiving the learner role (it now holds only its
  `transcript-worker` grant), and tools that assume every account has an email.
- **What to do:** Recreate the local database. Grant service accounts any role they need explicitly.

### The learning relationship is named LEARNER instead of STUDENT

- **What changed:** In the API description of `GET /api/me/capabilities`, the `relationship` value that
  means "studies this resource" is now `LEARNER`; it was `STUDENT`. The role, tables and permissions
  already used the word learner, so the API now matches them. The server still answers only `OWNER` or
  `NONE` today, so no live response changes; generated clients change.
- **Who is affected:** Anyone who compiled a client against the previous contract package and compares
  against `STUDENT`.
- **What to do:** Regenerate the client from the new contract and compare against `LEARNER`.

### Every account can teach, and creating a course needs a new permission

- **What changed:** Every active account now gets two starting roles, learner and instructor, so anyone
  can create their own course without an administrator. The setting that names these roles was renamed
  from `TRELLIS_IDENTITY_DEFAULT_ROLE` (one role) to `TRELLIS_IDENTITY_DEFAULT_ROLES` (a comma-separated
  list, default `learner,instructor`); the old name is no longer read. Creating a course now needs the
  `course:create` permission instead of `course:manage`. Whoever creates a course becomes its owner and
  can manage that course only; existing courses are given to their current owners by the migration.
- **Who is affected:** Operators who set `TRELLIS_IDENTITY_DEFAULT_ROLE`, and anyone whose identity
  provider roles grant only `course:manage` and expect it to allow course creation.
- **What to do:** Rename the variable (set it to `learner` to keep a learner-only start). Add
  `course:create` to custom roles that must create courses. See ADR 0012.

### The course list item has a new name in the API description

- **What changed:** The item of the course list is described in the API document as
  `CourseListItemView` instead of `CourseSummary`, and it now carries the course `id`. The JSON sent and
  received is otherwise the same.
- **Who is affected:** Code generated from the API document that refers to `CourseSummary` by name.
- **What to do:** Regenerate the client and use the new name.

### The notification list item has a new name in the API and GraphQL

- **What changed:** The item of the notification list is described in the API document as
  `NotificationListItemView` instead of `NotificationSummary`, and in the GraphQL schema as
  `NotificationListItem` instead of `NotificationSummary`. The JSON fields are unchanged.
- **Who is affected:** Code generated from the API document or GraphQL schema that refers to the old
  names, and GraphQL queries or fragments written `on NotificationSummary`.
- **What to do:** Regenerate the clients and change fragments to `on NotificationListItem`.

### The password table is now `user_credential`

- **What changed:** The table that holds a native account's password hash is renamed from
  `user_password` to `user_credential`, because it will also hold other local sign-in data later
  (failed attempts, lockout, a second factor). Its columns are unchanged and it is still a separate
  table sharing the user's key, so reading a user never loads it. The first database change was
  edited in place, so the database tool sees it as changed.
- **Who is affected:** Developers and testers with a local database created before this change.
- **What to do:** Recreate that database, for a local stack with
  `build-logic/scripts/dev/trellis-dev.sh reset --yes`, which deletes its data. There is no upgrade
  path; this is acceptable only because no environment holds data that must be kept.

### All database migration files moved into `trellis-app`

- **What changed:** Every database migration file now lives in one place, `trellis-app/src/main/resources/db/changelog/`
  (`schema/<module>/` for the tables, `data/dev/` for local-only sample users), instead of being spread over each
  module. The migration ids of the two local-only sample-user files changed (`dev-001-...`, `dev-002-...`), and every
  file has a new path, which the database tool records. Nothing about the tables themselves changed. A new module
  generated with `new-module.sh` now writes its migrations there too.
- **Who is affected:** Developers and testers with a local database; anyone who keeps migrations inside a module.
- **What to do:** Empty the local database (`DROP SCHEMA public CASCADE; CREATE SCHEMA public;` in the `trellis`
  database, or `trellis-dev.sh reset --yes`) and start the setup job once; seeds are recreated. Put new migrations
  under `trellis-app`. See ADR 0011.

### Roles, audit records and security records use numbers instead of UUIDs

- **What changed:** Roles, security events and audit events are now identified by numbers handed out
  by the database instead of UUIDs; the role tables moved into the identity part of the system with no
  change to the role-grant API paths or payloads. The audit API field `eventId` is now a decimal string
  equal to the audit event's `id` (it used to be a UUID). Account-mail jobs no longer carry a lease UUID, and the operator
  principal-mapping staging key is a number you choose.
- **Who is affected:** Developers and testers with a local database, and anything reading the audit
  API's `eventId` as a UUID. Event ids of the event envelope are not changed here and stay UUIDs by decision: consumers dedupe on them, so they must never repeat after a database reset.
- **What to do:** Empty the local database (`DROP SCHEMA public CASCADE; CREATE SCHEMA public;` in the
  `trellis` database) and start the setup job once; seeds are recreated. Stop parsing `eventId` as a UUID.

### The database setup was rewritten before its first real use

- **What changed:** The steps that build the database were tidied into one clean starting set per part
  of the system, before any real environment was ever created. The resulting tables hold the same
  information as before; only some internal names changed. The database tool records each step by
  name, and those names changed too, so a database built with the old steps refuses to start.
- **Who is affected:** Only developers and testers with a database on their own machine or in a
  throwaway test setup created before this change. No live or shared environment existed, so no real
  data is affected.
- **What to do:** Delete and recreate your local database, then start the application once so it
  builds the new tables. For the local stack, either run
  `build-logic/scripts/dev/trellis-dev.sh reset --yes` (this empties every local service, not only
  the database) or empty just the database with
  `docker compose -f build-logic/docker/compose.yml exec postgres psql -U trellis -d trellis -c "DROP SCHEMA public CASCADE; CREATE SCHEMA public;"`.
  Sample sign-in accounts are recreated automatically. Anything you created by hand locally is lost.

### Video study endpoints require sign-in and app config adds sign-in methods

- **What changed:** Learner video transcript, translation, and practice endpoints now require a
  signed-in user holding `video-study:use` instead of accepting anonymous calls. Practice answer
  requests (`POST /api/video-practice/answers`) no longer accept client-supplied `userId` or
  `learnerKey` fields, and the `trellis.video.practice.accept-client-user-id`
  (`TRELLIS_VIDEO_PRACTICE_ACCEPT_CLIENT_USER_ID`) setting has been removed. `GET /api/app-config`
  now includes `authMethods` (`password` and `google`), and platform administrators can inspect and
  toggle enabled sign-in methods through `/api/admin/settings/auth-methods`. Password sign-in cannot be
  turned off yet (`AUTH_PASSWORD_REQUIRED`), because Google sign-in is not finished.
- **Who is affected:** Clients calling video transcript or practice endpoints without an access
  token or sending the removed `userId` / `learnerKey` fields, and local environments setting
  `TRELLIS_VIDEO_PRACTICE_ACCEPT_CLIENT_USER_ID`.
- **What to do:** Authenticate with an account granted `video-study:use` (included on `learner` and
  `platform-admin`), refresh generated OpenAPI clients, remove
  `TRELLIS_VIDEO_PRACTICE_ACCEPT_CLIENT_USER_ID`, and expect every practice answer recorded before
  this release to be gone, because the old rows cannot be tied to a signed-in learner. (The separate
  step that deleted them was folded into the rewritten database setup above; recreating a local
  database removes them anyway.)

### Database change history is re-signed

- **What changed:** Every database change set is now recorded under the author `tam.nguyenthanh`
  instead of `trellis`. The database tool treats them as new changes and tries to create tables that
  already exist, so a database created earlier can no longer be updated.
- **Who is affected:** Anyone with a local or test database created before this change.
- **What to do:** Recreate that database, for a local stack with
  `build-logic/scripts/dev/trellis-dev.sh reset --yes`, which deletes its data. There is no upgrade
  path; this is acceptable only because no environment holds data that must be kept.

### The `setup` and `migrate` profiles are replaced by one switch

- **What changed:** `application-setup.yml` and `application-migrate.yml` are gone. Set
  `TRELLIS_SETUP_ENABLED=true` to run the one-shot job; it applies the database changes and prepares
  Kafka topics and the storage bucket in one run. The old profile names are
  now ignored without a warning, so an app started with only `prod,setup` serves requests instead of
  running the job.
- **Who is affected:** Anyone whose deployment job or local script uses `dev,setup`, `prod,setup` or
  `prod,migrate`.
- **What to do:** Select only `dev`, `test` or `prod`. Add `TRELLIS_SETUP_ENABLED=true` and
  `SPRING_MAIN_WEB_APPLICATION_TYPE=none` to the setup job and delete the separate migrate job.

### The data backfill framework is removed

- **What changed:** The app no longer has resumable data backfills that run in the setup job or hold back
  startup. The `migration_step_checkpoint` table is no longer created, and every `trellis.migration.*`
  setting (`TRELLIS_MIGRATION_*`) is gone. No backfill had been written yet.
- **Who is affected:** Anyone who set one of those settings, or kept a local database created earlier.
- **What to do:** Remove the settings. A database created earlier has to be recreated anyway, as the
  first entry above explains.

### Production startup requires explicit choices

- **What changed:** The serving app no longer changes the database schema in production; only the setup
  job does. `TRELLIS_EVENTS_TRANSPORT` has no production default. An empty `TRELLIS_CURSOR_SECRET`
  stops startup.
- **Who is affected:** Anyone running a production deployment, or a script that uses another profile name
  such as `local`, which has no settings of its own.
- **What to do:** Run the setup job before each release, set the transport to `kafka` or `inmemory`,
  provide a cursor secret of at least 16 bytes, and select one of `dev`, `test` or `prod`.

### Generated Long entity IDs require a fresh local environment

- **What changed:** Native users, passwords, sessions, action tokens, mail jobs, courses and
  notifications now use BIGINT row IDs and repository-based inserts. Native actor and resource-scope
  IDs are canonical positive decimal strings. Public course/notification reference codes and technical
  event/lease UUIDs remain unchanged. Existing audit/role-grant numeric int64 wire IDs are unchanged.
- **Who is affected:** Developers with the previous local schema, saved sessions/cursors, actor-based
  Redis quotas or Kafka events/inboxes tied to the old environment. Sequential IDs are predictable;
  a service key remains a credential with user-delegation authority.
- **What to do:** This owner-approved pre-production change edits original Liquibase definitions.
  Recreate only the intended disposable PostgreSQL environment and remove/isolate its dependent
  Redis/Kafka/worker state before starting writers. Clear browser sessions. Never use clearCheckSums
  to reuse the incompatible schema. Follow ADR 0004 and the Long-ID verification guide. This is not
  a migration or downgrade procedure for production/shared databases; those need a separate design.

### The sample module "notice" is now "notification"

- **What changed:** The sample feature was renamed everywhere. The module is `trellis-notification`
  (Java package `io.trellis.notification`). REST paths moved from `/api/notices` to
  `/api/notifications`; GraphQL `notice`/`notices` are now `notification`/`notifications`; the field
  `noticeCode` is now `notificationCode`; the event `notice.published` is now
  `notification.published`; permissions `notice:*` are now `notification:*`; roles `notice-reader` and
  `notice-admin` are now `notification-reader` and `notification-admin`; error codes `NOTICE_*` are
  now `NOTIFICATION_*`; the setting `trellis.features.notice-search` is now `notification-search`;
  database tables and the `notice-stats` worker follow the same pattern. Reference codes keep the
  `NT-` prefix.
- **Who is affected:** Every client of the notice API or event, anyone holding the old roles, and
  every existing database, because the original database changesets were edited in place.
- **What to do:** Create a new, empty database (an existing one cannot be upgraded) and re-create the
  local Kafka topics and Keycloak realm. Deploy the backend, web app and workers together, and rename
  any role grants, settings and worker configuration that use the old names.

### Course reads use REST

Clients querying GraphQL fields `course` or `courses` must switch to authenticated
`GET /api/courses/{code}` or `GET /api/courses`. The list accepts `first`, `after`,
`status` and `query`. Read the page from the JSON response body and pass its `nextCursor`
as `after` when `hasNext` is true. Missing and hidden courses return HTTP 404.

### New role grants validate their targets

- **What changed:** New grants require an existing native USER UUID or a matching encoded external
  USER/SERVICE ID. Non-global scope types must have a registered lookup and reference an existing
  resource; global is exactly `(*, *)`. The current resource lookup is `course` by aggregate UUID.
- **Who is affected:** Operator integrations granting to missing native users/resources, raw external
  subjects, unregistered scope types or partial wildcard scopes. Previously stored grants remain.
- **What to do:** Create native users/resources first, derive external IDs with
  `OidcPrincipalIdEncoder`, and register resource lookups with their authorization consumer.
  Invalid targets return 400 or 404. Existing legacy data needs a separately reviewed migration;
  follow the manifest/dry-run procedure in `docs/guide/security-remediation.md`.

### Configuration classes use Spring field injection

- **What changed:** Configuration records have been replaced by classes using Spring `@Value` on fields.
  List settings, including `trellis.setup.topics`, use comma-separated scalar values in YAML.
- **Who is affected:** Custom deployment files using YAML sequences for Trellis list settings.
- **What to do:** Replace YAML sequences with comma-separated values, for example `topics: notice.published`.
  Property names and environment variable names are unchanged by this configuration refactor.

### Password reset now uses an emailed code

- **What changed:** `POST /api/auth/reset-password` now accepts `email`, `code`, and `newPassword` instead of
  `token` and `newPassword`. The configuration key is now `trellis.identity.reset-password-code-ttl`; the reset
  URI setting was removed.
- **Who is affected:** Native identity clients and deployments configuring the old password-reset token TTL or
  frontend reset URI.
- **What to do:** Prompt for the code sent by email, include the canonical account email in the reset request,
  rename `TRELLIS_IDENTITY_RESET_PASSWORD_TOKEN_TTL` to `TRELLIS_IDENTITY_RESET_PASSWORD_CODE_TTL`, and remove
  `TRELLIS_IDENTITY_RESET_PASSWORD_URI`.

### Token roles are no longer direct permissions

- **What changed:** Roles and direct permissions remain separate. A role such as `course:manage` grants nothing
  unless `role_permission` maps that role to a declared permission.
- **Who is affected:** Identity-provider configurations that put permission-shaped values in the roles claim.
- **What to do:** Keep only coarse role names in the roles claim and map them in the owning module's
  `role_permission` changeset.

### Production requires an OIDC audience

- **What changed:** Production startup fails when `trellis.security.audiences` is empty.
- **Who is affected:** Environments that configure an issuer or JWKS URI but no accepted audience.
- **What to do:** Set `TRELLIS_OIDC_AUDIENCES` to the resource-server audience issued for this API.

### Version ETag handling moved to the web platform

- **What changed:** Module-local `VersionETags` classes were removed. The shared parser now requires the module's
  invalid-precondition `ErrorCode` when parsing `If-Match`.
- **Who is affected:** Generated modules or custom modules that copied the old helper.
- **What to do:** Import `io.trellis.platform.web.rest.VersionETags` and call
  `VersionETags.parse(ifMatch, <Module>ErrorCode.<...>_INVALID_PRECONDITION)`.

### The authenticated Actor is created once

- **What changed:** `Actor.authorities()` and the two-argument user/service factories were removed. Actors now
  expose `roles()` and typed `permissions()` and are carried by the Spring authentication token.
- **Who is affected:** Custom authentication converters, actor factories and permission resolvers.
- **What to do:** Construct actors with separate role and permission sets and read the actor through
  `ActorResolver`.

### Role mappings moved from configuration to PostgreSQL

- **What changed:** `trellis.security.role-permissions` is gone, with no replacement property. Role-to-permission
  mapping now lives only in the `role_permission` table, seeded by each module's Liquibase changeset and changed
  afterwards with ordinary SQL.
- **Who is affected:** Every deployment with role mappings in application configuration.
- **What to do:** Delete the property, and move each mapping into a changeset of the module that declares the
  permission. Liquibase runs at startup, so nothing extra has to be run before serving traffic.

## Rate limit policies and production configuration

@RateLimited now requires a stable policy ID. Migrate permits/per declarations to registered
RateLimitPolicy beans and named configuration bandwidths. Production requires Redis, a dedicated
TRELLIS_RATE_LIMIT_KEY_SECRET and TRELLIS_RATE_LIMIT_NAMESPACE. Follow the maintenance cutover in
docs/guide/rate-limiting.md when migrating legacy buckets. Native authentication POST routes can
return 429 or 503 before DTO handling. Forgot-password account suppression returns 202.

## Security remediation — identity keys, course policy and mail queue

OIDC principal IDs are now issuer/type-namespaced keys. Native UUIDs remain. Existing external
role grants, course/notice ownership and pending event/idempotency data require explicit provenance
mapping and coordinated cutover described in docs/guide/security-remediation.md.

JWT authentication with explicit JWKS also requires issuer-uri. Course creation requires global
course:manage. Update accepts resource-scoped manage grants. Course list includes scoped READ under
the same visibility rule as detail. Permission caches and their grants.cache-* settings are removed.

Production requires TRELLIS_IDENTITY_MAIL_ENCRYPTION_KEY. User-action emails are queued transactionally
and delivered asynchronously. Setup/migrate/test disable workers. New action issuance supersedes old
actions, and the schema migration retires duplicate outstanding actions before adding a unique index.
Security outcome audit adds security_event while successful identity mutations use audit_event.

## OIDC principal encoder extraction

Java callers of Actor.oidcUser/oidcService now use OidcPrincipalIdEncoder.userId/serviceId from
trellis-platform/security/jwt and the generic Actor factories. User creation can explicitly supply
IdentityOrigin through the four-argument Actor.user overload. The three-argument factory retains
its native default. Fixed-vector tests preserve the existing principal ID format, including its
UTF-16 issuer-length prefix. Persisted identity values require no additional migration for this extraction.
