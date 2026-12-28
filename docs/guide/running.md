# Chạy Trellis

Hướng dẫn chạy cả ba repo trên máy. Tài liệu này nằm ở repo backend vì stack local thuộc về nó
(quyết định T23); hai repo kia chỉ cần trỏ vào stack đang chạy.

| Repo | Thư mục | Chạy cái gì |
| --- | --- | --- |
| `trellis-backend` | `~/Documents/projects/trellis-lms/trellis-backend` | API Java, hạ tầng Docker, contract |
| `trellis-web` | `~/Documents/projects/trellis-lms/trellis-web` | giao diện Next.js, kiêm BFF |
| `trellis-ai` | `~/Documents/projects/trellis-lms/trellis-ai` | worker Kafka, RAG, SDK, CLI |

---

## 1. Cần cài gì

| Công cụ | Bản | Ghi chú |
| --- | --- | --- |
| JDK | **21** | JDK 26 làm hỏng Lombok và một số plugin. Dùng `mise` hoặc đặt `JAVA_HOME` tay. |
| Node | 22 | kèm `pnpm` |
| Python | 3.12 | kèm `uv` |
| Docker | có compose v2 ≥ 2.24 | `env_file: required` và `depends_on: required` cần bản này |

```bash
mise install            # đọc mise.toml của từng repo
```

Không dùng `mise` thì đặt tay mỗi lần mở terminal cho backend:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

---

## 2. Bật hạ tầng

Mọi thứ đi qua một script duy nhất, không gọi `docker compose` trực tiếp:

```bash
cd ~/Documents/projects/trellis-lms/trellis-backend
build-logic/scripts/dev/trellis-dev.sh up --profile full
```

`up` luôn build lại image backend/web trước khi chạy (cache Docker giữ cho lần build không đổi gì
vẫn nhanh), để không bao giờ chạy nhầm image cũ. Thêm `--no-build` nếu muốn dùng lại image có sẵn.

| Profile | Gồm |
| --- | --- |
| `minimal` | PostgreSQL |
| `app` | thêm backend, web, worker, job `setup` |
| `full` | thêm Kafka, Redis, MinIO, Mailpit, Keycloak, OTel Collector, Prometheus, Grafana, Tempo, Loki |
| `debug` | như `app`, mở cổng debug JDWP và debugpy |

Job `setup` chạy một lần rồi thoát 0: nó chạy Liquibase, tạo topic Kafka và tạo bucket MinIO. Các
service khác chờ nó xong mới khởi động.

```bash
build-logic/scripts/dev/trellis-dev.sh status   # trạng thái từng service
build-logic/scripts/dev/trellis-dev.sh ports    # bảng cổng kèm URL
build-logic/scripts/dev/trellis-dev.sh logs backend -f
build-logic/scripts/dev/trellis-dev.sh down     # dừng, giữ dữ liệu
build-logic/scripts/dev/trellis-dev.sh reset    # dừng và xoá sạch volume của slot này
```

### Cổng

| Service | Cổng | URL |
| --- | --- | --- |
| Backend API | 18080 | http://localhost:18080 |
| Backend actuator | 18081 | http://localhost:18081/actuator/health |
| Web | 13000 | http://localhost:13000 |
| PostgreSQL | 15432 | user/db `trellis` |
| Kafka | 19092 | |
| Redis | 16379 | |
| MinIO | 19000 / 19001 | console ở 19001 |
| Keycloak | 18180 | realm `trellis` |
| Mailpit SMTP / UI | 11025 / 18025 | http://localhost:18025 |
| Prometheus | 19090 | http://localhost:19090 |
| Grafana | 13300 | http://localhost:13300 |
| Tempo / Loki | 13200 / 13100 | đã cắm sẵn vào Grafana |
| OTLP gRPC / HTTP | 14317 / 14318 | |

Mỗi git worktree là một **slot** riêng: slot N cộng thêm N×1000 vào mọi cổng và dùng tên project
compose riêng, nên chạy song song nhiều nhánh được. `trellis-dev.sh slot` cho biết slot hiện tại.

---

### Stack dùng một lần cho QA

Khi QA bằng tay hoặc bằng trình duyệt, dùng `qa-stack.sh` thay vì tự bật container. Mỗi lần chạy tạo
một compose project riêng `trellis-qa-<ngẫu nhiên>`, chọn cổng trống, build jar backend từ code đang
có, và khi kết thúc (xong lệnh, lỗi hoặc Ctrl-C) thì xoá container, volume và image của riêng nó.
Các project compose khác không bị đụng tới.

```bash
build-logic/scripts/dev/qa-stack.sh                   # profile app, giữ tới khi Ctrl-C
build-logic/scripts/dev/qa-stack.sh --profile full    # thêm Kafka, Redis, Keycloak, Mailpit, ...
build-logic/scripts/dev/qa-stack.sh --profile full -- ./qa/run.sh   # xoá stack khi script thoát
```

Script in ra tên project và các URL. Lệnh đặt sau `--` nhận sẵn `TRELLIS_QA_PROJECT`,
`TRELLIS_BACKEND_URL`, `TRELLIS_DATABASE_URL`, `TRELLIS_KAFKA_BOOTSTRAP_SERVERS` và các biến
`TRELLIS_*_PORT`; tiến trình nó chạy nền (web, worker, provider giả) cũng bị dừng theo. Muốn cố định
một cổng thì đặt biến đó trước, ví dụ `TRELLIS_BACKEND_PORT=28080`. Biến riêng cho backend đặt ở
`build-logic/docker/env/.env.local`. `kill -9` script thì không dọn được: chạy
`build-logic/scripts/dev/trellis-dev.sh --project <tên project> reset --yes`.

## 2b. Tài khoản và mật khẩu của stack local

Toàn bộ giá trị dưới đây là **mặc định cho máy local**, nằm trong `build-logic/docker/compose.yml` và
`build-logic/docker/keycloak/trellis-realm.json`. Chúng cố tình yếu và cố tình được commit: stack chỉ
bind vào `127.0.0.1` (`TRELLIS_BIND`). **Không dùng lại ở bất kỳ môi trường nào khác** — mỗi môi trường
đặt giá trị riêng qua biến môi trường, xem `docs/architecture/configuration.md`.

| Dịch vụ | Cổng host | User | Mật khẩu | Biến để đổi |
| --- | --- | --- | --- | --- |
| PostgreSQL (`postgres-1`) | 15432 | `trellis` | `trellis` | `TRELLIS_DB_PASSWORD` |
| Keycloak admin console (`keycloak-1`) | 18180 | `admin` | `admin` | `TRELLIS_KEYCLOAK_ADMIN_PASSWORD` |
| Mailpit (`mailpit-1`) | 11025 / 18025 | — | — | `TRELLIS_MAILPIT_SMTP_PORT`, `TRELLIS_MAILPIT_HTTP_PORT` |
| MinIO API + console (`minio-1`) | 19000 / 19001 | `trellis` | `trellis-dev-secret` | `TRELLIS_MINIO_ROOT_PASSWORD` |
| Grafana (`grafana-1`) | 13300 | `admin` | `admin` | `TRELLIS_GRAFANA_ADMIN_PASSWORD` |
| Redis (`redis-1`) | 16379 | — | không đặt mật khẩu | — |
| Kafka (`kafka-1`) | 19092 | — | PLAINTEXT, không auth | — |
| Prometheus / Tempo / Loki / OTel | 19090 / 13200 / 13100 / 14317 | — | không auth | — |
| Backend (`backend-1`, profile `app`) | 18080 | — | native opaque token hoặc JWT Keycloak | — |

Grafana còn bật anonymous `Viewer`, nên mở `http://localhost:13300` là xem được dashboard mà không cần
đăng nhập; chỉ khi sửa dashboard mới phải dùng `admin`/`admin`.

### Tài khoản trong realm `trellis`

Ba user dev, client public `trellis-cli` (cho curl/CLI) và `trellis-web` (cho trình duyệt), **không có
client secret** vì cả hai là public client.

| User | Mật khẩu | Realm role | Permission nhận được |
| --- | --- | --- | --- |
| `reader` | `reader-dev` | `notification-reader` | `notification:read` |
| `staff` | `staff-dev` | `staff` | `notification:read`, `notification:read-staff` |
| `admin` | `admin-dev` | `notification-admin`, `platform-admin` | tất cả notification + `course:read`, `course:manage` |

## 2c. Dữ liệu mẫu

Khi `setup` chạy với profile `dev`, Liquibase (`db/changelog/data/dev/`) tạo sẵn học sinh, giáo viên,
lớp, mã mời, hộp thư, thông báo và hai tuần học video của `reader`. Thời gian tính theo lúc migration
chạy. Cả migration lẫn `seed` chỉ thêm dòng: email, lớp, video hay ngân hàng đã có thì giữ nguyên
(tài khoản trùng email không được xếp vào lớp mẫu). Tài khoản native thêm: `teacher@example.test` và các học sinh như `minhanh@example.test`,
`kenji@example.test`, mật khẩu chung `student-dev`; `vannam@` đã bị khoá, `maiphuong@` chưa xác thực email.

Ngân hàng câu hỏi và đề thi có đáp án mã hoá nên không chèn bằng SQL được. Sau khi backend chạy:

```bash
build-logic/scripts/dev/trellis-dev.sh seed                                      # cổng backend của slot này
build-logic/scripts/dev/trellis-dev.sh seed --base-url http://localhost:8080     # backend chạy từ source
```

Lệnh tạo dưới tài khoản `admin@example.test`, chạy lại không tạo trùng, và chỉ nhận `localhost` hoặc
`127.0.0.1`. Câu hỏi có ảnh cần MinIO (profile `full`); thiếu thì lệnh bỏ qua câu đó cùng đề chứa nó và
báo rõ, chạy lại khi MinIO đã bật để bổ sung.

## IDE: gắn data source, nếu không sẽ thấy hàng trăm cảnh báo SQL

IntelliJ phân giải tên bảng trong SQL bằng **data source**, không bằng entity. Chưa gắn thì mọi câu lệnh
native - kể cả trong `@Query(nativeQuery = true)` - đều bị gắn cờ `Unable to resolve table '...'`. Đây là
cảnh báo của IDE, không phải lỗi biên dịch, và `.idea/` nằm trong `.gitignore` nên mỗi máy phải tự làm một lần:

- **Database → + → Data Source → PostgreSQL**, host `localhost`, port `15432`, database/user/password
  `trellis` (stack local ở mục 2), hoặc
- **Data Source from DDL** trỏ vào `trellis-app/src/main/resources/db/changelog/**/*.sql` - chạy offline, không cần
  container, và luôn khớp schema trong repo.

### IntelliJ báo `Cannot resolve sequence 'course_id_seq'`

Chạy câu lệnh sau trong SQL Console của data source Trellis:

```sql
SELECT to_regclass('public.course_id_seq') AS course_sequence, data_type AS course_id_type
FROM information_schema.columns
WHERE table_schema = 'public' AND table_name = 'course' AND column_name = 'id';
```

- Sequence là `NULL` và `course.id` là `uuid` nghĩa là data source đang dùng schema cũ. Nhánh
  Long ID cần database local mới được khởi tạo bằng Liquibase. Xem các bước reset trong
  [hướng dẫn Long ID](long-entity-id-verification.md#owner-reset-before-using-the-old-local-stack).
- Nếu truy vấn trả về 0 dòng, kiểm tra tên database và việc chạy Liquibase.
- Khi kết quả là `course_id_seq` và `bigint`, chọn schema `public` trong data source rồi đồng bộ
  metadata bằng nút **Refresh** trong cửa sổ **Database**.

### Kiểm tra role và quyền

Bảng role → permission nằm trong PostgreSQL (`role_permission`), **không** trong Keycloak và cũng không
trong file cấu hình: Keycloak chỉ cấp role, backend quyết role đó làm được gì. Mỗi module seed phần của
mình bằng một changeset Liquibase (`trellis-app/.../db/changelog/schema/<module>/NNN-*-roles.sql`), chạy ở mọi môi trường. Thêm
module mới mà quên changeset đó thì mọi request của role liên quan trả 403.

```bash
TOKEN=$(curl -s -X POST http://localhost:18180/realms/trellis/protocol/openid-connect/token \
  -d grant_type=password -d client_id=trellis-cli -d username=admin -d password=admin-dev \
  | python3 -c 'import sys,json;print(json.load(sys.stdin)["access_token"])')
```

Vào thẳng Postgres:

```bash
docker exec -it trellis-postgres-1 psql -U trellis -d trellis
```

### Native email/password

Native account là đường mặc định; Keycloak ở trên là SSO option 2. Register gửi mail verify vào
Mailpit. Mở `http://localhost:18025`, lấy `token` trong link rồi verify trước khi login:

```bash
curl -i -X POST http://localhost:18080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"learner@example.test","password":"learner-dev","displayName":"Sample Learner"}'

curl -i -X POST http://localhost:18080/api/auth/verify-email \
  -H 'Content-Type: application/json' \
  -d '{"token":"tr_ac_..."}'

curl -s -X POST http://localhost:18080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"learner@example.test","password":"learner-dev"}'
```

Access token native bắt đầu bằng `tr_at_`, refresh token bằng `tr_rt_`; DB chỉ lưu SHA-256 hash.
Chưa nhận được link xác minh: `POST /api/auth/resend-verification` với `email` (luôn trả 202).
Forgot Password ở `/api/auth/forgot-password` luôn trả 202. Lấy code trong Mailpit rồi gửi
`email`, `code`, `newPassword` tới `/api/auth/reset-password`. Reset thành công revoke mọi session cũ.

### Đăng nhập Google trực tiếp

Backend tự xác thực với Google ([ADR 0025](../adr/0025-direct-google-sign-in.md)), không cần Keycloak.

1. Trong Google Cloud Console, tạo OAuth client loại **Web application** và thêm *Authorized redirect URI*
   `http://localhost:3000/api/auth/oauth` (route của web, không phải của backend). Web phải chạy ở cổng 3000.
2. Đặt biến môi trường trước khi chạy backend; không ghi secret vào file được commit:

```bash
export TRELLIS_GOOGLE_CLIENT_ID='<client-id>'
export TRELLIS_GOOGLE_CLIENT_SECRET='<client-secret>'
# Chỉ cần khi dùng URI khác mặc định của profile dev; nhiều giá trị cách nhau bằng dấu phẩy.
export TRELLIS_GOOGLE_REDIRECT_URIS='http://localhost:3000/api/auth/oauth'
# Tuỳ chọn: không dùng Keycloak.
export TRELLIS_EXTERNAL_JWT_ENABLED=false
./gradlew :trellis-app:bootRun
```

   Chạy bằng container thì đặt các biến này trong `build-logic/docker/.env`; compose không có giá trị mặc
   định cho redirect URI.
3. Quản trị viên bật công tắc: `GET /api/admin/settings/auth-methods` để lấy `revision`, rồi `PUT` cùng
   đường dẫn với `{"password": true, "google": true, "expectedRevision": <revision>, "reason": "..."}`.

Thiếu một trong client id / secret, hoặc thiếu redirect URI, thì ứng dụng không khởi động.

## 3. Chạy backend

Profile `app` và `full` đã chạy sẵn backend trong container. Khi sửa code thì chạy từ source:

```bash
cd ~/Documents/projects/trellis-lms/trellis-backend
build-logic/scripts/dev/trellis-dev.sh up --profile full
./gradlew :trellis-app:bootRun          # API :8080, actuator :8081
```

Chạy từ source thì cổng là 8080 và 8081, không phải 18080 và 18081 — 1xxxx là cổng của container.

Job setup chạy một lần rồi thoát (Liquibase, topic, bucket):

```bash
TRELLIS_SETUP_ENABLED=true SPRING_MAIN_WEB_APPLICATION_TYPE=none ./gradlew :trellis-app:bootRun
```

Job setup tự tắt `statement_timeout` (mặc định 15s cho ứng dụng) nên migration dài không bị cắt; không cần
đặt `TRELLIS_DB_STATEMENT_TIMEOUT` (xem `docs/guide/rate-limiting.md`).

---

## 4. Chạy web

Không cần backend, dùng mock trong trình duyệt:

```bash
cd ~/Documents/projects/trellis-lms/trellis-web
pnpm install
pnpm dev                      # http://localhost:3000 → chuyển hướng sang /vi
```

Chạy với backend thật:

```bash
TRELLIS_BACKEND_URL=http://localhost:18080 pnpm dev
```

Trình duyệt luôn gọi `/api/*` của chính Next.js; server này mới chuyển tiếp sang backend. Nhờ vậy
token không bao giờ xuống trình duyệt. Biến `NEXT_PUBLIC_MOCK_DOMAINS` nhận `true`, `false`, hoặc
danh sách domain cách nhau bằng dấu phẩy, ví dụ `auth,notification`, để mock từng phần.

---

## 5. Chạy worker và RAG

```bash
cd ~/Documents/projects/trellis-lms/trellis-ai
uv sync
uv run trellis --help
uv run trellis rag --help
```

Chạy worker với Kafka và Postgres của stack:

```bash
export TRELLIS_EVENTS_TRANSPORT=kafka
export TRELLIS_KAFKA_BOOTSTRAP_SERVERS=localhost:19092
export TRELLIS_DATABASE_URL=postgresql://trellis:trellis@localhost:15432/trellis
uv run trellis worker run notification-stats
```

Worker mở sẵn endpoint kiểm tra sức khoẻ: `/health/live`, `/health/ready`, `/metrics`.

```bash
uv run trellis worker health notification-stats     # exit 0 nếu ready
```

Chạy không cần Kafka:

```bash
TRELLIS_EVENTS_TRANSPORT=inmemory uv run trellis worker run notification-stats \
  --input ../trellis-backend/contracts/examples/notification.published.v1.json
```

---

## 6. Gọi thử API

Lấy token từ Keycloak (realm `trellis`, client `trellis-cli`; tài khoản dev: `reader`, `staff`,
`admin`, mật khẩu là `<tên>-dev`):

```bash
TOKEN=$(curl -s -X POST http://localhost:18180/realms/trellis/protocol/openid-connect/token \
  -d grant_type=password -d client_id=trellis-cli -d username=admin -d password=admin-dev \
  | python3 -c 'import sys,json;print(json.load(sys.stdin)["access_token"])')
```

Token này dùng được cho **cả hai cách chạy backend**: chạy từ source ở cổng 8080, và chạy trong
container ở cổng 18080. Lý do: Keycloak được cấu hình phát token với issuer là
`http://localhost:18180/realms/trellis` (`KC_HOSTNAME` trong compose), còn backend trong container
kiểm tra đúng chuỗi issuer đó nhưng lấy khoá qua mạng docker
(`TRELLIS_OIDC_JWK_SET_URI=http://keycloak:8080/...`). Nếu để backend tự suy khoá từ issuer thì nó
sẽ gọi `localhost` của chính container và hỏng.

```bash
# Tạo notification
curl -s -X POST http://localhost:8080/api/notifications \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"title":"Hello","body":"First notification.","audience":"ALL","severity":"INFO"}'

# Publish: ETag của bản vừa tạo là "1"; Idempotency-Key cho phép gửi lại an toàn
curl -s -X POST http://localhost:8080/api/notifications/NT-XXXX-XXXX-XXXX/publish \
  -H "Authorization: Bearer $TOKEN" -H 'If-Match: "1"' -H 'Idempotency-Key: demo-1'

# Thống kê publish
curl -s http://localhost:8080/api/notifications/NT-XXXX-XXXX-XXXX/stats \
  -H "Authorization: Bearer $TOKEN"
```

Kiểm tra event đã chạy hết đường:

```bash
docker exec trellis-postgres psql -U trellis -d trellis \
  -c "select event_type, status from outbox_event order by id desc limit 5;"
docker exec trellis-postgres psql -U trellis -d trellis \
  -c "select * from notification_stats;"
```

Quan sát: Prometheus ở 19090, Grafana ở 13300 (đã cắm Tempo cho trace và Loki cho log).

---

## 7. Lệnh kiểm tra trước khi tạo merge request

```bash
cd ~/Documents/projects/trellis-lms/trellis-backend
./gradlew build spotlessCheck
```

```bash
cd ~/Documents/projects/trellis-lms/trellis-web
pnpm typecheck && pnpm lint && pnpm test && pnpm i18n:check && pnpm build && pnpm budget:check
```

```bash
cd ~/Documents/projects/trellis-lms/trellis-ai
uv lock --check && uv run ruff check && uv run mypy && uv run pytest
uv run pytest -m integration        # cần Docker, tự bật container riêng
```

### Reverse proxy cho thử thách trực tiếp

Trình duyệt nối thẳng WebSocket tới backend tại `/ws/live-challenges/{id}` (ADR 0023). Proxy đứng trước cần:

- chuyển tiếp yêu cầu nâng cấp (`Upgrade`, `Connection`) bằng HTTP/1.1, giữ nguyên `Origin` và
  `Sec-WebSocket-Protocol`, và không ghi header sau vào log vì nó chứa vé;
- cho kết nối im lặng sống lâu hơn 30 giây (server ping mỗi 10 giây) và không đệm dữ liệu;
- khi chạy nhiều instance, đưa cùng một phòng tới cùng một instance, ví dụ băm nhất quán theo đường dẫn.

Đặt `TRELLIS_LIVE_CHALLENGE_PUBLIC_URL` (địa chỉ `wss://` mà trình duyệt dùng) và
`TRELLIS_LIVE_CHALLENGE_ORIGINS` (các origin của web). Danh sách origin trống thì mọi kết nối bị từ chối.

### Tắt và bật lại một khu tính năng

Ba khu có công tắc ở server: lớp học (`TRELLIS_FEATURE_CLASSES`), đề thi (`TRELLIS_FEATURE_EXAMS`) và
phần tự học (`TRELLIS_FEATURE_MY_LEARNING`). Mặc định đều bật.

1. Đặt biến bằng `false` trong môi trường của backend, trên mọi instance.
2. Khởi động lại backend (cờ chỉ đọc lúc khởi động).
3. Kiểm tra `GET /api/app-config`: cờ tương ứng (`classes`, `exams`, `myLearning`) là `false` (web có
   thể giữ bản cũ tối đa 60 giây).
4. Bật lại: bỏ biến hoặc đặt `true`, rồi khởi động lại. Dữ liệu còn nguyên.

Trước khi tắt `exams`, kiểm tra còn ai đang làm bài: họ không lưu và không nộp được, đồng hồ vẫn chạy
và hệ thống nộp bài lúc hết giờ bằng phần đã lưu. Chi tiết:
[ADR 0026](../adr/0026-server-feature-switches.md).

---

## 8. Gặp sự cố

| Triệu chứng | Nguyên nhân và cách xử lý |
| --- | --- |
| 401 `UNAUTHENTICATED` dù token mới lấy | Lệch issuer. Compose đã xử lý sẵn (`KC_HOSTNAME` + `TRELLIS_OIDC_JWK_SET_URI`); nếu bạn đổi cổng Keycloak hoặc tự chạy Keycloak thì phải chỉnh cả hai cho khớp |
| `./gradlew` lỗi lạ về Lombok hoặc plugin | Đang chạy JDK sai. `java -version` phải là 21. |
| Cổng đã bị chiếm | Dùng slot khác: `trellis-dev.sh --slot 1 up --profile full`, mọi cổng cộng 1000 |
| `checkApiContracts` fail | Đã sửa controller mà quên export. Chạy `./gradlew :trellis-app:exportApiContracts` rồi commit `contracts/` |
| IDE không nhận ra module Gradle | Bấm **Reload Gradle Project**. `.idea/` nằm trong `.gitignore` nên có thể còn trỏ đường dẫn cũ sau khi đổi thư mục |
| Liquibase báo checksum sai | Changeset đã chạy bị sửa, hoặc file bị đổi đường dẫn. Với DB dev: `trellis-dev.sh reset` |
| Worker không nhận event | Kiểm tra `TRELLIS_EVENTS_TRANSPORT=kafka` và bảng `inbox_event`: event trùng sẽ bị bỏ qua đúng theo thiết kế |
| MinIO không kéo được image | Image chính hãng đã ngừng phát hành; compose dùng bản cộng đồng ghim theo digest. Đổi bằng `TRELLIS_MINIO_IMAGE` |

---

## 9. Mức độ đã kiểm chứng

Viết ngày 2026-11-14, sau khi tách ba repo.

**Đã chạy thật hôm nay:** `trellis-dev.sh up --profile full` (13 service lên healthy, job `setup`
thoát 0, image backend tự build), `status`, `ports`, `/actuator/health/readiness` trả 200, lấy token
từ Keycloak rồi gọi backend **trong container**: tạo notification trả 201, publish trả 200, đọc thống kê trả
`publishCount: 1`, bảng `outbox_event` có dòng `notification.published -> PUBLISHED` và `notification_stats`
đếm bằng 1.

**Đã chạy ở các bước trước, không chạy lại hôm nay:** worker Python đếm đúng một lần dù event phát
lại, và các lệnh kiểm tra của web và `trellis-ai`.

## 10. Command reference

| Command                                   | What                                                                 |
| ----------------------------------------- | -------------------------------------------------------------------- |
| `./gradlew build`                         | Compile (javac `-Werror`), Spotless check, all tests (needs Docker)  |
| `./gradlew lintCheck` / `lintFix`         | Spotless (Google Java Format, ktlint for `*.gradle.kts`) check/fix |
| `./gradlew format`                        | Alias of `lintFix`                                                   |
| `./gradlew test jacocoTestReport`         | Tests + XML coverage in `build/reports/jacoco/test/` (CI)            |
| `./gradlew :trellis-app:bootRun`          | Run the app (profile `dev` by default)                               |
| `./gradlew :trellis-app:bootJar`          | The runnable jar used by `build-logic/docker/backend.Dockerfile`                 |
| `./gradlew :trellis-app:exportApiContracts` | Boots the app (test profile, Testcontainers) and writes `contracts/openapi/openapi.json` |
| `./gradlew :trellis-app:checkApiContracts`  | Same, but fails when the committed contracts are stale (part of `check`/`build`) |
| `docker compose -f build-logic/docker/compose.yml --profile minimal up -d --wait` | Postgres on 15432 for `bootRun` |
| `docker compose -f build-logic/docker/compose.yml --profile full up -d --wait postgres kafka` | + Kafka on 19092 |

`TRELLIS_SETUP_ENABLED=true` (with `SPRING_MAIN_WEB_APPLICATION_TYPE=none`) runs the one-shot setup
job (Liquibase, optional Kafka topics and S3 bucket, exit 0/1). Dev-only round trip (the `dev` profile adds the `dev.ping` topic to the setup list, so it also works on the Kafka transport): `POST /api/dev/outbox/ping`, then
`GET /api/dev/outbox/received`. Actuator is on port 8081 (`/actuator/health/{liveness,readiness}`,
`/actuator/prometheus`).

Answer keys of questions are stored encrypted ([ADR 0018](../adr/0018-encrypted-answer-keys.md)). `dev` and
`test` ship a fixed local key; `prod` needs `TRELLIS_ASSESSMENT_ANSWER_KEYS`, a comma-separated list of
`<key id>:<openssl rand -base64 32>`, and `TRELLIS_ASSESSMENT_ANSWER_KEY_ACTIVE_ID` (default `v1`) names the
key that encrypts. To rotate, add a key, make it active and keep the old one listed.

Timed exams are bound to a browser token of which only a keyed hash is stored
([ADR 0024](../adr/0024-exam-device-binding.md)). `dev` and `test` ship a fixed local secret; `prod` needs
`TRELLIS_ASSESSMENT_DEVICE_PEPPER`, 32 or more random characters that do not change.

Provider keys of the caption accounts are stored encrypted the same way, with their own ring
([ADR 0019](../adr/0019-provider-secrets-in-database.md)): `prod` needs
`TRELLIS_PROVIDER_KEY_ENCRYPTION_KEYS`, and `TRELLIS_PROVIDER_KEY_ACTIVE_ID` (default `v1`) names the key
that encrypts.
`TRELLIS_VIDEO_CAPTION_SOURCES_AVAILABLE` (default `youtube,supadata,dami`) lists the sources the deployed
worker has an adapter for; only those can be turned on.
