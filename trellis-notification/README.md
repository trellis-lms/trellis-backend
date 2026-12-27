# trellis-notification: the sample module (copy this)

The template's living example of a business module. Every platform seam is used exactly once, so a new module
starts as a copy of this one with the names changed. Notifications are small announcements (`DRAFT -> PUBLISHED ->
ARCHIVED`, re-publishable) addressed to everyone (`ALL`) or to staff (`STAFF`).

## Layout (decision T17: fixed sub-packages, even when they hold one file)

```text
io.trellis.notification
  NotificationModule                 auto-configuration: scans application/, infrastructure/, web/
  api/
    dto/          NotificationAudience, NotificationSeverity, NotificationStatus      wire vocabulary (enums)
    event/        NotificationPublishedV1                                 payload of notification.published v1
    security/     NotificationPermissions                                 @PermissionCatalog
    error/        NotificationErrorCode, NotificationErrors                     error codes + exception factories
  domain/
    model/        Notification, NotificationContent                             immutable aggregate, transitions
    value/        NotificationCode                                        reference code NT-XXXX-XXXX-XXXX
    policy/       NotificationVisibility, NotificationReader                    who may see a notification (pure)
  application/
    command/      NotificationCommands                                    writes: tx, outbox, AOP stack
    query/        NotificationQueries, ListNotificationsQuery, NotificationAccess     reads: read-only tx, views
    port/         NotificationRepository, NotificationStatsRepository, NotificationFilter
    view/         NotificationView, NotificationListItemView, NotificationStatsView
    mapper/       NotificationMapper
    validation/   NotificationContentValidator                            CommandValidator
  infrastructure/
    persistence/  JpaNotificationRepository, JpaNotificationStatsRepository     entities, native SQL, version, keyset
    messaging/    NotificationStatsProjection, NotificationStatsRebuilder       EventHandler + ReadModelRebuilder
  web/
    rest/         NotificationController, NotificationContentRequest, NotificationPage
resources/
  META-INF/spring/...AutoConfiguration.imports   registers NotificationModule
```

Skipped on purpose (no content yet): `infrastructure/client/` (the module calls no external service). Every
sub-package exists once it holds a class; ArchUnit enforces the layer rules
(`businessDomainIsFrameworkFree`, `businessApplicationDoesNotDependOnAdapters`, `businessWebStaysThin`,
`nothingDependsOnBusinessWeb`).

Use-case classes (decision T16): `<Aggregate>Commands` for writes and `<Aggregate>Queries` for reads. A use case
that grows large or distinct gets its own class named after it (`PublishNotification`, `SearchNotifications`) in the same
sub-package. Never one `<Aggregate>Service` for everything. These classes are the only place for
`@Transactional` and the AOP annotations.

## Which seam is where

| Seam | Where in this module |
| --- | --- |
| `RequestContext` first parameter | every public method of `NotificationCommands` / `NotificationQueries` |
| Validation pipeline (validate-all) | `NotificationContentValidator`, run by `NotificationCommands.create/update` |
| `@RequiresPermission` | every use case (`notification:read`, `notification:manage`) |
| Data-dependent authorization | `NotificationAccess` + `NotificationVisibility`: STAFF / draft notifications are 404 for readers who may not see them |
| `@RateLimited` | controller `createNotification` (30 per minute per actor) |
| `@Idempotent` | `publish`, key = notification code + `Idempotency-Key` header |
| `@Transactional` + `@Audited` | every write; audit actions `notification.created/updated/published/archived` |
| `@Observed` | every use case (`notification.create`, `notification.list`, ...) |
| Transactional outbox | `publish` appends `notification.published` v1 in the same transaction |
| Native SQL + optimistic lock | `JdbcNotificationRepository.update`: `WHERE id = :id AND version = :expectedVersion` |
| ETag / If-Match | `NotificationController` (`ETag: "<version>"`; stale `If-Match` = 412 `NOTIFICATION_VERSION_MISMATCH`) |
| Keyset pagination + opaque cursor | `JdbcNotificationRepository.page` (`created_at DESC, id DESC`), REST `first/after` |
| Reference code | `NotificationCode` over `ReferenceCode` / `ReferenceCodeGenerator` (trellis-common) |
| Read model, Java consumer | `NotificationStatsProjection` (consumer `notification-stats-projection`) -> `notification_stats` |
| Read model rebuild | `NotificationStatsRebuilder` (`POST /api/ops/read-models/notification-stats/rebuild`) |
| Python consumer of the same event | the `notification-stats` worker in the `trellis-ai` repo (consumer `notification-stats`) -> `notification_stats_counter` |
| Error codes | `NotificationErrorCode` (`NOTIFICATION_NOT_FOUND`, `NOTIFICATION_INVALID_TRANSITION`, `NOTIFICATION_VERSION_MISMATCH`, `NOTIFICATION_INVALID_PRECONDITION`) |

## API

| REST | Notes |
| --- | --- |
| `POST /api/notifications` | 201, `Location`, `ETag` |
| `GET /api/notifications?first=&after=&audience=&query=` | `{items, nextCursor, hasNext}` |
| `GET /api/notifications/{code}` | `ETag` |
| `GET /api/notifications/{code}/stats` | `{publishCount, firstPublishedAt, lastPublishedAt}`; hidden or missing is 404 |
| `PUT /api/notifications/{code}` | `If-Match` required |
| `POST /api/notifications/{code}/publish` | optional `Idempotency-Key` |
| `POST /api/notifications/{code}/archive` | |

The detail screen reads the notice and its statistics with the two `GET`s by code. The contract is exported to
`contracts/openapi/openapi.json`.

Permissions and roles (seeded by `trellis-app/.../db/changelog/schema/notification/003-notification-roles.sql`; realm roles in `build-logic/docker/keycloak/trellis-realm.json`):
`notification-reader` -> `notification:read`; `staff` -> + `notification:read-staff`; `notification-admin` -> + `notification:manage`.
`notification-inbox:use` (`005-inbox-permission.sql`) goes to `learner`, `instructor`, `staff`,
`notification-reader`, `notification-admin` and `platform-admin`.

## Notification inbox

Each signed-in person has one inbox (`notification-inbox:use`). It is a second feature of the module, so its
`domain/` and `application/` classes sit under `inbox/`. Another module puts items in it only by appending
`notification.inbox-delivery.requested` (`InboxDeliveryRequestedV1`) to its outbox.

| REST | Notes |
| --- | --- |
| `GET /api/notification-inbox/items?first=&after=&unread=&kind=` | the caller's items, newest first, with `loadedAt`: server time from before they were read |
| `GET /api/notification-inbox/unread-count` | `{count, hasMore}`; counting stops at 100 |
| `PUT /api/notification-inbox/items/{itemId}/read` | 204, repeatable; someone else's item is 404 `INBOX_ITEM_NOT_FOUND` |
| `PUT /api/notification-inbox/read-until` `{at}` | 204; `at` is the `loadedAt` of the list page the caller saw, so an item that arrived later stays unread |

`GET /api/notification-inbox/stream` (`text/event-stream`) sends `event: inbox-changed` with
`{unreadCount, hasMore}` when the stream opens and after every change, never an item: the client reads the
list. A comment every 25 s keeps it alive, it closes when the access token expires, and one person holds at
most 5 per instance (opening a sixth closes the oldest). The writing transaction runs `pg_notify`, and each instance's
`LISTEN` connection wakes its own streams ([ADR 0016](../docs/adr/0016-live-inbox-signals.md)). A lost
signal is possible, so the client also re-reads the count on focus and every 60 s. Settings:
`trellis.notification-inbox.stream.*`.

Old items are not deleted. A `HAND_IN` item stays after the paper is graded; the grading producer marks it
read then (not built yet). Someone who joins a class late gets no items for work that had already opened.

## How to copy this module

1. Copy `trellis-notification/` to `<name>/` (one flat module directory per Gradle project, decision T25); rename packages `io.trellis.notification` ->
   `io.trellis.<name>` and the classes (`Notification*` -> `<Name>*`). Keep every sub-package (delete only the ones that
   would be empty, and say so in the README).
2. Add the module to `settings.gradle.kts` (`modules`) and as `implementation(project(":trellis-<name>"))`
   in `trellis-app/build.gradle.kts`.
3. Update `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and the
   `@ComponentScan` packages of `<Name>Module`.
4. Liquibase: rewrite `trellis-app/src/main/resources/db/changelog/schema/<name>/001-<name>.sql` (changeset ids `trellis:<name>-NNN-...`) and include it
   at the end of `trellis-app/src/main/resources/db/changelog/db.changelog-schema.yaml`.
5. Permissions: rewrite `<Name>Permissions` (`<name>:<action>`) and map roles to them in
   `trellis-app/.../db/changelog/schema/<name>/002-<name>-roles.sql`. A permission no catalog declares fails startup where it is
   used; one that no role maps to is simply a 403 on every call.
6. Events: write `contracts/events/<type>/v1.schema.json` first, then the payload record in `api/event`, the
   topic in `trellis.setup.topics`, and regenerate the published contract packages
   (`build-logic/scripts/contracts/generate.sh`; see `docs/architecture/contracts.md`).
7. Export contracts and regenerate the packages: `./gradlew :trellis-app:exportApiContracts`, then
   `build-logic/scripts/contracts/generate.sh` and `pnpm build` in `contracts/packages/npm`. Commit the output.
8. Delete what the new module does not need (the read model, the rebuilder) rather than leaving dead copies.
9. Run `./gradlew build` (ArchUnit, context load, config classification, contract drift).

Tests (decision T5): only `NotificationFlowTest` in `trellis-app` (the template's reference flow: REST publish -> outbox ->
relay -> projection exactly once, idempotent replay, STAFF 404, REST stats). A copied module carries its own
feature tests for its rules, as AGENTS.md's testing policy says.

View mapping uses hand-written static `to<Target>` methods in application mapper classes. Entity-to-view mapping stays in infrastructure EntityMapper classes. REST response mapping lives in web/rest/mapper/<Aggregate>ResponseMapper.
