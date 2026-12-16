# TL-163 — [BE] Enforce single active login session per account

Jira: [TL-163](https://tama-nguyen.atlassian.net/browse/TL-163)

Observed 2026-12-16: Jira **Done**; Phases 0-2 and 4 done, Phase 3 (OIDC) moved to TL-171. Branch `feat/TL-163-single-active-session` tách từ
`feat/TL-7-video-learner-progress` tại `a842b59`, đã merge qua PR 12 (`510b9db`, kiểm 2026-12-15).

| Document | Purpose and status | Affected areas | Relevant commits |
| --- | --- | --- | --- |
| [Một phiên đăng nhập cho mỗi tài khoản](plan-single-active-session.md) | **Phases 0-2 and 4 done; Phase 3 moved to TL-171.** Owner duyệt 2026-12-13: lần đăng nhập sau thắng, phiên cũ bị đăng xuất, mọi lần thay phiên có audit; khi đang thi không chặn mà cảnh báo phiên mới và (qua event `identity.session.replaced`, consumer thuộc TL-166) thông báo giảng viên; Jira đã sửa mô tả cho khớp ngày 2026-12-13; D3–D6 chốt. **Pha 0 (kiểm tra Keycloak local, bằng chứng bên dưới), Pha 1 và Pha 2 đã xong.** Sau review 2026-12-13: D6 lưu theo tách nóng/lạnh (`user_session` chỉ giữ dữ liệu sống và có job dọn; `user_session_history` vĩnh viễn giữ chuỗi thay phiên, IP và user agent); login/refresh giữ aspect T8 (`@Audited`/`@SecurityAudited` có thuộc tính SpEL `actor`), `security_event` ghi ngoài transaction; cờ được chọn một lần thành `SessionConcurrencyPolicy`. Pha 3 (schema OIDC với khoá `(principal_id, sid_hash, auth_time)`, `SessionGate`, `session/end`, khoá phiên trên token xác thực) chưa triển khai và đã gỡ khỏi các commit Pha 1–2. Pha 4 xong 2026-12-16: export OpenAPI, gói client, `docs/how/breaking-changes.md`, mục guide trong `security-remediation.md`, snapshot trellis-ai | `trellis-identity` (session lifecycle, port `UserSessionRepository`, `user_session.end_reason`/`previous_refresh_token_hash`, bảng `user_session_history`, job `ExpiredSessionPurgeWorker`, `SessionConcurrencyPolicy`, `NativeActors`, audit `identity.session.replaced`), `trellis-common` (`@Audited`/`@SecurityAudited` `actor`, `AttributedRejection`, `SecurityAction.REFRESH_REPLAY`, `HttpHeaderNames.USER_AGENT`), `trellis-platform` (`SecurityOutcomeAspect`, `AuditedAspect`, `SpelKeyEvaluator`, `SessionAuthenticationException`, `SensitiveProperties`), `trellis-platform` (`ClientUserAgent`, `SecurityProblemMapper`), REST `/api/auth/login` (`previousSessionReplaced`), `/api/auth/refresh`, OpenAPI và gói client, config `trellis.identity.single-session.*` và `trellis.identity.session-purge.*`, `security_event`, event `identity.session.replaced` v1 (outbox, `trellis.setup.topics`), Keycloak realm (`sid`, `auth_time`, Pha 3), ADR 0009 | Phase 4 docs: this commit (a SHA cannot cite itself); trellis-ai snapshot: its `SOURCE.txt` records this commit once merged; baseline `a842b59`; platform, plan và ADR 0009 `67ba22c`; native actors và domain phiên `410f4bc`; tách bảng nóng/lạnh `4729d28`; policy `97021e9`; event và login thay phiên (kèm export OpenAPI) `a6a462f`; `SESSION_REPLACED`, refresh grace/replay `d76b151`; job dọn phiên, gói Python và bản index này nằm trong commit `feat(identity): purge expired live sessions` ngay sau (không tự ghi SHA của chính nó) |

## Bằng chứng Pha 0 — Keycloak 26.8.2 local (2026-12-13)

Đã khởi động `keycloak` (`quay.io/keycloak/keycloak:26.8.2`, realm `trellis` import mới từ
`build-logic/docker/keycloak/trellis-realm.json`) và giải mã payload JWT (ẩn giá trị nhạy cảm):

- **Client scope mặc định `basic`** của Keycloak 26.8.2 đã có sẵn protocol mapper `auth_time`
  (`oidc-usersessionmodel-note-mapper`, `user.session.note=AUTH_TIME`, `access.token.claim=true`,
  `id.token.claim=true`, `jsonType.label=long`). Cả `trellis-web` và `trellis-cli` đều thừa hưởng
  `defaultClientScopes=['web-origins', 'acr', 'profile', 'roles', 'basic', 'email']`.
- **`trellis-web` (Authorization Code + PKCE, `scope="openid profile email"`):** access token có đủ
  cả hai claim cần thiết, không cần thêm mapper vào `trellis-realm.json`:
  ```json
  {
    "acr": "1",
    "allowed-origins": ["http://localhost:13000"],
    "auth_time": "<int>",
    "azp": "trellis-web",
    "email": "<str:redacted>",
    "email_verified": true,
    "exp": "<int>",
    "iat": "<int>",
    "iss": "http://localhost:18180/realms/trellis",
    "jti": "<str:redacted>",
    "preferred_username": "<str:redacted>",
    "realm_access": { "roles": ["notification-reader"] },
    "scope": "openid profile email",
    "sid": "<str:redacted>",
    "sub": "<str:redacted>",
    "typ": "Bearer"
  }
  ```
  - Khi refresh (`grant_type=refresh_token`): access token mới vẫn có `sid` và `auth_time`, cả hai
    giữ nguyên giá trị của lần xác thực đó.
  - Khi tái dùng SSO cookie mà không truyền `prompt=login`: Keycloak trả cùng `sid` và cùng
    `auth_time`.
  - Khi truyền `prompt=login` trên trình duyệt còn SSO cookie (`KEYCLOAK_IDENTITY`): Keycloak bắt
    nhập lại mật khẩu, tăng `auth_time`, nhưng **giữ nguyên `sid`** của phiên SSO đó (chỉ khi đã
    logout Keycloak hoặc đăng nhập không có SSO cookie thì mới sinh `sid` mới).
- **`trellis-cli` (`grant_type=password`, Direct Access Grant cho script/curl local):** access token
  có `sid` nhưng **không có `auth_time`** (kể cả khi truyền `scope=openid`), vì luồng Direct Grant
  của Keycloak không ghi session note `AUTH_TIME` và Keycloak không có mapper dựng sẵn cho
  `UserSessionModel.started`. Khi `trellis.identity.single-session.enabled=false` (mặc định), token
  `trellis-cli` vẫn hoạt động bình thường; khi bật cờ, kiểm thử OIDC phải lấy token qua luồng
  Authorization Code + PKCE (`trellis-web`).

Liên quan: TL-113 (session lifecycle), TL-164 (QA), TL-165 (admin recovery), TL-166 (gắn lượt thi
với phiên), TL-167 (FE).

**2026-12-13 — changelog consolidated (ADR 0010):** `identity/006-single-active-session.sql` (plan §5.1) đã được gộp vào `identity/002-user-session.sql`, nơi `user_session` được tạo thẳng ở dạng cuối cùng cùng `user_session_history`. Nội dung plan giữ nguyên làm lịch sử.
