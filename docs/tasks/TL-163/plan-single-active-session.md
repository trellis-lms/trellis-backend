# Plan: một phiên đăng nhập hoạt động cho mỗi tài khoản

Jira: [TL-163](https://tama-nguyen.atlassian.net/browse/TL-163)

> **Outcome** (checked against `origin/main`, 2026-12-15)
> Phases 0-2 done and merged with PR 12 (`510b9db`): native single session (`97021e9`, `a6a462f`, `d76b151`).
> Phase 3 (OIDC) moved to TL-171 and is not done here. The exam hooks stay with TL-151/TL-166.
> Phase 4 done (2026-12-16): OpenAPI export and client package (`a6a462f`), guide and
> `docs/how/breaking-changes.md` (`2d83470`), trellis-ai contract snapshot (trellis-ai `c88bd71`).

Trạng thái: **plan đã được owner duyệt ngày 2026-12-13 (gồm D6); Pha 0–2 đã triển khai** (native).
Sau review 2026-12-13, D6 lưu theo cách tách bảng nóng/lạnh (§5.1, §6) và toàn bộ schema/cổng OIDC
chuyển sang Pha 3 (§5.3, §7).

- Baseline: `a842b59`.
- Branch: `feat/TL-163-single-active-session`, tách từ `feat/TL-7-video-learner-progress`.

## 1. Chính sách đã chốt

**Lần đăng nhập sau thắng.** Mỗi tài khoản chỉ có một phiên hoạt động. Đăng nhập mới luôn thành
công và kết thúc phiên đang có. Mọi lần thay phiên đều được ghi audit.

Ví dụ owner đưa ra:

1. A đang làm bài thi.
2. B đăng nhập bằng tài khoản của A (thi hộ). Phiên của A bị đăng xuất và A phải đăng nhập lại.
3. A đăng nhập lại. Phiên của B bị đăng xuất.
4. Cả hai lần thay phiên đều có trong lịch sử audit.

Chính sách này khác mặc định đề xuất trong mô tả Jira theo hai điểm:

- Ticket đề xuất từ chối lần đăng nhập đồng thời; nay đăng nhập mới luôn thắng.
- Ticket đề xuất chặn thay phiên khi đang thi; nay vẫn thay phiên.

Lý do: người bị đăng xuất phải đăng nhập lại mới vào tiếp được, nên việc giành qua lại giữa hai
người lộ ra ngay và nằm trong audit. Mô tả Jira đã được sửa cho khớp ngày 2026-12-13.

Khi đang thi: **không chặn**. Phiên mới nhận cảnh báo, và giảng viên của bài thi đó được thông báo.
Phần bài thi chưa được xây (TL-151, TL-166), nên TL-163 chỉ cung cấp hai điểm nối:

- cờ cảnh báo `previousSessionReplaced` cho phiên mới (§5.5);
- event `identity.session.replaced` qua outbox (§5.6).

Các việc sau thuộc TL-151/TL-166, chưa làm:

- hiện cảnh báo trong màn hình thi;
- tìm lượt thi đang mở và thông báo cho giảng viên;
- cho A đăng nhập lại và tiếp tục đúng lượt thi, giữ đáp án và deadline phía server.

Ngoài phạm vi:

- TL-166: gắn lượt thi với phiên và thiết bị.
- TL-165: màn hình admin theo dõi.
- TL-167: UI.
- Nhận diện thiết bị vật lý.

## 2. Quyết định của owner

| # | Quyết định | Trạng thái |
| --- | --- | --- |
| P | Lần đăng nhập sau thắng, phiên cũ bị đăng xuất, mọi lần thay phiên đều có audit | Chốt 2026-12-13 |
| ~~D1~~, ~~D2~~ | Định nghĩa "đang hoạt động" và xác thực lại khi thay phiên | Không còn cần, vì P không từ chối đăng nhập nào |
| D3 | Dùng lại refresh token đã xoay: trong 30 giây trả `REFRESH_TOKEN_SUPERSEDED` (tab đọc lại token, không đăng xuất); sau 30 giây coi là replay và thu hồi phiên | Chốt |
| D4 | Bật bằng cờ `trellis.identity.single-session.enabled`, mặc định `false` | Chốt |
| D5 | Tài khoản native và OIDC của cùng một người là hai principal riêng | Chốt |
| D6 | Ghi IP và user agent của mỗi phiên, lưu vĩnh viễn, để điều tra thi hộ | Chốt 2026-12-13; cách lưu đổi sau review: bảng lịch sử riêng `user_session_history`, xem §5.1 và §6 |

Về D4: chưa có TL-167 thì hệ thống vẫn chạy đúng. Phiên cũ chỉ thấy lỗi phiên hết hạn chung chung,
chưa có thông báo "tài khoản đã đăng nhập ở nơi khác".

## 3. Hiện trạng đã đối chiếu

| Điểm | Code hiện tại | Hệ quả |
| --- | --- | --- |
| Login native | `LoginUseCase` luôn thêm một dòng `user_session` | Số phiên không giới hạn |
| Request native | `NativeTokenAuthenticationProvider` tra access hash với `revoked_at IS NULL` trên mỗi request | Thu hồi phiên là đủ để chặn ngay |
| Refresh | Khoá dòng phiên, xoay token, giữ hạn tuyệt đối | Không phân biệt "tab khác vừa refresh" với replay |
| Logout, reset mật khẩu | Thu hồi một phiên hoặc mọi phiên | Không đổi |
| Khoá theo user | `JpaUserRepository.lockUser` (`users … FOR UPDATE`) đã có | Dùng lại để tuần tự hoá login |
| OIDC | JWT kiểm tra không trạng thái; Keycloak 26.8 | Backend không có phiên OIDC để thu hồi |
| Audit | `audit_event`: action, aggregate, actor, không có cột chi tiết. `security_event`: action, outcome, error code | Lịch sử thay phiên phải ghi lại được từ các cột sẵn có |
| Web | Refresh chỉ gộp trong một tab | Hai tab refresh cùng lúc có thể đăng xuất cả hai |

## 4. Phương án đã cân nhắc

| Phương án | Kết luận |
| --- | --- |
| Redis lock / session store | Loại. PostgreSQL đã đủ atomic và là nguồn sự thật cho phiên (ADR 0003) |
| Unique index một phần trên phiên đang hoạt động | Loại. Không tắt được bằng cờ, không áp dụng cho OIDC |
| Giới hạn phiên của Keycloak | Loại làm cơ chế chính. JWT đã cấp vẫn dùng được tới khi hết hạn, và audit nằm ngoài Trellis. Có thể bật thêm "terminate oldest" làm lớp phụ |
| Đổi JWT OIDC lấy phiên opaque của Trellis | Hoãn tới khi chốt BFF cookie (TL-112). Nếu làm thì OIDC dùng chung toàn bộ luồng native ở §5.2 |
| **Native: khoá user và thu hồi các phiên khác ngay khi login. OIDC: một slot theo principal, so `auth_time` trên mỗi request** | **Chọn**. Đường request native không đổi; atomic nhờ khoá dòng; không cần endpoint thay phiên |

## 5. Thiết kế

### 5.1 Dữ liệu (`identity/006-single-active-session.sql`)

Tách **nóng/lạnh** (quyết định sau review 2026-12-13). `user_session` bị đọc theo
`access_token_hash` trên mỗi request native, nên chỉ giữ dữ liệu phiên còn sống; lịch sử vĩnh viễn
nằm ở bảng riêng.

Cột mới trên **`user_session`** (bảng nóng):

| Cột | Ý nghĩa |
| --- | --- |
| `end_reason` | `LOGOUT`, `REPLACED`, `PASSWORD_RESET` hoặc `REPLAY`; để trả đúng mã lỗi. Có khi và chỉ khi `revoked_at` có |
| `previous_refresh_token_hash` | Phục vụ D3. Chỉ có khi `rotated_at` có |

Index của `user_session`: một phần `(user_id) WHERE revoked_at IS NULL` cho bước thay phiên khi
login; một phần `(previous_refresh_token_hash)` cho refresh grace; `(refresh_expires_at)` cho job
dọn.

**Job dọn** (`ExpiredSessionPurgeWorker` → `PurgeExpiredSessionsUseCase`): xoá các dòng
`user_session` mà cả access lẫn refresh token đã hết hạn quá `refresh-grace`, theo lô
(`DELETE … USING (SELECT … LIMIT n FOR UPDATE SKIP LOCKED)`), nên chạy song song nhiều instance được.
Cấu hình `trellis.identity.session-purge.{worker-enabled,interval,batch-size}`, có
`@ConditionalOnServingApp` như worker mail. Phiên chưa từng kết thúc được ghi `EXPIRED` vào lịch sử
ngay trong lệnh xoá đó.

Bảng mới **`user_session_history`** (bảng lạnh, vĩnh viễn, không bao giờ xoá), mỗi phiên một dòng:

| Cột | Ý nghĩa |
| --- | --- |
| `session_id` | PK, trùng id phiên |
| `user_id`, `created_at` | Index `(user_id, created_at)` để đọc theo thời gian cho từng tài khoản |
| `ended_at`, `end_reason` | Ghi một lần khi phiên kết thúc; thêm `EXPIRED` khi job dọn xoá dòng nóng |
| `replaced_by_session_id` | Phiên đã thay phiên này; có khi và chỉ khi `end_reason = REPLACED` |
| `client_ip` (`INET`), `user_agent` (`VARCHAR(512)`) | D6 |

Dòng lịch sử được ghi trong cùng transaction với lúc tạo phiên; mọi lệnh kết thúc phiên cập nhật
`user_session` và `user_session_history` trong **một câu lệnh** (CTE ghi dữ liệu), luôn chạm
`user_session` trước. Chuỗi A → B → A dựng lại được chỉ từ `user_session_history`.

Không có khoá ngoại (ADR 0004), vì dòng nóng bị xoá còn lịch sử thì ở lại. Migration được viết lại
tại chỗ (chưa áp dụng ngoài local/test, owner đã duyệt reset trước production).

Bảng OIDC (`oidc_session_slot`, `oidc_session`) **không** nằm trong migration này; chuyển sang Pha 3
(§5.3).

### 5.2 Native

| Luồng | Hành vi khi cờ bật |
| --- | --- |
| Login | Kiểm tra mật khẩu như cũ. Khoá dòng `users` (`FOR UPDATE`) và tạo phiên mới. Thu hồi mọi phiên khác còn hiệu lực bằng một lệnh `UPDATE … RETURNING` với `end_reason = REPLACED`, đồng thời đóng dòng lịch sử với `replaced_by_session_id` trỏ về phiên mới. Cùng một transaction: hai lần login đồng thời được tuần tự hoá, lần commit sau thắng |
| Request bằng phiên bị thay | 401 `SESSION_REPLACED` thay vì lỗi token chung, để client báo "tài khoản đã đăng nhập ở nơi khác". Chỉ áp dụng khi access token chưa hết hạn; sau đó refresh sẽ báo |
| Refresh | Phiên đã bị thay: 401 `SESSION_REPLACED`. Token cũ trong 30 giây sau khi xoay: 401 `REFRESH_TOKEN_SUPERSEDED`. Quá 30 giây: thu hồi phiên (`REPLAY`) |
| Logout, reset mật khẩu | Như cũ, thêm `end_reason` (cả bảng nóng lẫn lịch sử) |

Thứ tự khoá:

- Login khoá `users` rồi mới cập nhật `user_session`.
- Refresh chỉ khoá `user_session`, không khoá `users`.
- Mọi lệnh chạm `user_session` trước `user_session_history`; job dọn bỏ qua dòng đang bị khoá.

Cờ được đọc một lần trong `IdentityModule` để chọn `SessionConcurrencyPolicy`
(`SingleSessionPolicy` hoặc `MultiSessionPolicy`); use case và provider xác thực chỉ gọi policy. Khi
bỏ cờ chỉ cần xoá một class và một nhánh.

Vì vậy hai luồng không chờ vòng lẫn nhau. Một request đã qua bước xác thực ngay trước lúc thu hồi
vẫn chạy xong; giới hạn này áp dụng cho một request, không cho request kế tiếp.

### 5.3 OIDC (Pha 3, chưa triển khai)

Toàn bộ phần dưới đây thuộc Pha 3. Sau review 2026-12-13, code OIDC chưa có consumer (`SessionGate`,
repository và domain OIDC, `SecurityAction.SESSION_END`, audit `identity.session.ended`, khoá phiên
trên token xác thực) và hai bảng OIDC đã được gỡ khỏi commit Pha 1–2; Pha 3 sẽ thêm lại cùng với
consumer của chúng. Giữ nguyên các điểm đã chốt:

- khoá lịch sử phiên OIDC là `(principal_id, sid_hash, auth_time)`, để cả logout Keycloak lẫn
  `prompt=login` (tăng `auth_time`, giữ `sid`) đều tạo chuỗi thay phiên đầy đủ;
- bằng chứng Pha 0: token `trellis-cli` lấy bằng `grant_type=password` có `sid` nhưng **không có
  `auth_time`**, nên khi bật cờ phải lấy token OIDC qua Authorization Code + PKCE (`trellis-web`).

Bảng lịch sử OIDC ở Pha 3 nên theo cùng cách tách nóng/lạnh như native (§5.1).

Cổng kiểm tra là interface `SessionGate` đặt ở `io.trellis.platform.security`, do identity cài đặt
(cùng kiểu `DelegatedUserResolver`). Một filter đặt sau `BearerTokenAuthenticationFilter` gọi cổng
này cho JWT người dùng; service JWT và `X-Internal-Key` được bỏ qua.

| JWT tới | Kết quả |
| --- | --- |
| Chưa có slot | Tạo slot với `sid` này |
| Đúng `sid` đang giữ slot | Cho qua. Nếu slot đã `ended_at` thì trả 401 `SESSION_ENDED` |
| `sid` khác, `auth_time` mới hơn | Chiếm slot (là lần đăng nhập sau) và ghi audit thay phiên |
| `sid` khác, `auth_time` cũ hơn hoặc bằng | 401 `SESSION_REPLACED` |

Hai JWT có cùng `auth_time`: phiên có `sid_hash` lớn hơn thắng, để kết quả ổn định.

Chiếm slot bằng một lệnh atomic:

```sql
INSERT … ON CONFLICT (principal_id) DO UPDATE …
 WHERE (oidc_session_slot.auth_time, oidc_session_slot.sid_hash) < (EXCLUDED.auth_time, EXCLUDED.sid_hash)
```

Endpoint mới `POST /api/auth/session/end` (cần xác thực, được miễn filter) đặt `ended_at` khi
logout OIDC. Cờ bật mà JWT người dùng thiếu `sid` hoặc `auth_time` thì từ chối.

Điểm cần biết với OIDC:

- **Đăng nhập lại phải là xác thực thật.** Nếu A còn phiên SSO ở Keycloak, Keycloak có thể cấp
  token mới với `sid` và `auth_time` cũ, và A không giành lại được slot. Khi nhận
  `SESSION_REPLACED`, client (TL-167) phải logout Keycloak hoặc dùng `prompt=login`.
- **Thời điểm ghi nhận.** "Lần đăng nhập sau" chỉ được ghi nhận khi token mới gọi API lần đầu,
  không phải ngay lúc đăng nhập ở Keycloak.

### 5.4 Audit và lịch sử

| Sự kiện | Ghi ở đâu |
| --- | --- |
| Login thành công | `audit_event` `identity.login`, `aggregate_id` là id phiên mới; `security_event` `LOGIN` SUCCESS |
| Một phiên bị thay | `audit_event` `identity.session.replaced`, aggregate `UserSession` là id phiên cũ; event outbox `identity.session.replaced`. Cả hai ghi trong transaction login, ngay trong `LoginUseCase` |
| Refresh thành công | `audit_event` `identity.refresh` (id phiên); `security_event` `REFRESH` SUCCESS |
| Phiên bị thay cố gọi API hoặc refresh | `security_event` (`AUTHENTICATE` hoặc `REFRESH`) REJECTED với mã `SESSION_REPLACED` |
| Token refresh cũ trong grace | `security_event` `REFRESH` REJECTED, mã `REFRESH_TOKEN_SUPERSEDED` |
| Replay refresh token | `security_event` `REFRESH_REPLAY` REJECTED, mã `REFRESH_TOKEN_INVALID` |

`audit_event` và `security_event` của login/refresh do các aspect T8 (`@Audited`,
`@SecurityAudited`) ghi. Hai annotation có thêm thuộc tính SpEL `actor` (ví dụ `#result.actor()`),
nên actor là tài khoản chứ không phải người gọi ẩn danh. Lỗi refresh sau khi đã tìm ra phiên được
ném dưới dạng `AttributedRejection` (trellis-common), nên `security_event` cũng ghi tài khoản;
replay đổi action thành `REFRESH_REPLAY`. `SecurityOutcomeAspect` chạy ngoài transaction, nên
`security_event` (transaction `REQUIRES_NEW`) chỉ được ghi sau khi transaction nghiệp vụ đã trả
connection: không bao giờ giữ hai connection của pool cùng lúc. Không còn `security_event`
`SESSION_REPLACE` riêng; lần thay phiên nằm trong `audit_event` và trong lịch sử.

Mọi bản ghi kèm correlation id. Không ghi token, `sid` gốc hay email.

Lịch sử A → B → A của một tài khoản được dựng lại từ `user_session_history` (`created_at`,
`ended_at`, `end_reason`, `replaced_by_session_id`), cộng với `audit_event` theo thời gian. TL-165 sẽ
đọc đúng các nguồn này.

Khoá phiên nội bộ trên token xác thực (`ActorAuthentication.sessionKey()`) chưa có consumer nên
chưa thêm; TL-166 (hoặc Pha 3) thêm khi cần.

### 5.5 Cảnh báo cho phiên mới

| Kênh | Cách báo |
| --- | --- |
| Native | `AuthTokens` (response của `POST /api/auth/login`) thêm trường `previousSessionReplaced: boolean`. Đây là thay đổi cộng thêm, không phá client cũ |
| OIDC (Pha 3) | Lần thay phiên xảy ra trong filter, không có response login để trả cờ. Ghi `replaced_previous_at` lên `oidc_session_slot`; `GET /api/auth/me` trả `previousSessionReplaced` cho phiên hiện tại |

Cờ chỉ nói rằng đã có phiên khác bị đăng xuất. Không kèm thông tin gì về phiên kia.

### 5.6 Event `identity.session.replaced` v1

Theo quy trình thêm event trong AGENTS.md:

1. Viết `contracts/events/identity.session.replaced/v1.schema.json` trước.
2. Thêm payload record và hằng số event type trong `io.trellis.identity.api.event`.
3. Gọi `outbox.append(...)` trong cùng transaction thay phiên: login native, hoặc lệnh chiếm slot
   OIDC.
4. Thêm topic vào `trellis.setup.topics`.

Payload:

- `principalId`;
- `replacedSessionKey` và `newSessionKey`: khoá phiên nội bộ như §5.4, không phải token;
- `identityOrigin`;
- `replacedAt`.

Payload không chứa IP, email hay token.

`trellis-identity` dùng events package qua dependency `trellis-platform`; sau ADR 0014 không cần thêm module riêng.

Chưa có consumer nào. TL-166 sẽ viết `EventHandler` trong module assessment: tìm lượt thi đang mở
của principal, gắn cờ cảnh báo vào lượt thi và thông báo cho giảng viên. Việc thông báo có thể dùng
lại cách module `notification` đang làm.

## 6. D6: IP và user agent trong lịch sử phiên

Owner chốt ngày 2026-12-13: lưu, và lưu **vĩnh viễn**. Lý do: chỉ với id phiên và thời điểm, audit
chứng minh được rằng có hai phiên giành nhau, nhưng không cho biết phiên kia ở đâu.

- **Nguồn IP:** lấy qua `ClientAddressResolver` sẵn có, tôn trọng trusted proxies; không đọc thẳng
  `X-Forwarded-For`. User agent cắt còn 512 ký tự.
- **Thời điểm ghi:** chỉ ghi lúc tạo phiên (native) hoặc lúc `sid` gọi API lần đầu (OIDC, Pha 3).
  Không ghi theo từng request.
- **Lưu trữ:** chỉ trong `user_session_history`, không có job xoá bảng này nên dữ liệu ở lại vĩnh
  viễn. `user_session` không còn giữ IP hay user agent và được job dọn xoá khi hết hạn (§5.1).
- **Quyền xem:** TL-163 không mở API nào trả IP hay user agent. TL-165 sẽ thêm màn hình với quyền
  admin riêng.
- **Phạm vi ghi:** không đưa IP hay user agent vào log, `audit_event`, `security_event` hay payload
  event (§5.6). Chúng chỉ nằm trong bảng lịch sử phiên.
- Khoá cấu hình mới (`single-session.*`, `session-purge.*`) đều được phân loại trong
  `SensitiveProperties`. ADR 0009 ghi lại quyết định lưu trữ này.
- **Giới hạn:** đây là dấu vết hỗ trợ điều tra, **không phải định danh thiết bị**. IP chung (cùng
  trường, cùng NAT, cùng mạng di động) không có nghĩa là cùng một người. User agent do client tự
  khai và có thể giả.

Lưu ý pháp lý: IP và user agent là dữ liệu cá nhân. Lưu vĩnh viễn cần được nêu trong chính sách
quyền riêng tư. Khi có luồng xoá tài khoản thì phải quyết định số phận dữ liệu này. Hiện chưa có
luồng đó.

## 7. Các pha

| Pha | Nội dung | Xong khi |
| --- | --- | --- |
| 0 | Lấy token từ Keycloak local, xác nhận access token có `sid` và `auth_time`. Không có thì thêm mapper vào `trellis-realm.json` | Ghi kết quả (đã ẩn giá trị) vào README |
| 1 | ADR 0009, migration (`user_session` + `user_session_history`), port, config và `SensitiveProperties` | Context load, `ConfigClassificationTest` xanh. **Xong** |
| 2 | Native: login thay phiên, cờ `previousSessionReplaced`, mã lỗi khi request, refresh (D3), logout, reset mật khẩu, audit, event `identity.session.replaced`, job dọn phiên hết hạn | Test native ở §8 xanh; `EnvelopeContractTest` xanh. **Xong** |
| 3 | OIDC: migration `oidc_session_slot` + lịch sử OIDC (khoá `(principal_id, sid_hash, auth_time)`), `SessionGate`, filter, `session/end`, cờ cảnh báo qua `/api/auth/me`, event, khoá phiên trên token xác thực | Test với JWT ký bằng key test, rồi kiểm tra tay với Keycloak local (token `trellis-cli` password grant không có `auth_time`) |
| 4 | Export OpenAPI và gói client, làm mới snapshot contract của trellis-ai; ghi `docs/how/breaking-changes.md`; ghi giới hạn vào guide; cập nhật README task | `./gradlew build` xanh |

Ước lượng: khoảng 12–18h. Ít hơn bản trước vì không còn từ chối đăng nhập và không có endpoint thay
phiên. D6 thêm khoảng 2h, đã tính vào mức trên.

## 8. Kiểm thử

Ticket yêu cầu integration test, nên các test này nằm trong phạm vi được owner cho phép.

- A đăng nhập, B đăng nhập cùng tài khoản: access token và refresh token của A bị từ chối với
  `SESSION_REPLACED` trên cả REST lẫn GraphQL; B dùng được.
- A đăng nhập lại: B bị từ chối, A dùng được. Lịch sử có hai lần thay phiên đúng thứ tự.
- Login thay phiên trả `previousSessionReplaced = true` và ghi đúng một event
  `identity.session.replaced` vào outbox. Login đầu tiên trả `false` và không ghi event.
- Hai login đồng thời: đúng một phiên còn hiệu lực, không deadlock.
- Login chạy đồng thời với refresh của phiên cũ: phiên cũ không sống sót và không deadlock.
- Hai tab cùng refresh: một lượt thành công, lượt kia nhận `REFRESH_TOKEN_SUPERSEDED`, phiên vẫn
  sống. Replay sau 30 giây thu hồi phiên.
- Mật khẩu sai không thay phiên nào.
- Phiên mới lưu IP (vào `user_session_history`) theo `ClientAddressResolver`: header
  `X-Forwarded-For` từ nguồn không tin cậy bị bỏ qua; giá trị không phải IP literal được lưu `NULL`,
  không tra DNS và không làm login lỗi. User agent dài bị cắt ngắn. IP và user agent không xuất
  hiện trong log hay payload event.
- Logout, reset mật khẩu: đăng nhập lại bình thường.
- `security_event` của login/refresh (thành công và bị từ chối) ghi actor là tài khoản và được ghi
  ngoài transaction nghiệp vụ.
- Job dọn xoá dòng `user_session` hết hạn; lịch sử giữ `REPLACED` và chuỗi thay phiên, phiên chưa kết
  thúc được đóng là `EXPIRED`.
- Cờ tắt: nhiều phiên song song như hiện tại, `NotificationFlowTest` không đổi.
- OIDC:
  - `auth_time` mới hơn chiếm slot; JWT cũ nhận `SESSION_REPLACED`.
  - `sid` đã kết thúc bị từ chối.
  - Service JWT và internal key không bị ảnh hưởng.

## 9. Giới hạn và rủi ro

- Server nhận diện **phiên**, không nhận diện người hay thiết bị. Hai người ngồi chung một trình
  duyệt dùng chung một phiên và không bị phát hiện. Chép token sang máy khác cũng vậy.
- Chính sách này không ngăn được thi hộ. Nó làm thi hộ lộ ra: hai bên liên tục bị đăng xuất, và
  audit ghi lại mỗi lần.
- Kẻ có mật khẩu luôn giành được phiên. Reset mật khẩu là đường khôi phục, và thu hồi mọi phiên.
- Logout trực tiếp ở Keycloak không báo cho backend, vì plan này không làm back-channel logout.
- Branch này mang theo 63 commit TL-7 chưa vào `main`. PR phải đợi TL-7 merge, hoặc đặt base là
  branch TL-7.

## 10. Việc thuộc ticket khác

- TL-167:
  - Thông báo `SESSION_REPLACED` và `SESSION_ENDED`.
  - Với OIDC thì logout Keycloak hoặc dùng `prompt=login` khi đăng nhập lại.
  - Xử lý `REFRESH_TOKEN_SUPERSEDED` bằng cách đọc lại token.
  - Gọi `session/end` khi logout OIDC.
- TL-167: hiện cảnh báo khi `previousSessionReplaced = true`.
- TL-151/TL-166 (chưa làm):
  - consumer của `identity.session.replaced`;
  - cảnh báo trong màn hình thi;
  - thông báo cho giảng viên của bài thi;
  - A đăng nhập lại thì tiếp tục đúng lượt thi.
- TL-165/TL-127: màn hình lịch sử phiên và thay phiên.
- TL-164: nghiệm thu kịch bản A/B và chạy nhiều instance.
- TL-112: xem lại phương án token exchange.
