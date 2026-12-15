# 0004. JPA entities for every table, native SQL through them

- Status: accepted; the "no foreign keys" rule is amended by [0013](0013-linked-principals-and-foreign-keys.md)
- Date: 2026-11-23, amended 2026-12-13
- Supersedes: the "no JPA" half of decision T10

## Context

T10 put every table behind native SQL on `JdbcClient`. It was never written down as an ADR; the only
record was a line in `ArchitectureTest.noJpa()`.

The cost showed up as the code grew. `JdbcAccountRepository` reached 317 lines for 18 methods, of which
roughly 110 lines are SQL and the rest is parameter binding repeated by hand plus a hand-written
`RowMapper`. Ten repositories and stores together are 1,287 lines. Simple lookups - find by id, find by
email, insert a row - cost as much to write and to read as the queries that are genuinely hard.

The first version of this decision moved business aggregates to JPA and left a list of exceptions on
`JdbcClient`: keyset pages, `GrantPredicate`, and the outbox, inbox, idempotency, audit and role-grant
stores. On 2026-12-13 the owner removed those exceptions: two ways of persisting made the code harder to
manage, maintain and extend, and each exception had a JPA form that kept its SQL (see Decision).

## Decision

**Every table has one JPA entity**, in the module that owns the table, and every statement against it is
native SQL run through that entity's Spring Data repository or through `EntityManager.createNativeQuery(sql,
XxxEntity.class)`. There is no `JdbcClient`, `JdbcTemplate` or hand-written `RowMapper` in `src/main`
(`PersistenceGuardrailTest.jdbcClientAndJdbcTemplateAreNotUsed`). The pieces that used to be exceptions:

| Was on `JdbcClient` | Now |
| --- | --- |
| Keyset pagination (`KeysetQuery`, signed cursors) | `KeysetQuery`/`FilteredSelect` still build the SQL and the signed cursor; the adapter runs it with `EntityManager.createNativeQuery(sql, XxxEntity.class)` and maps the entities. Spring Data's offset paging is still not used |
| `GrantPredicate` | `GrantScopeSql` in `identity/api/security`: identity owns `role_grant`, so identity publishes the `EXISTS` fragment and a business repository splices it into its own native query |
| Outbox, inbox | `OutboxEventEntity`, `ProcessedEventEntity` in `trellis-platform-events`; relay and purge keep `FOR UPDATE SKIP LOCKED` and bulk native `@Modifying` statements, with `clearAutomatically` so a batch does not grow the persistence context |
| Idempotency, audit, security events | `IdempotencyRecordEntity`, `AuditEventEntity`, `SecurityEventEntity` in `trellis-platform`; `security_event` stays in platform because it records the outcome for every module |
| `role`, `role_permission`, `role_grant` | `RoleEntity`, `RolePermissionEntity`, `RoleGrantEntity` in `trellis-identity`, which owns roles, permissions and grants; platform keeps only the `PermissionResolver` seam |
| `notification_stats` | `NotificationStatsEntity` in `trellis-notification` |

**The one table without an entity is `notification_stats_counter`.** The Python notification-stats worker
owns it: the worker reads and writes it, no Java code touches it, and the backend only creates it (with
`IF NOT EXISTS`, because the worker creates the same DDL from its own dev copy) so that a shared database has
the table. An entity would map a table Java never queries. The exception is named in
`PersistenceGuardrailTest.TABLES_WITHOUT_ENTITY` with this reason; any other table without an entity fails the
test, and so does a stale exception.

Entities live in `<module>/infrastructure/persistence` (grouped by capability in a multi-feature module: `persistence/course`, `persistence/video`), never in `domain`: the domain keeps its
immutable records, and a mapper converts. Platform modules, which have no domain layer, keep theirs in a
`persistence` package next to the store (`platform.audit.persistence`, `platform.events.persistence`, ...).
`jakarta.persistence` and `org.hibernate` are allowed only under `..infrastructure.persistence..` and those
platform packages, which `ArchitectureTest.jpaStaysInPersistenceAdapters()` enforces.

Every statement is **native SQL**: a `@Query` on a repository is always `nativeQuery = true`, and JPQL is not
used. The point of moving to JPA was to delete binding code, not to gain a second query language - the text in
the file stays the text the database runs, so it can be pasted into psql and explained as written. Two
consequences follow and are not optional: enum parameters are bound as text, because a native statement skips
Hibernate's enum conversion; and `@Lock` does not apply to a native query, so a row lock is written as
`FOR UPDATE` in the statement itself.

A native `@Modifying` statement is invisible to the persistence context. Any that can run while an entity of
the same table is loaded carries `flushAutomatically` and `clearAutomatically`, or a pending insert runs after
it and an already-loaded entity keeps a stale value for the rest of the transaction.

### Generated entity identifiers (supersedes assigned UUID entity IDs, 2026-11-27)

The seven identity/course/notification JPA entities use Java `Long` / PostgreSQL `BIGINT` row IDs.
Root IDs are database-generated with a per-table sequence and explicit SEQUENCE generator.
Both allocationSize and sequence increment remain 1; native defaults use that same sequence.
Increasing allocationSize while native defaults consume the sequence requires a separately verified
mixed-writer allocator design. Sequence gaps are normal and do not encode commit order.

Creation ports accept new-state data without an ID and return the saved aggregate. Repository
save receives a null root ID; use the returned managed entity. Persisted domain records keep non-null
IDs and remain framework-free. The password's shared user PK uses Persistable lifecycle tracking
so repository save inserts its assigned key. Preserve required flushes and constraint error
translation. Do not replace guarded/native updates, row locks or lease checks with unconditional save.

The benefit is a uniform repository creation API and smaller row keys, not removal of an existing
merge SELECT: direct persist already avoided that lookup. AllocationSize 1 incurs a nextval call
per generated root ID; no throughput improvement is claimed. Numeric IDs are predictable. A trusted
internal service key can select users, and enumeration is easier with sequential IDs: keep it
server-only, retain account-state checks, audit and resource authorization, and never use ID secrecy
as access control. This does not change the approved delegation policy.

EntityIds in trellis-common parses canonical positive decimal native/resource IDs. Actor and scope
fields remain strings; OIDC encoded namespaces remain unchanged. Newly exposed Long entity IDs use
decimal strings for JavaScript precision. Existing audit/role-grant numeric int64 responses are an
explicit compatibility exception outside this refactor. Public codes remain unchanged. Long
keyset IDs retain timestamp/ID ordering; incompatible signed cursor keys return INVALID_CURSOR.

The owner approved editing original Liquibase definitions and dropping the old local database
because this project has not deployed. Seeds allocate user IDs normally and resolve references by
unique email. The exception requires a fresh isolated PostgreSQL/Redis/Kafka/worker environment;
old actor quotas and originators must not survive ID reuse. Do not reset shared infrastructure or
bypass checksum failures. Shared/deployed migrations remain immutable and require a separate
compatible migration design. No database deletion is performed by this implementation.

### No UUID identifiers (owner decision, 2026-12-13)

The project no longer persists UUIDs as identifiers. Every table key and every id column is `BIGINT`, taken
from a sequence owned by its column (an identity column, or `DEFAULT nextval(...)` with the sequence
`OWNED BY`; increment 1). `role.id`, `role_permission.role_id` and `role_grant.role_id`, `security_event.id`
and `audit_event.id` (which is now the audit event's id: its separate UUID `event_id` column is gone) follow
this rule; seeds find a role by name, never by a fixed id. A job lease is fenced by the attempt counter
(`identity_mail_job.attempts`) instead of a UUID token, and the operator staging key of
`prepare-principal-mapping.sql` is a `BIGINT` chosen by the operator.

Not identifiers, and therefore out of this rule: correlation ids, trace ids and `Idempotency-Key` are opaque
request tokens chosen by clients or per request, and the browser-local ids of `trellis-web` are client
tokens.

**Named exception (owner decision, 2026-12-13): event ids stay UUIDv7.** `outbox_event.event_id`,
`processed_event.event_id` and the envelope `eventId` are technical tokens, not record ids. Consumers use
`eventId` as their dedupe key, so it must never repeat across producers or after a database reset or restore.
A Long taken from the outbox sequence restarts after a reset, and a consumer would silently drop new events as
duplicates of old ones. A UUIDv7 is also what `contracts-v0.1.0-rc.1` published, so keeping it breaks no
consumer. The outbox row itself still has a Long `id` from its own sequence; only the event identity is a UUID.
The rule is therefore: no UUID for a database record id; the allowed technical tokens are the event `eventId`,
correlation ids and `Idempotency-Key`.

Entity conventions, all mandatory:

- Class named `<Aggregate>Entity`, always with an explicit `@Table(name = ...)`. A table whose name is a SQL
  reserved word takes the plural (`users`), never quoting.
- Always an explicit `@Column(name = ...)`; never rely on an implicit naming strategy, so a column name
  in Java and in the changeset can be compared by eye.
- `@Enumerated(EnumType.STRING)`, never ORDINAL.
- No `@OneToMany`/`@ManyToOne` between aggregates: they reference each other by id. The schema carried no
  foreign keys by design; [ADR 0013](0013-linked-principals-and-foreign-keys.md) accepts them (not yet
  implemented in code at that commit).

Configuration, also mandatory:

| Property | Value | Why |
| --- | --- | --- |
| `spring.jpa.open-in-view` | `false` | Boot defaults it to true and warns. Leaving it on keeps a session open for the whole request, so lazy loading fires in the web layer - the thing `businessWebStaysThin` exists to prevent |
| `spring.jpa.hibernate.ddl-auto` | `validate` | Liquibase owns the schema. Validation turns an entity that disagrees with its table into a startup failure instead of a runtime error |
| `hibernate.jdbc.batch_size` | `50` | Batches inserts and updates |
| `hibernate.order_inserts`, `order_updates` | `true` | Required for batching to take effect |

## Amendment (2026-12-13): reads may skip the domain

Accepted by the owner on 2026-12-13. First applied to the auth-method settings flow; the other identity REST flows already fit it.

A read may go from the entity straight to an `application/view` record, without building a domain
object, when all of these hold:

- the use case only reads and enforces no business rule;
- authorization stays in the use case (`@RequiresPermission`, `@Transactional(readOnly = true)`), never in
  the adapter;
- the SQL is still native and runs through the entity's Spring Data repository, as above.

The use case is where the flow is read: validation, queries and composition are written in `execute`.
Mapping is not: it goes into hand-written mapper classes (owner decision, 2026-12-13). MapStruct and any
reflection-based mapper are rejected: the field-by-field copy stays visible, debuggable and checked by
the compiler.

- `application/mapper/<Aggregate>Mapper` is a `final` class with a private constructor and static
  `to<Target>(source...)` methods, one per source-to-target pair. It builds a response view from domain
  state or other views and is called by the use case.
- Entities never leave `infrastructure`, so the adapter maps entity to view through a package-private
  `<Aggregate>EntityMapper` in `infrastructure/persistence/<cap>/` (not "RowMapper": that wording is banned).
- A REST response record built from an application type is mapped in `web/rest/mapper/<Aggregate>ResponseMapper`, named apart from the application `<Aggregate>Mapper`.
- View and response records are plain data and carry no static `of`/`from` factories.

SQL always stays in the infrastructure adapter. The port is `<Aggregate>Queries` in `application/port`, its
methods return views from `application/view`, and the adapter is `Jpa<Aggregate>Queries` in
`infrastructure/persistence`. Queries page and join in the database: no loading all rows then paging in
memory, and no per-row lookup inside a loop (N+1); related data comes from one query or one batched query.
These two rules, with the ban on a catch-all `catch (Exception)` (throw a `TrellisException` with an
`ErrorCode`) and on magic numbers or strings, exist because of a familiar counter-example: a long
transaction-script use case that loads every row, pages in memory and looks up related rows per item.

Writes always go through the domain: load the aggregate, apply the transition, save. The write use case
maps the new state to its response through the same mapper.

## Consequences

- Simple lookups become a method signature with the statement next to it; what disappears is the parameter
  binding and the `RowMapper`, not the SQL.
- Hibernate joins the runtime of every deployable that maps an aggregate, and `ddl-auto=validate` means an
  entity that drifts from its table stops the application from starting. That is the intent.
- Persistence is written one way. A query that needs more than a repository method (keyset pages, a spliced
  fragment, a batch) is still native SQL in a text block next to its use, executed through the entity.
- `trellis-platform` and `trellis-platform-events` now depend on Spring Data JPA; they still have no servlet or
  GraphQL dependency.
- An entity plus a mapper is roughly 40 lines per aggregate that did not exist before. It replaces a larger
  amount of binding code, but it is not free.
- `package-info.java` is gone from the repository: it stated layer roles that ArchUnit already enforces, and a
  rule nobody can break silently is worth more than a comment nobody reads. A sub-package now exists once it
  holds a class, so the generator no longer creates empty ones.
- IDE warnings such as `Unable to resolve table 'account'` are unrelated to this decision: they come from
  IntelliJ having no data source attached, and native SQL inside `@Query(nativeQuery = true)` warns exactly
  the same way. `docs/guide/running.md` covers attaching one.
