# Kế hoạch dựng mock UI cho toàn bộ Admin Control Center

Jira: [TL-124 — [EPIC-10] Admin Control Center & AI/Data Governance](https://tama-nguyen.atlassian.net/browse/TL-124)

> **Outcome** (checked against `origin/main`, 2026-12-15)
> Mock UI delivered through P5 in trellis-web (`51f49b0`, `a656dcf`, `8692930`, `d1f5c1c`, `166abcc`).
> Open: P6 (evaluation, analytics, full review) is deferred; runtime integration is separate.

Ngày lập: **01/12/2026**. Cập nhật: **02/12/2026**. P1/P2 đã có mock UI; P3 đã pass kiểm tra FE, gồm yêu cầu UX bổ sung của owner, tại commit `8692930`. P4 đã pass và push tại `d1f5c1c`; P5 đã pass và push tại `166abcc`; P6 được owner hoãn, chưa triển khai.
Jira được đọc lại ngày 01/12/2026: epic và 14 story TL-125–TL-138 đều **To Do**.
Phạm vi do chủ dự án yêu cầu: dựng mock tương tác cho **đủ 14 nhóm chức năng**, theo Design System
của `trellis-web`. Thứ tự triển khai không làm giảm phạm vi.

## 1. Nguồn yêu cầu và quy tắc FE đã đọc

- [Tài liệu yêu cầu Admin](https://tama-nguyen.atlassian.net/wiki/spaces/TRELLIS/pages/688133)
  và mô tả hiện tại của 14 story dưới TL-124.
- Bảng hiện trạng trong ảnh chủ dự án gửi: TL-125, TL-126, TL-138 là Partial; các nhóm còn lại Missing.
  Ảnh là đầu vào về độ phủ màn hình, không thay thế quy tắc FE hay bằng chứng từ mã nguồn.
- [Quy tắc FE](../../../../trellis-web/AGENTS.md), gồm layering, React, i18n, tokens, Astryx,
  file naming, route constants, generated contracts và testing policy T5.
- [Skill mock UI](../../../../trellis-web/.agent-skills/mock-ui/SKILL.md) và
  [learning mock tham chiếu](../../../../trellis-web/.agent-skills/mock-ui/references/learning-mock.md).
- [Skill review FE](../../../../trellis-web/.agent-skills/review/SKILL.md) và
  [TypeScript/React conventions](../../../../trellis-web/.agent-skills/review/standards/typescript.md).
- [Protected routes](../../../../trellis-web/docs/architecture/protected-routes.md) và
  [CI FE](../../../../trellis-web/docs/ci.md). Phần lịch sử trong protected-routes còn dùng tên
  notice; mã hiện tại dùng notification và được ưu tiên khi xác định hiện trạng.
- [Kế hoạch identity/access/realtime hiện có](plan-admin-instructor-realtime.md) tiếp tục sở hữu
  phần triển khai nghiệp vụ thật. Tài liệu này bổ sung kế hoạch mock UI, không thay thế tài liệu đó.

Đã xem trực tiếp `trellisTheme.ts`, `PageShell.tsx`, `Container.tsx`, AdminShell, admin layout/page,
auth permissions, mock-domain configuration, route constants và locale admin hiện có. Đã đọc
`astryx docs layout`; `astryx build` gợi ý template `dashboard`, `dashboard-alert-rail` và các block
Table. Các gợi ý thư viện/icon của template phải được điều chỉnh theo quy tắc FE của dự án.

## 2. Hiện trạng đã kiểm tra và phạm vi bàn giao

Baseline quan sát: backend **`5bf7a12`**, web **`a6771e3`**. Đây là các checkout cục bộ đã đọc,
không phải xác nhận trạng thái production. Source FE là nơi triển khai; kế hoạch và impact index
được giữ ở task TL-124 hiện có trong backend để tránh hai bản kế hoạch độc lập.

| Khu vực | Bằng chứng hiện tại | Hướng xử lý |
| --- | --- | --- |
| Admin Portal | AdminShell có Dashboard và Notifications; layout dùng `notification:manage` | Tái sử dụng phần khung phù hợp, thiết kế navigation cho đủ capability; mô phỏng quyền trong preview |
| Dashboard | `/admin` chỉ có heading và EmptyState | Xây dashboard với fixture nhất quán, attention list và drill-down |
| TL-127–TL-137 | Chưa có các route/màn hình admin tương ứng trong checkout đã đọc | Xây đủ màn hình và luồng trong ma trận bên dưới |
| Platform Settings | Có feature-flag client và notification list/detail; chưa có trang settings/flag editor/announcement management riêng | Partial ở mức nền tảng tái sử dụng; màn hình quản trị phải dựng thêm |
| Question/Analytics | Studio đã có các mock QuestionBankPage, StudioAnalyticsPage | Tái sử dụng read model/helper/shared component phù hợp; thêm góc nhìn quản trị, không import chéo trang của feature |

Kết quả cần bàn giao là UI chạy trong `trellis-web`: shell, route list/detail, form/dialog,
fixture liên kết giữa các màn hình, scenario chọn được và review checklist. Các thao tác tạo/mời,
cấp quyền, replay, retry, duyệt, cấu hình và realtime chỉ thay đổi dữ liệu mô phỏng. Mock hoàn tất
không đồng nghĩa các story Jira hoặc tiêu chí bảo mật/backend đã hoàn tất.

Backend, schema, generated clients, transport WebSocket thật và triển khai production thuộc các
giai đoạn tích hợp tương ứng. Không gửi email, gọi AI, replay event hoặc đổi quyền thật trong preview.

## 3. Chuẩn Design System và bố cục

**Dùng Astryx + Trellis theme hiện có làm tiêu chí nghiệm thu cho mọi màn hình.**

Yêu cầu UX chung owner bổ sung ngày 02/12/2026: business-first, progressive disclosure,
actionable UI, role-based UX, safe actions và automatic recovery first. Mọi màn hình phải trả lời:
đang có việc gì, ảnh hưởng ai/điều gì, cần làm gì tiếp. Không biến Admin thành công cụ hạ tầng.
Thông tin chẩn đoán kỹ thuật chỉ nằm trong mục mở rộng, được kiểm soát bằng capability riêng;
quyền xem không tự cấp quyền khôi phục. Không khẳng định có auto-retry, người dùng bị ảnh hưởng,
thời gian hoàn tất hay backend chưa tồn tại. Áp dụng cả P1/P2 đã dựng và P3–P6 về sau.
Xem [audit nội dung](../../../../trellis-web/docs/tasks/TL-124/review-admin-product-language.md)
và [quy tắc nội dung Admin](../../../../trellis-web/docs/guide/admin-ui-content.md).

| Thành phần | Quyết định thiết kế |
| --- | --- |
| Theme | Giữ `trellisTheme` mở rộng neutral; kế thừa token và cơ chế light/dark đang có |
| Khung trang | Một AdminShell dùng chung; title/breadcrumb, scope hiển thị rõ, action chính, filter bar, body; dùng Container/PageShell và tránh hai thẻ `main` lồng nhau |
| Navigation | Sidebar desktop; Menu ở bên phải header, dùng Astryx MobileNav mở từ cạnh phải trên màn hình hẹp; active state đúng cả trang detail; mục chưa dựng có trạng thái disabled, không dẫn tới 404 |
| Dữ liệu dày | Astryx Table/List, toolbar và bulk selection khi cần; ưu tiên hàng/cột, không bọc từng hàng bằng card |
| Detail | Summary + tabs/sections; Drawer cho xem nhanh, route detail cho nội dung cần deep link; dùng cùng nhịp spacing và đường căn lề |
| Forms | Astryx TextInput/TextArea/Selector và form controls tương ứng; label, hint, validation, pending/success/error; một primary action rõ ràng |
| Thao tác nhạy cảm | Dialog/AlertDialog có đối tượng, scope, lý do và xác nhận; ngăn submit lặp trong pending; giữ form khi lỗi |
| Feedback | Skeleton đúng hình nội dung, EmptyState, ErrorState + retry, toast; status có chữ/icon, không chỉ dựa vào màu |
| Cây/biểu đồ | Ưu tiên TreeList/Table và thành phần đã có trong Astryx/repo; biểu đồ có legend, đơn vị, thời điểm và bảng dữ liệu tương đương |
| Styling | Semantic tokens cho màu, spacing, radius, motion, z-index; bề mặt phẳng, border và typography; không tạo palette/theme mới cho admin |
| Icons | Qua `@/ui/icons/lucide`; không mang icon library khác từ template vào dự án |
| Responsive | Kiểm tra 375px, tablet và desktop; bảng có vùng cuộn riêng khi cần, trang không tràn ngang; dialog nằm trong viewport |
| Accessibility | Heading có thứ bậc, keyboard navigation, focus visible/return, dialog focus trap, label, aria trạng thái và reduced motion |
| Locale | Toàn bộ copy/aria/empty/error qua next-intl cho `vi`, `en`, `zh`; data fixture giữ ngôn ngữ nội dung; format qua helper hiện có |

Trước khi viết màn hình mới: đọc template/block gần nhất bằng Astryx CLI, rồi đọc props component
được dùng. Với màn hình hiện có, giữ phần khung phù hợp và thêm block thay vì scaffold đè source.
Không sao chép nguyên template có raw values, icon ngoài dự án hoặc dependency chưa cần thiết.
Chỉ thêm `ui/` component khi thực sự độc lập với app và Astryx chưa có; các component quản trị dùng
chung nằm ở `features/admin/shared/`. Token/theme mới chỉ được đề xuất khi có khoảng trống cụ thể,
theo đủ quy trình cập nhật và visual verification trong AGENTS.md.

## 4. Sitemap và ma trận đủ 14 ticket

Các đường dẫn dưới đây là **đích sản phẩm dự kiến**, bỏ locale cho dễ đọc. Khi dựng mock, dùng
cùng hậu tố dưới `/admin-preview` như mục 5; `/admin-preview/users` tương ứng `/admin/users`.
Tabs/dialog không bắt buộc có route riêng. Mọi route thật đều được khai báo bằng constants của FE.

| Ticket | Màn hình/route dự kiến | Nội dung và tương tác phải review được |
| --- | --- | --- |
| [TL-125](https://tama-nguyen.atlassian.net/browse/TL-125) Admin Portal | Shell cho toàn bộ `/admin/*` | Sidebar theo capability, breadcrumb, responsive navigation, hiển thị scope; mô phỏng anonymous/no-access/read-only/scoped admin; deep link có trạng thái từ chối phù hợp |
| [TL-126](https://tama-nguyen.atlassian.net/browse/TL-126) Dashboard | `/admin` | User/course counts, health summary, AI usage và pending reviews mẫu; filter scope/time, `asOf`, attention list dẫn đến màn hình xử lý; unavailable/stale khác zero |
| [TL-127](https://tama-nguyen.atlassian.net/browse/TL-127) Users | `/admin/users`, `/users/[userId]`; Create/Invite dialog, Sessions tab | Search/filter/load more; profile/status/security summary; create/invite với initial instructor; duplicate email, pending activation; suspend/restore và revoke session có lý do; chặn recovery account cuối |
| [TL-128](https://tama-nguyen.atlassian.net/browse/TL-128) Roles & Permissions | `/admin/roles`, `/roles/[roleId]`, `/permissions`, `/grants`; Grant/Revoke dialog | Permission catalog, subject/resource/scope/expiry, effective access; grant/revoke, delegation/self-escalation/last-admin rejection; personal access-change message và navigation cập nhật qua scenario |
| [TL-129](https://tama-nguyen.atlassian.net/browse/TL-129) Course & Organization | `/admin/organizations`, `/organizations/[organizationId]`, `/cohorts`, `/cohorts/[cohortId]`, `/courses`, `/courses/[courseId]` | Organization/cohort membership và assignment view, course governance; suspend/restore enrollment với lý do; phân biệt account suspension, enrollment suspension và course unpublish; giữ history |
| [TL-130](https://tama-nguyen.atlassian.net/browse/TL-130) Audit & Privacy | `/admin/audit`, `/privacy-requests`, `/privacy-requests/[requestId]`; audit detail Drawer | Lọc actor/action/resource/outcome/time/correlation; read-only audit detail có redaction; privacy status, retention exception và liên kết quy trình; không tạo thêm deletion/export engine |
| [TL-131](https://tama-nguyen.atlassian.net/browse/TL-131) Operations | `/admin/operations/events`, `/dead-letters`, `/jobs`, `/health`, `/projections` dưới cùng operations prefix; detail Drawer | Event/correlation explorer, outbox backlog, lag, worker health, job history; replay/rebuild/reindex confirmation; queued/running/succeeded/failed, duplicate/in-progress rejection; payload được che phần hạn chế |
| [TL-132](https://tama-nguyen.atlassian.net/browse/TL-132) AI Management | `/admin/ai/providers`, `/ai/providers/[providerId]`, `/ai/usage`, `/ai/budgets` | Provider health, model allowlist/routing, credential reference; test connection giả lập; token/cost ledger và filter; quota/per-run/monthly budget, exhausted state, kill switch; không có raw key/BYOK |
| [TL-133](https://tama-nguyen.atlassian.net/browse/TL-133) Agent Management | `/admin/ai/runs`, `/ai/runs/[runId]` | Run list/detail, execution timeline, tool calls có redaction, model/prompt/tool versions, token/cost/correlation, output draft; bounded retry/cancel theo state; failed/cancelled/completed khác approved |
| [TL-134](https://tama-nguyen.atlassian.net/browse/TL-134) Question Review | `/admin/questions`, `/questions/families/[familyId]`, `/questions/[questionId]`; Variant Comparison view | Review queue, family tree/master revision, provenance, so sánh variants, answer verification, duplicate/distractor flags; chọn nhiều candidate để approve/reject; pinned revision read-only, answer key chỉ trong reviewer scenario |
| [TL-135](https://tama-nguyen.atlassian.net/browse/TL-135) Datasets | `/admin/datasets`, `/datasets/[datasetId]`; License/Versions/Lineage/Indexing tabs | Owner/source/license/visibility/hash/version; ingestion/index state; lineage tới chunk/question/artifact; approve/revoke/reindex với impact preview; unknown license và revoked + stale index đều hiện blocked |
| [TL-136](https://tama-nguyen.atlassian.net/browse/TL-136) AI Evaluation Lab | `/admin/ai/evaluations`, `/ai/evaluations/[evaluationId]`, `/ai/evaluations/compare` | Experiment setup mô phỏng với versioned dataset/rubric/model/prompt/tool; benchmark A–D minh họa; so sánh quality/cost/latency/failure, sample size/uncertainty; thiếu kết quả hoặc không đạt gate; không auto-promote |
| [TL-137](https://tama-nguyen.atlassian.net/browse/TL-137) Learning Analytics | `/admin/analytics/curriculum`, `/analytics/items`, `/analytics/items/[itemId]` | Coverage theo objective, mastery/cohort filters, gaps, proportion correct và distractor distribution; denominator/sample size/`asOf`; small-cohort suppression, insufficient/stale evidence; không tự đổi điểm |
| [TL-138](https://tama-nguyen.atlassian.net/browse/TL-138) Platform Settings | `/admin/settings`, `/settings/feature-flags`, `/announcements`; announcement editor/detail | Allowlisted settings và flags, validation, version/history/diff, save/rollback confirmation; announcement draft/publish/archive và trạng thái delivery khi có fixture; quyền notification độc lập với portal |

Navigation nhóm theo công việc: **Tổng quan**; **Người dùng & truy cập**; **Nội dung & tổ chức**;
**AI & dữ liệu**; **Vận hành & tuân thủ**; **Cài đặt**. Nhóm và mục chỉ hiển thị theo capability
của scenario; tên role không tự cấp mọi capability. Đây là phân nhóm UI, không phải đề xuất module backend.

## 5. Cách triển khai mock trong FE

### 5.1. Preview tách khỏi luồng thật

- Dựng cây route `/[locale]/admin-preview/*` trong route group riêng dưới `(protected)`, ngoài
  `(site)`, để dùng chung RequireAuth nhưng không mang thêm header/footer của SiteShell.
- Theo yêu cầu owner trong P2, **bỏ điều kiện NODE_ENV**; route layout preview chỉ yêu cầu mock domain auth bật, ngược lại trả not found. Dùng `mockedDomains()` hiện có; giữ RequireAuth của protected parent và nhãn minh họa.
- Trong preview, luôn có nhãn dữ liệu mô phỏng và panel điều khiển scenario thu gọn được. Reset
  đưa fixture về baseline. Panel là công cụ review, không xuất hiện trong UI sản phẩm thật.
- Capability/persona/scope trong preview là read model cục bộ, có kiểu riêng. Không thêm permission
  giả vào `PERMISSIONS`, generated types, token hoặc `/api/auth/me`; không dùng panel để đổi user thật.
- Giữ `/admin` hiện tại khi dựng mock. Tách nội dung shell có thể dùng lại vào feature; route layout
  giữ trách nhiệm composition/guard. Việc chuyển mock đã duyệt sang `/admin` và đổi portal gate
  cần contract/backend `admin:access` cùng các capability được duyệt trong TL-125.
- Mô phỏng denied portal trong preview là trạng thái màn hình, không phải đăng xuất hoặc vượt
  RequireAuth. Preview không chứng minh server authorization.

### 5.2. Cấu trúc và dữ liệu

```text
src/features/admin/
  shell/          AdminShell, navigation config và preview frame
  overview/       Dashboard screen và sections
  users/          User list/detail, provisioning và session controls
  access/         Roles, permissions, grants, access-change feedback
  governance/     Organizations, cohorts và course governance
  compliance/     Audit explorer và privacy requests
  operations/     Events, dead letters, jobs, health, projections
  ai/             Providers, usage, budgets, runs, evaluations
  content/        Question review, family/variant comparison, datasets
  analytics/      Curriculum và item analytics
  settings/       Platform settings, feature flags, announcements
  shared/         Scope/filter/confirmation patterns và typed preview state
src/entities/<owning-domain>/
  <domain>.types.ts, <domain>.constants.ts, <domain>.fixtures.ts
src/shared/constants/routes/adminPreview.routes.ts
src/app/[locale]/(protected)/(admin-preview)/admin-preview/...
src/i18n/messages/{vi,en,zh}/<admin-area>.json
```

- Nhóm file theo capability như learning feature lớn; không tạo một file page khổng lồ cho 14 nhóm.
  Import đi theo `app -> features -> entities -> shared -> ui`, không barrel hoặc import chéo pages.
- Reuse owning entity khi phù hợp; thêm fixture/read model quản trị theo domain thực sự cần thiết,
  không tạo 14 entity mới chỉ vì có 14 ticket. Dùng generated shape nếu contract đã mô tả đúng;
  dữ liệu chưa có contract là UI read model được ghi rõ, không giả làm API DTO.
- Fixture header ghi lý do và nguồn thay thế khi contract có. Dùng ID ổn định, ngày và số liệu cố
  định, sample data trung tính/`example.test`; không ghi ticket ID vào source/fixture/comment.
- Fixture phải nối được: user → grant → audit; course → cohort → analytics; dataset → question →
  run → evaluation; run → usage ledger → budget. Dashboard tính từ cùng nguồn fixture thay vì
  hardcode một bộ KPI khác. Mọi số AI/analytics đều được nhận diện là dữ liệu mô phỏng.
- Chưa có endpoint thì không thêm `.api.ts`, `.queries.ts` hoặc HTTP handlers mới. State màn hình
  được mô phỏng trực tiếp; chỉ thêm handler khi thực sự cần kiểm tra qua HTTP bằng contract có sẵn.
- State local chỉ chứa draft form và mô hình mô phỏng; không sao chép dữ liệu `useMe()`/React Query
  thật vào store. Preview provider có kiểu giữ kết quả mô phỏng giữa các route; reset/reload trở về
  baseline đã ghi rõ. Derived filter/count/state tính lúc render; event handler thực hiện transition.
- List mock dùng filter/sort và load more, không hứa tổng/page number cho endpoint chưa có contract.
  Detail lookup bằng ID fixture; ID lạ có not-found scenario. Route file mỏng và metadata có locale.
- Namespace chia theo khu vực, đăng ký đầy đủ tại `NAMESPACES`, `AppMessages` và cả ba locale.
  Routes/status/storage keys là named constants; TypeScript strict, `type`, không `any`.

### 5.3. Bộ scenario dùng chung

Mọi màn hình dữ liệu có **loading, empty, error + retry, not found, ready** qua PageShell.
Portal/capability bị cấm có forbidden UX riêng; tài nguyên ngoài scope dùng not found theo rules FE.
Dashboard/analytics/operations thêm stale, unavailable hoặc degraded khi có nghĩa.

Panel scenario cho phép chọn persona/capability/scope và data state độc lập; danh sách persona chỉ
là preset review: full access, identity operator, read-only auditor, scoped organization operator,
AI operator, reviewer và no portal access. Không định nghĩa thêm role nghiệp vụ chính thức.

Mô phỏng hành động dùng trạng thái idle → pending → success/error/conflict với kết quả xác định.
Failure giữ dữ liệu form; cancel không thay đổi dữ liệu; retry không thêm bản ghi trùng trong session
mô phỏng. Conflict/stale revision hiển thị yêu cầu refresh, không tự ghi đè dữ liệu.

Realtime access-change có scenario cấp/thu hồi, mất kết nối, reconnect, event trùng/cũ và session hết
hạn. Panel đổi authoritative fixture rồi kích hoạt event hint; client mô phỏng đọc lại snapshot,
cập nhật menu/action và dedupe thông báo. Không mở socket thật, không đưa permission snapshot của
event thành nguồn cấp quyền. Giao diện chỉ báo kết nối và thông báo cá nhân, chưa xây durable inbox.

## 6. Các giai đoạn thực hiện

| Giai đoạn | Công việc và ticket | Điều kiện hoàn thành |
| --- | --- | --- |
| P0 — Nền tảng | TL-125: route preview, shared shell, navigation, scope/capability model, scenario panel; inventory Astryx và fixture graph | Preview gated đúng; shell/denied/loading hoạt động; danh sách đủ 14 nhóm; một list/detail mẫu xác nhận DS, mobile, locale |
| P1 — User & Access | TL-127, TL-128 và phần access reconciliation TL-125 | Demo user hiện có được grant/revoke; create/invite + initial role; sessions; các tình huống từ chối; realtime/reconnect mô phỏng cập nhật đúng |
| P2 — Quản trị nền tảng | TL-129, TL-130, TL-138; TL-126 dashboard dùng dữ liệu foundation | Course/org/cohort, audit/privacy, settings/flags/announcements có màn hình và action mẫu; dashboard drill-down giữ filter/scope |
| P3 — Vận hành | TL-131; bổ sung health/attention của TL-126 | Event → DLQ → replay, job detail và recovery state chạy được; read/recovery capability độc lập; failure/degraded rõ |
| P4 — AI runtime | TL-132, TL-133; bổ sung usage/cost vào TL-126 | Provider/model/budget → run → timeline → usage liên kết; hết quota, kill switch, retry/cancel và redaction review được |
| P5 — Nội dung & dữ liệu | TL-134, TL-135 | Dataset/license/lineage → question family → variant comparison → review chạy được; unknown/revoked source bị chặn; pinned revision read-only |
| P6 — Evaluation, analytics & rà soát | TL-136, TL-137; hoàn thiện TL-126 và kiểm tra đủ 14 nhóm | Experiment comparison, curriculum/item analytics và data caveats đầy đủ; toàn bộ route/state/locale/DS checklist có bằng chứng review |

Mỗi giai đoạn bàn giao màn hình ready cùng các state/tương tác của chính nó; không để lỗi/rỗng,
responsive hay i18n tới giai đoạn cuối. P3–P5 có thể đổi lịch sau P0/P1 nếu fixture và shared pattern
đã ổn định; kế hoạch không yêu cầu phân công sub-agent. Các dependency backend trong Jira chặn
tích hợp thật, không chặn dựng fixture UI.

## 7. Kịch bản review xuyên màn hình

1. Tìm user → mở detail → grant instructor đúng scope → xem audit → nhận access-change message
   trong recipient scenario → navigation cập nhật → revoke → mất action; không hiển thị thông báo
   cho recipient khác. Mô phỏng offline/reconnect vẫn về snapshot quyền hiện tại.
2. Invite user với instructor → kiểm tra validation/duplicate → pending → thành công có account và
   initial grant cùng lúc; failure không để account nửa chừng. Activation/expiry là policy đề xuất
   được ghi rõ khi review, không khẳng định invitation đã được gửi.
3. Course/cohort → enrollment suspension có lý do → access state đổi và audit xuất hiện → restore;
   attempts/history vẫn hiện. Account suspension và unpublish có nhãn/hậu quả khác.
4. Dashboard attention → event failure/DLQ → xem payload đã redaction → xác nhận replay → job
   progress → completed/failed; thao tác pending không submit lại được.
5. Provider/budget → run detail/timeline → tool-call metadata/output draft → usage ledger; exhausted
   budget chặn run mới trong mock; retry/cancel không tạo thêm publication.
6. Dataset license chưa rõ/revoked → blocked source; dataset hợp lệ → question family → so sánh
   variants → approve/reject; xem lineage và impact khi revoke, không sửa pinned version.
7. Evaluation chọn cấu hình → xem kết quả mẫu → compare chất lượng/chi phí/độ trễ; không đủ bằng
   chứng hiển thị rõ; analytics giữ scope/denominator/sample size và ẩn cohort quá nhỏ.
8. Settings/flags thay đổi → validate → diff/confirm → version history → rollback; announcement
   draft/publish/archive độc lập với quyền portal, feedback luôn nói rõ là thao tác mô phỏng.

## 8. Kiểm tra và tiêu chí hoàn tất mock

Trong quá trình dựng từng giai đoạn: `npm run typecheck`, `npm run lint`, `npm run i18n:check`
và kiểm tra format file đổi. Trước bàn giao/push, chạy bộ gate FE theo AGENTS.md:

```bash
npm run contracts:check
npm run typecheck
npm run lint
npm run format:check
npm test
npm run i18n:check
npm run build
npm run budget:check
```

Chạy Astryx `doctor --built <dir>` theo hướng dẫn CLI trên phạm vi UI đã dựng; ghi rõ phạm vi và
kết quả, không coi đây là thay thế cho lint/visual review. Không nâng bundle budget cùng feature
để che vượt ngưỡng. Ghi lại lỗi baseline riêng nếu có, không sửa generated snapshots bằng tay.

Theo T5 của FE, kế hoạch này **không yêu cầu viết thêm feature tests**. Chạy suite đã có khi liên
quan và kiểm tra trình duyệt trực tiếp; automated feature/E2E mới cần owner yêu cầu riêng. Yêu cầu
regression/security/contract của Jira vẫn áp dụng khi thực hiện chức năng thật.

Checklist bàn giao cho từng ticket:

- [ ] Màn hình/tab/dialog và tương tác trong ma trận đầy đủ; không có action chính chỉ làm cảnh.
- [ ] Mọi route đã mở trong trình duyệt, kể cả deep link/ID không hợp lệ; route chưa làm không link 404.
- [ ] Đủ năm screen states, denied/out-of-scope và state riêng trong ticket; retry/cancel/reset có tác dụng.
- [ ] Đúng Astryx/Trellis theme, tokens, shared pattern; không raw control/palette hoặc theme admin riêng.
- [ ] 375px/tablet/desktop, light/dark, keyboard/focus và reduced motion đã kiểm tra; không tràn ngang trang.
- [ ] `vi/en/zh` đầy đủ cả aria/validation; chuỗi dài tiếng Việt/Trung không cắt action chính.
- [ ] Fixture có liên kết, KPI và detail nhất quán; dữ liệu mock và trạng thái unavailable được nhận diện rõ.
- [ ] Scenario không gọi mutation/email/AI/recovery thật; preview unavailable khi auth mock tắt; không thêm lại NODE_ENV guard đã được owner yêu cầu bỏ.
- [ ] Có route manifest, scenario steps, screenshot theo khu vực/state và kết quả gate ghi trong task index.

Đánh dấu tiến độ là **Mock UI ready** theo từng nhóm; giữ trạng thái triển khai nghiệp vụ tách biệt.
Khi bắt đầu code, đối chiếu lại AGENTS.md/skills và checkout FE vì tài liệu này chỉ ghi baseline ngày lập.

## 9. Điểm cần giữ cho giai đoạn tích hợp thật

Các mock có thể tiến hành ngay với policy đề xuất được nhận diện trong tài liệu review. Trước khi
gắn API thật phải chốt invitation/activation/expiry, permission/delegation/scope và recovery-account
policy; contract pagination/read models; session và ADR WebSocket/same-origin routing; cùng các
quyền AI budget, dataset license, privacy retention và evaluation threshold theo story sở hữu.
Không dùng việc UI đã được duyệt để suy ra các policy này đã được phê duyệt.

Triển khai FE đã được owner cho phép theo phase và yêu cầu commit khi pass. P1 là `51f49b0`;
P2 do owner commit tại `a656dcf` trên `feat/TL-124-admin-access-mock`. P3 đã hoàn tất tại `8692930` cùng
đợt rà nội dung UX; không sửa lịch sử hai commit này. Bằng chứng từng phase được index tại
[task FE](../../../../trellis-web/docs/tasks/TL-124/README.md). Owner đã cho phép push branch FE; không deploy hoặc đổi trạng thái Jira.

## Owner amendment — Chat before P5

Ngày 02/12/2026 owner yêu cầu cập nhật plan và dựng lại trang Chat ngay sau P4, trước P5.
Trình tự hiện tại: P4 `d1f5c1c` → [Chat C0–C3](../TL-9/plan-messaging-mock-ui.md) → P5.
Không đổi số thứ tự các phase Admin. P5 tiếp tục sau Chat `9b038d1` trên `feat/TL-124-admin-content-mock`.

## Owner amendment — Instructor after P5

Ngày 03/12/2026 owner yêu cầu hoàn tất, kiểm tra, commit/push P5 rồi triển khai các phase
[Instructor I0–I6](../TL-3/plan-instructor-mock-ui.md). Admin P6 chưa cần triển khai.
P5 gồm TL-134/TL-135 và chỉnh UX theo phản hồi: câu hỏi/tài liệu dễ hiểu, vấn đề và việc cần làm
ở phần chính, bản dịch đầy đủ, mobile danh sách dọc, evidence/diagnostics mở dần.
