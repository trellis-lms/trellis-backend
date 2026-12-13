# TL-163 — [BE] Enforce single active login session per account

Jira: [TL-163](https://tama-nguyen.atlassian.net/browse/TL-163)

Observed 2026-12-13: Jira **To Do**. Branch `feat/TL-163-single-active-session` (local, chưa push),
tách từ `feat/TL-7-video-learner-progress` tại `a842b59`.

| Document | Purpose and status | Affected areas | Relevant commits |
| --- | --- | --- | --- |
| [Một phiên đăng nhập cho mỗi tài khoản](plan-single-active-session.md) | Owner duyệt 2026-12-13: lần đăng nhập sau thắng, phiên cũ bị đăng xuất, mọi lần thay phiên có audit; khi đang thi không chặn mà cảnh báo phiên mới và (qua event `identity.session.replaced`, consumer thuộc TL-166) thông báo giảng viên; Jira đã sửa mô tả cho khớp ngày 2026-12-13; D3–D6 chốt (D6: lưu IP và user agent của mỗi phiên vĩnh viễn); chưa triển khai | `trellis-identity` (session lifecycle, `user_session.end_reason`/`replaced_by_session_id`/`previous_refresh_token_hash`, bảng `oidc_session_slot`, `oidc_session`, `user_session.client_ip`/`user_agent`, audit `identity.session.replaced`), `trellis-common` (`SecurityAction`), `trellis-platform` (`SessionGate`, `ActorBearerAuthenticationToken`), `trellis-platform-web` (security filter chain), REST `/api/auth/login` (`previousSessionReplaced`), `/api/auth/me`, `/api/auth/refresh`, `/api/auth/session/end`, OpenAPI và gói client, config `trellis.identity.single-session.*`, `security_event`, event `identity.session.replaced` v1 (outbox, `trellis.setup.topics`), Keycloak realm (`sid`, `auth_time`) | Baseline `a842b59` |

Liên quan: TL-113 (session lifecycle), TL-164 (QA), TL-165 (admin recovery), TL-166 (gắn lượt thi
với phiên), TL-167 (FE).
