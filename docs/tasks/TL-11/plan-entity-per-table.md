# Plan: mỗi bảng một entity, mọi query đi qua entity và domain

Jira: [TL-11](https://tama-nguyen.atlassian.net/browse/TL-11) (task sở hữu nền tảng persistence;
liên quan [TL-128](https://tama-nguyen.atlassian.net/browse/TL-128) quản lý role và grant,
[TL-163](https://tama-nguyen.atlassian.net/browse/TL-163) gộp changelog).

> **Outcome** (checked against `origin/main`, 2026-12-15)
> Done: merged with PR 12 (`510b9db`): an entity per table (`49ea315`, `7e2e938`, `1aa2980`),
> Long IDs for platform rows (`d22dc24`), the guardrail (`741580d`). Event ids stay UUIDv7.

- Trạng thái: **đã triển khai trên branch `feat/TL-163-single-active-session` (PR #12), phần event id của envelope được owner chốt giữ UUIDv7 (xem "Bỏ UUID").** Codex bắt đầu, Claude hoàn tất.
- Baseline: branch `feat/TL-163-single-active-session`, **sau** các commit gộp changelog thành
  baseline (`refactor(db)!: consolidate ...`). Không bắt đầu trước khi các commit đó có trên branch.

## 1. Quyết định của owner

1. **Mỗi bảng trong DB có một entity JPA** nằm trong module sở hữu bảng đó.
2. **Mọi query đi qua entity rồi map sang domain.** Không còn repository nào đọc/ghi bằng
   `JdbcClient` và map cột bằng tay.
3. **`role`, `role_permission`, `role_grant` thuộc module identity.** Domain, entity, repository,
   use case và changeset của chúng chuyển về `trellis-identity`.
4. **Bỏ ngoại lệ trong ADR 0004.** Ngoại lệ đó cho outbox, inbox, idempotency, audit, role grant,
   keyset và `GrantPredicate` dùng `JdbcClient`. Sửa thẳng ADR 0004, không thêm ADR mới.
5. **Quy tắc giữ nguyên từ ADR 0004:**
   - SQL luôn là native: `@Query(nativeQuery = true)` hoặc `EntityManager.createNativeQuery(sql, XxxEntity.class)`. Không dùng JPQL.
   - Khoá dòng viết `FOR UPDATE` ngay trong câu SQL.
   - Enum bind dạng text.
   - Entity không quan hệ chéo aggregate.

## 2. Hiện trạng (rà ngày 2026-12-13, HEAD `35438ee`)

25 bảng; 16 bảng đã có entity. 9 bảng chưa có:

| Bảng | DDL đang ở | Code đang truy cập bằng `JdbcClient` | Module đích |
| --- | --- | --- | --- |
| `role`, `role_permission`, `role_grant` | `trellis-platform` (`platform/security`) | `JdbcRoleGrantStore`, `StoredPermissionResolver`, `RolePermissionVerifier`, `sql/GrantPredicate` | **trellis-identity** |
| `security_event` | `trellis-platform` | `SecurityEventRecorder` | trellis-platform (D1) |
| `audit_event` | `trellis-platform` | `JdbcAuditRecorder`, `JdbcAuditEventStore` | trellis-platform |
| `idempotency_record` | `trellis-platform` | `JdbcIdempotencyStore` | trellis-platform |
| `outbox_event` | `trellis-platform-events` | `JdbcOutboxWriter`, `OutboxRelay`, `OutboxMaintenance` | trellis-platform-events |
| `processed_event` | `trellis-platform-events` | `JdbcInboxGuard`, `OutboxMaintenance` | trellis-platform-events |
| `notification_stats` | `trellis-notification` | `JdbcNotificationStatsRepository` | trellis-notification |

Bảng đã có entity nhưng vẫn có query map tay qua `JdbcClient`:

- `CourseListQuery` + `JpaCourseRepository`: keyset kèm `GrantPredicate`.
- `NotificationListQuery` + `JpaNotificationRepository`: keyset.
- `JpaVideoLearnerRepository`.

**Ngoại lệ duy nhất: `notification_stats_counter`** (owner chốt 2026-12-13). Bảng thứ 26 này do worker
Python `notification-stats` sở hữu: worker đọc/ghi, không có dòng Java nào chạm vào, backend chỉ tạo bảng
(`IF NOT EXISTS`, vì worker tự tạo cùng DDL từ bản dev của nó) để database dùng chung có sẵn bảng. Entity cho
bảng này chỉ map một bảng Java không bao giờ truy vấn. Ngoại lệ được ghi cạnh lý do ở
`PersistenceGuardrailTest.TABLES_WITHOUT_ENTITY` và trong ADR 0004; mọi bảng khác thiếu entity làm test đỏ,
và ngoại lệ thừa (bảng đã có entity) cũng làm test đỏ.

Hạ tầng dùng chung: `platform/persistence/keyset/{KeysetQuery,FilteredSelect}` và
`platform/persistence/jdbc/JdbcSupport`.

Use case và controller role grant đang nằm ở `trellis-app`:

- `app/platform/RoleGrantController`;
- `app/platform/application/usecase/rolegrant/{GrantRole,ListRoleGrants,RevokeRoleGrant}UseCase`;
- `app/platform/dto/rolegrant/*`.

Audit search cũng ở đó: `AuditEventController`, `SearchAuditEventsUseCase`.

## 3. Thiết kế đích

### 3.1 Vị trí entity

| Module | Package entity |
| --- | --- |
| Business module (identity, notification, learning-content) | `..infrastructure.persistence..` như hiện tại |
| trellis-platform | `io.trellis.platform.<area>.persistence` (ví dụ `platform.audit.persistence`, `platform.aspect.idempotency.persistence`, `platform.security.audit.persistence`) |
| trellis-platform-events | `io.trellis.platform.events.persistence` |

- `trellis-platform` và `trellis-platform-events` thêm dependency `spring-boot-starter-data-jpa`.
- `PersistenceConfiguration` đã scan `io.trellis`, nên không cần `@EntityScan` thêm.
- ArchUnit `jpaStaysInPersistenceAdapters` mở rộng cho các package platform ở bảng trên.

### 3.2 Phân quyền về identity (lớn nhất)

**identity sở hữu:**

- **domain** `identity/domain/authorization/`: `Role`, `RoleGrant`, value object `GrantScope`, `GrantSubject`.
- **entity** `RoleEntity`, `RolePermissionEntity` (khoá ghép `@EmbeddedId`), `RoleGrantEntity` trong `infrastructure/persistence/authorization/`.
- **repository** Spring Data tương ứng và adapter cài port trong `application/port/`.
- **use case** chuyển từ `trellis-app`: `application/usecase/authorization/{GrantRole,ListRoleGrants,RevokeRoleGrant}UseCase`.
- **controller** `web/rest/RoleGrantController`, cùng DTO trong `web/rest/dto/authorization/`. Giữ nguyên path, payload và mã lỗi, để OpenAPI không đổi.
- **cài đặt `PermissionResolver`**: `StoredPermissionResolver` chuyển thành `infrastructure/security/StoredPermissionResolver` dùng repository.
- **`RolePermissionVerifier`**: kiểm tra lúc khởi động rằng `role_permission` chỉ chứa permission đã khai báo. Chuyển sang identity.

**platform chỉ giữ interface**, không biết tên bảng:

- `PermissionResolver` (đã có);
- `RoleGrantStore`: interface + `RoleGrant`/`RoleGrantFilter` nếu `trellis-app` hay module khác còn cần; nếu không thì xoá và để use case identity dùng port của chính nó;
- `AuthorizationService`.

Cùng kiểu với `DelegatedUserResolver` hiện có.

**`GrantPredicate` (D2):** đoạn SQL `EXISTS (... role_grant ... role_permission ...)` được chèn vào query list course. Đề xuất:

- chuyển sang `trellis-identity/api/authorization/GrantScopeSql` (chỉ là builder SQL, không Spring);
- learning-content gọi qua `api/` theo luật module;
- `CourseListQuery` vẫn là native SQL nhưng map kết quả về `CourseEntity`.

Không dùng cách "lấy danh sách id từ identity rồi `IN (...)`": phá keyset khi danh sách lớn.

**Seed role:**

- Bảng nằm ở changeset identity.
- Mỗi module vẫn giữ file seed role của mình. Tên file có thể là `<module>/NNN-<module>-roles.sql`, tuỳ layout baseline.
- Include sau baseline của identity.

### 3.3 Các bảng platform

| Bảng | Entity | Cách query |
| --- | --- | --- |
| `audit_event` | `AuditEventEntity` | Ghi: `save` trong transaction nghiệp vụ (giữ `MANDATORY`). Đọc: repository native, keyset map về entity → `AuditEventRecord` |
| `security_event` | `SecurityEventEntity` | Repository; vẫn chạy trong `REQUIRES_NEW` qua `TransactionTemplate` như hiện tại, ngoài transaction nghiệp vụ |
| `idempotency_record` | `IdempotencyRecordEntity` (khoá `(scope, idem_key)`) | Native `INSERT ... ON CONFLICT` / `UPDATE` qua `@Query`, kết quả map entity |
| `outbox_event` | `OutboxEventEntity` | Ghi: `save` (`MANDATORY`). Relay: native `SELECT ... FOR UPDATE SKIP LOCKED LIMIT n` trả entity; cập nhật hàng loạt bằng native `@Modifying` |
| `processed_event` | `ProcessedEventEntity` | Native `INSERT ... ON CONFLICT DO NOTHING` |
| `notification_stats` | `NotificationStatsEntity` | Repository; upsert native |

**Hiệu năng (bắt buộc giữ):**

- Relay và dọn dẹp chạy theo lô: `clearAutomatically = true` trên `@Modifying`, hoặc `entityManager.clear()` sau mỗi lô, để persistence context không phình.
- Không bật lazy loading chéo.
- Không đổi số câu SQL mỗi lô so với hiện tại, trừ khi có lý do ghi trong commit.

### 3.4 Keyset và list query

- `KeysetQuery` và `FilteredSelect` vẫn sinh SQL native có cursor, nhưng thực thi qua
  `EntityManager.createNativeQuery(sql, XxxEntity.class)` trong adapter `infrastructure/persistence`,
  rồi map entity → domain/view.
- `JdbcSupport` chỉ còn các hàm không gắn `JdbcClient` (`identifier`, `requireUpdated`), hoặc chuyển
  sang tiện ích JPA tương đương.
- Áp dụng cho `CourseListQuery`, `NotificationListQuery`, `JdbcAuditEventStore`, list role grant.

### 3.5 Luật mới

- **ArchUnit:** cấm `org.springframework.jdbc.core.simple.JdbcClient` và `JdbcTemplate` trong `src/main`. Ngoại lệ duy nhất là code của setup job, nếu thật sự cần; mỗi ngoại lệ ghi lý do. Đặt tên rule để báo lỗi rõ.
- **ArchUnit:** mỗi bảng trong changelog có một `@Table(name = ...)`. Nếu khó làm bằng ArchUnit thì viết test guardrail đọc các file `db/changelog/**/*.sql`, như `ConfigClassificationTest`.

## 4. Changeset (layout sau khi gộp baseline)

- `role`, `role_permission`, `role_grant` chuyển khỏi baseline platform security sang một file
  identity mới, ví dụ `identity/00N-authorization.sql`.
  - Giữ nguyên định nghĩa cột, ràng buộc, comment.
  - Id changeset theo quy ước `identity-00N-...`.
- `security_event`, `audit_event`, `idempotency_record` ở lại platform; `outbox_event`, `processed_event`
  ở lại platform-events; `notification_stats` ở lại notification.
- Thứ tự include trong `db.changelog-schema.yaml`: platform → **identity (gồm authorization)** →
  notification → learning-content. Các file seed role của từng module include sau identity.
- Seed role của platform (`platform-roles`) chuyển sang identity.
- Seed dev (user dev, grant dev) giữ trong changelog dev.
- Sửa thẳng các file baseline: schema chưa deploy ở đâu. Sau khi sửa:
  - reset lại DB local trellis (chỉ `trellis-postgres-1`);
  - so sánh `pg_dump --schema-only` trước và sau, khác biệt chỉ được là vị trí file và id changeset.

## 5. Tài liệu cần sửa

- **ADR 0004:** bỏ bảng "Stays on JdbcClient" và mọi câu cho phép `JdbcClient`. Thay bằng: mỗi bảng một entity trong module sở hữu; mọi query native đi qua repository/EntityManager và map về entity rồi domain. Ghi ngày 2026-12-13 và lý do (owner: quản lý, bảo trì, phát triển dễ hơn).
- **AGENTS.md mục Java "SQL is always native and always visible", "Module map"** (`trellis-platform` không còn "JdbcSupport ... platform stores"), và các chỗ nhắc "JdbcClient for keyset pages and platform stores".
- **`docs/architecture/backend.md`, `docs/guide/new-module.md`** và template module mới.
- **`docs/how/breaking-changes.md`:** reset DB local; bảng role chuyển module (không đổi API).
- **`docs/tasks/TL-11/README.md`:** thêm dòng cho plan này và các SHA.

## 6. Thứ tự commit

Mỗi commit một chủ đề và **ít nhất 5 file**. Mỗi commit phải compile và qua test module; HEAD cuối qua
`./gradlew build --rerun-tasks`.

| # | Commit | Nội dung |
| --- | --- | --- |
| 1 | `refactor(platform): persist audit, security and idempotency records through entities` | Entity + repository + chuyển `JdbcAuditRecorder`, `JdbcAuditEventStore`, `SecurityEventRecorder`, `JdbcIdempotencyStore`; dependency JPA cho platform; mở rộng rule ArchUnit vị trí entity |
| 2 | `refactor(platform-events): persist the outbox and inbox through entities` | `OutboxEventEntity`, `ProcessedEventEntity`, writer, relay, maintenance, inbox guard |
| 3 | `refactor(identity)!: own roles, permissions and grants` | Changeset chuyển sang identity, domain, entity, repository, `StoredPermissionResolver`, `RolePermissionVerifier`; platform chỉ còn interface |
| 4 | `refactor(identity): move role grant administration into identity` | Use case, controller, DTO từ `trellis-app` sang identity; `GrantScopeSql` ở `identity/api`; OpenAPI không đổi (`checkApiContracts` phải qua) |
| 5 | `refactor(persistence): run keyset list queries through entities` | `KeysetQuery`/`FilteredSelect` qua `EntityManager`, `CourseListQuery`, `NotificationListQuery`, `JpaVideoLearnerRepository`, `notification_stats` |
| 6 | `build(architecture)!: forbid JdbcClient and require an entity per table` | Rule ArchUnit, test guardrail bảng–entity, ADR 0004, AGENTS.md, guide, template, breaking-changes, README TL-11 |

## 7. Kiểm tra

- JDK 21, Docker. Chạy lần lượt: `./gradlew spotlessApply`, test module, rồi `./gradlew build --rerun-tasks`.
- Bộ test bắt buộc phải xanh, không được nới assertion:
  - `ArchitectureTest`, `ContextLoadTest`, `ConfigClassificationTest`, `AspectOrderingTest`;
  - `NotificationFlowTest` (outbox → relay → projection đúng một lần);
  - `EnvelopeContractTest`;
  - test phân quyền và security remediation (role grant, course authorization);
  - `SingleActiveSessionNativeTest`, `NativeAuthenticationTest`.
- So sánh `pg_dump --schema-only` trước và sau (mục 4).
- Gọi tay `POST/GET/DELETE` role grant và list course với token test; kết quả giống trước khi sửa.

## 8. Quyết định cần owner chốt

| # | Câu hỏi | Đề xuất |
| --- | --- | --- |
| D1 | `security_event` ở platform hay identity? | Platform: nó ghi kết quả bảo mật của mọi module (course, notification, video), không chỉ đăng nhập |
| D2 | Lọc list theo grant: giữ đoạn SQL `EXISTS` (chủ sở hữu là identity, public qua `api/`) hay lấy danh sách id từ identity rồi `IN (...)`? | Giữ đoạn SQL; danh sách id phá keyset khi lớn |
| D3 | Cấm `JdbcClient` tuyệt đối, hay chừa ngoại lệ cho setup job? | Cấm trong `src/main`; chỉ chừa nếu Codex tìm thấy chỗ không thay được, kèm lý do |

## 9. Kết quả triển khai (2026-12-13)

| # | Commit | Ghi chú lệch so với §6 |
| --- | --- | --- |
| 1 | `7e2e938` platform: audit, security, idempotency qua entity | đúng kế hoạch |
| 2 | `49ea315` platform-events: outbox, inbox qua entity | đúng kế hoạch |
| 3 | `165c895` identity sở hữu role, permission, grant | gộp luôn đổi `role.id` sang Long (quyết định bỏ UUID); seed role tìm theo tên |
| 4 | `24a3e70` role grant administration chuyển sang identity | `GrantPredicate` thành `identity/api/authorization/GrantScopeSql`; `PageSize` sang `trellis-common`; mã lỗi grant sang `IdentityErrorCode` giữ nguyên tên; `checkApiContracts` qua không cần export lại |
| 5 | `1aa2980` notification_stats qua entity | keyset (`CourseListQuery`, `NotificationListQuery`, role grant, audit) đã chạy qua `EntityManager` + entity từ trước, nên commit này chỉ còn `notification_stats` và dọn `JdbcSupport` |
| 6 | `741580d` cấm `JdbcClient`, mỗi bảng một entity | `PersistenceGuardrailTest`, ADR 0004 viết lại, AGENTS và guide |
| 7 | `d22dc24` Long cho role và bản ghi platform | xem mục "Bỏ UUID" |

D1, D2, D3 theo đề xuất. Với D3: không còn `JdbcClient`/`JdbcTemplate` trong `src/main` và không cần ngoại lệ;
`PostgresAdvisoryLockProvider` dùng `DataSource` thô cho advisory lock theo session (không đụng bảng nào), nên
không thuộc luật này.

## Bỏ UUID

**Quyết định của owner (2026-12-13):** dự án không dùng UUID nữa. Mọi định danh lưu trong database là `BIGINT`
lấy từ sequence do chính cột sở hữu (cột identity, hoặc `DEFAULT nextval(...)` với sequence `OWNED BY`, increment 1,
khớp ADR 0004). Id mới trên wire là chuỗi thập phân theo ADR 0004; chỗ nào đã là int64 thì giữ.

### Đã làm (commit `165c895`, `d22dc24`)

| Mục | Trước | Sau |
| --- | --- | --- |
| `role.id`, `role_permission.role_id`, `role_grant.role_id` | UUID, seed dùng id cố định | `BIGINT`, `role_id_seq`; seed `INSERT ... SELECT` tìm role theo tên (`tenant_id IS NULL AND name = ...`) ở identity, notification, learning-content, template module mới và `new-module.md` |
| `security_event.id` | UUID do recorder sinh | `BIGINT GENERATED ALWAYS AS IDENTITY`, `SecurityEventEntity` dùng `IDENTITY` |
| `audit_event.event_id` | cột UUID riêng, unique | bỏ cột; `id` (identity) chính là event id. `AuditEventView.eventId` giữ lại cho OpenAPI nhưng là chuỗi thập phân bằng `id` (kiểu đổi `uuid` -> `string`). Đề xuất sau này: bỏ hẳn `eventId` khỏi view vì trùng `id` |
| `identity_mail_job.lease_id` | UUID | bỏ cột. Mỗi lần claim tăng `attempts`, nên `attempts` là fencing token: `complete` chỉ khớp `id` + `attempts` của claim mới nhất. `IdentityMailClaim(id, attempt, ...)`. Đơn giản hơn lease Long vì không cần sequence |
| `prepare-principal-mapping.sql` `mapping_key` | UUID | `BIGINT` do operator chọn cho lần chạy (bảng tạm, không lưu) |

Sửa thẳng changeset baseline (ADR 0010; schema chưa deploy): `identity/004`, `006`, `007`, `008`, `009`,
`platform/aop/001`, `platform/security/003`, `notification/003`, `learning-content/005`. Local DB `trellis`
trong `trellis-postgres-1` đã reset (`DROP SCHEMA public CASCADE; CREATE SCHEMA public;`) và dựng lại bằng setup
job. `pg_dump --schema-only` trước/sau chỉ khác đúng các điểm trên (kiểu cột, `role_id_seq`, identity của
`security_event`, bỏ `event_id`, `lease_id` và `uq_audit_event_event_id`).

### Quyết định: event id của envelope giữ UUIDv7 (owner, 2026-12-13)

`outbox_event.event_id`, `processed_event.event_id`, `EventEnvelope.eventId`, `OutboundEvent`, `InboxGuard`,
`DeadLetterPublisher`, `contracts/events/envelope.schema.json` và phía Python (`trellis_events`, inbox,
`contracts-snapshot`) **giữ nguyên UUIDv7**. Đây là ngoại lệ có tên của quy tắc "không UUID cho id bản ghi",
cùng với correlation id và `Idempotency-Key`.

Lý do:

- `eventId` là khoá dedupe của consumer, nên không bao giờ được lặp lại giữa các producer hay sau khi reset hoặc
  restore database.
- Một Long lấy từ sequence của outbox sẽ bắt đầu lại sau reset, consumer sẽ âm thầm bỏ event mới vì tưởng trùng
  với event cũ.
- Đổi kiểu sẽ phá contract đã publish `contracts-v0.1.0-rc.1` (`eventId` là `string`, `format: uuid`).

Hệ quả: không còn việc "đổi event id sang Long" (phương án (a)/(b) trước đây bị huỷ). Hàng outbox vẫn có `id` Long
riêng; chỉ định danh sự kiện là UUID. Chỉ phần audit API (`AuditEventView.eventId` thành chuỗi thập phân) đổi
contract OpenAPI, nên cần một bản contract mới để consumer nhận.

### Ngoài phạm vi, chỉ liệt kê (không sửa)

| Nơi | Dùng | Phân loại |
| --- | --- | --- |
| `RequestContext`, `CorrelationIdFilter`, `SecurityProblemMapper`, `AspectContexts`, `EventDispatcher` (`UuidV7`) | correlation id | token request mờ đục, không phải khóa DB |
| `Idempotency-Key` (header, `IdempotencyRecordKey`), test `UUID.randomUUID()` làm key/subject | idempotency key, subject giả của test | token do client chọn |
| `DevPingService`, `DevOutboxController`, `DevPingHandler` | event id UUID, aggregate id UUIDv7 của endpoint dev | bám theo envelope; giữ cùng event id |
| `StableId` + `contracts/testdata/stable-id.json`, `SharedVectorsTest` | UUIDv8 từ nội dung | chỉ dùng trong test chung với Python (`trellis_core.ids.stable_id`); không code production nào dùng. Đã nằm trong gói contract đã publish nên chưa xoá |
| `UuidV7` | còn dùng cho correlation id và event id outbox | giữ: cả hai là ngoại lệ có tên, không phải id bản ghi |
| trellis-ai: `trellis_core/ids.py` (`uuid7`, `stable_id`), inbox `event_id UUID` (`processed_event.dev.sql`, `inbox/*.py`), `Envelope.new` | consumer và công cụ test | giữ theo event id envelope |
| trellis-ai tests: `uuid.uuid4()` tên container/password, `str(uuid4())` làm idempotency key trong AGENTS | tên tạm, idempotency key | token mờ đục |
| trellis-web: `src/shared/lib/id.ts`, `PracticeModeWorkspace.tsx`, `e2e/.../native-lifecycle.spec.ts` | id phía browser, email test | token client, không phải id DB |
| `OidcPrincipalIdEncoder`, `EntityIdsTest`, `KeysetCursorValidationTest` | chuỗi UUID làm input không hợp lệ | dữ liệu test |
