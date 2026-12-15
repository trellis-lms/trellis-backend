# TL-3 — Kế hoạch bổ sung Instructor Portal mock UI

Jira owner: [TL-3 — [EPIC-02] Course Authoring & Publishing](https://tama-nguyen.atlassian.net/browse/TL-3)

> **Outcome** (checked against `origin/main`, 2026-12-15)
> Historical: the Instructor mock UI was delivered in trellis-web (merged `787f044`, later `6aaf581`); the
> "PLAN ONLY" status below is stale. Current scope and evidence are in the trellis-web TL-3 task index.
> Open: runtime integration.

Ngày kiểm chứng: **02/12/2026**. Trạng thái: **PLAN ONLY — chưa triển khai**. Epic owner, các epic
liên quan và 13 ticket trong ma trận dưới đều **To Do** khi đọc Jira. Baseline source:
`trellis-backend 5bf7a12`, `trellis-web 8692930`. Không đổi Jira, source, contract hay trạng thái
hoàn thành nghiệp vụ bằng kế hoạch này.

## 1. Mục tiêu, owner và giới hạn

Hoàn thiện phần Instructor còn thiếu thành các hành trình mô phỏng có thể thao tác và review:
giảng viên tạo bản nháp từ phiên bản cũ → chỉnh điều kiện học và chuẩn đầu ra → sửa câu hỏi bằng
revision mới → giao khóa học cho nhóm được phụ trách → xem bài làm/chấm theo quyền → duyệt tài
liệu và ngừng cung cấp nội dung. Trợ giảng chỉ thấy bài được ủy quyền; quyền đọc không tự sinh
quyền chấm. Instructor và Organization Admin có trách nhiệm khác nhau trong cùng hành trình.

Chọn **TL-3** làm owner tài liệu vì Studio và vòng đời nội dung khóa học là điểm kết nối chính,
và epic này trực tiếp sở hữu versioning, prerequisites, outcomes. Không tồn tại một parent epic
chung cho toàn bộ 13 ticket. TL-2, TL-4, TL-5, TL-7, TL-8, TL-10 vẫn sở hữu acceptance nghiệp vụ
của từng phần; đặt tài liệu ở TL-3 không chuyển ticket, không gom lại backend module và không
đóng các epic liên quan. Khi triển khai được duyệt, task/branch thực thi vẫn theo owner đã thống
nhất; kế hoạch không tự cho phép tạo issue/branch hay comment Jira.

Phạm vi là **FE mock**, dùng fixture có kiểu và transition cục bộ; banner luôn nói dữ liệu minh họa,
thay đổi chỉ trong phiên mô phỏng và tải lại sẽ reset. Không upload file ra ngoài, scan/parse QTI,
khởi chạy LTI, đồng bộ search/RAG, gửi thông báo, lưu điểm hay xuất bản thật. Không tạo endpoint,
handler giả HTTP, database migration, backend permission hoặc generated SDK. Các mô tả bảo vệ
dữ liệu dưới đây là yêu cầu phải thể hiện trong UI/scenario, không phải bằng chứng runtime an toàn.

Các quy tắc nguồn:

- [Backend AGENTS](../../../AGENTS.md), [task planning skill](../../../.agent-skills/task-planning/SKILL.md).
- [Web AGENTS](../../../../trellis-web/AGENTS.md), [mock UI skill](../../../../trellis-web/.agent-skills/mock-ui/SKILL.md),
  [worked example](../../../../trellis-web/.agent-skills/mock-ui/references/learning-mock.md).
- [Business-first UI content](../../../../trellis-web/docs/guide/admin-ui-content.md): áp dụng nguyên tắc
  trách nhiệm, tác động và bước tiếp theo cho Instructor; không bê công cụ vận hành vào Studio.
- [Admin plan](../TL-124/plan-admin-mock-ui.md) và [FE phase index](../../../../trellis-web/docs/tasks/TL-124/README.md).
  P1–P3 đã có mock; P4/P5 là vùng cần phối hợp, không tự coi là đã làm xong.

## 2. Jira: exact title, parent và acceptance cần review

Mọi hàng dưới được đọc cả description/acceptance và parent qua Jira ngày 02/12/2026, trạng thái
**To Do**. Cột cuối tóm tắt điều kiện cần hiện trong mock, không thay thế ticket gốc. DoD Jira yêu
cầu real integration/authorization và verification ở giai đoạn runtime; mock không đạt DoD đó.

| Ticket và exact title | Parent được xác minh | Điều kiện và ranh giới cần thể hiện |
| --- | --- | --- |
| [TL-15 — [UC-003] View delegated submissions](https://tama-nguyen.atlassian.net/browse/TL-15) | TL-2 — [EPIC-01] Identity & Access Management | Chỉ bài được delegate, đúng course và thời hạn; unassigned/expired/cross-course bị từ chối; đọc không bao gồm chấm; lifecycle delegation chưa chốt. |
| [TL-19 — [UC-007] Edit and publish a new course version](https://tama-nguyen.atlassian.net/browse/TL-19) | TL-3 — [EPIC-02] Course Authoring & Publishing | Published version bất biến; tạo draft mới; enrollment/attempt cũ giữ reference; migration và chọn edition cho enrollment mới là quyết định riêng. |
| [TL-20 — [UC-008] Configure lesson prerequisites](https://tama-nguyen.atlassian.net/browse/TL-20) | TL-3 — [EPIC-02] Course Authoring & Publishing | Chặn cycle, prerequisite ngoài scope/không truy cập được; completion/score phải được server đánh giá khi tích hợp; chi tiết tổ hợp rule còn cần duyệt. |
| [TL-21 — [UC-009] Tag CEFR and Chinese learning outcomes](https://tama-nguyen.atlassian.net/browse/TL-21) | TL-3 — [EPIC-02] Course Authoring & Publishing | Taxonomy có version; kiểm language/framework; CEFR và chuẩn tiếng Trung độc lập, không quy đổi tự động; HSK/taxonomy tiếng Trung/version chưa được chốt. |
| [TL-27 — [UC-015] Create revisioned question bank](https://tama-nguyen.atlassian.net/browse/TL-27) | TL-5 — [EPIC-04] Assessment & Grading | Stem/type/option ID ổn định/đáp án/điểm/difficulty/skill tag; thiếu correct answer hoặc trùng option ID bị chặn; sửa revision đã dùng tạo revision mới; quiz/attempt cũ giữ key; learner không nhận key; initial types single-choice và exact-answer. |
| [TL-91 — [FE] Integrate question bank authoring UI](https://tama-nguyen.atlassian.net/browse/TL-91) | TL-27 — [UC-015] Create revisioned question bank | Reuse form create/revise, validation actionable và revision state; runtime mới persist qua API; không ghi đè published revision. Mock là chuẩn bị UI, chưa hoàn tất ticket integration. |
| [TL-32 — [UC-020] Manually grade long-form submissions](https://tama-nguyen.atlassian.net/browse/TL-32) | TL-5 — [EPIC-04] Assessment & Grading | Scope theo bài được giao; original grade bất biến; append adjustment chứa actor/time/reason/old/new; unauthorized bị chặn; rubric, regrade/appeal/scoring chưa phải policy đã duyệt. |
| [TL-37 — [UC-025] Create cohort and assign instructor](https://tama-nguyen.atlassian.net/browse/TL-37) | TL-4 — [EPIC-03] Catalog, Enrollment & Learning | Chỉ authorized admin sửa cohort/membership/instructor assignment; Instructor xem nhóm được giao. Không cấp cho Instructor nút tự giao lớp; organization/ownership policy chưa chốt. |
| [TL-38 — [UC-026] Assign course to cohort](https://tama-nguyen.atlassian.net/browse/TL-38) | TL-4 — [EPIC-03] Catalog, Enrollment & Learning | Instructor được giao nhóm mới assign đúng course/edition và due date; exception phải review; unrelated instructor bị chặn; notification failure độc lập core assignment; assignment không tự đồng nghĩa enrollment. |
| [TL-44 — [UC-032] Upload and review learning documents](https://tama-nguyen.atlassian.net/browse/TL-44) | TL-7 — [EPIC-06] Search & Content Ingestion | Private/course-scoped, MIME/size/checksum/license/provenance/scan; READY hoặc REJECTED/NEEDS_REVIEW; approval có quyền; chỉ approved + published mới đủ điều kiện index; duplicate không gộp ACL; unapproved/revoked không được truy xuất. |
| [TL-60 — [UC-048] Import question bank using QTI](https://tama-nguyen.atlassian.net/browse/TL-60) | TL-10 — [EPIC-09] External Integration & Privacy | QTI version/subset phải thống nhất; validate archive/mapping; reject unsupported/invalid/unauthorized; không partial corruption; export/round-trip còn cần refine. |
| [TL-61 — [UC-049] Connect external tool using LTI 1.3](https://tama-nguyen.atlassian.net/browse/TL-61) | TL-10 — [EPIC-09] External Integration & Privacy | Organization Admin sở hữu kết nối/deployment; Instructor chỉ chọn tool đã được duyệt trong scope. Invalid/untrusted launch bị từ chối; không bypass course ACL; deployment/launch/identity mapping phải duyệt trước runtime. |
| [TL-64 — [UC-052] Unpublish lesson and revoke RAG access](https://tama-nguyen.atlassian.net/browse/TL-64) | TL-8 — [EPIC-07] AI Tutor & RAG | Có quyền + lý do; authoritative revoke/unpublish, audit/event; read/asset/search/RAG recheck, cleanup async; worker dừng/stale index/late publish không khôi phục quyền; historical grades giữ nguyên. |

Parent objectives đã đọc: TL-2 scoped identity/delegation; TL-3 immutable course authoring; TL-4
edition enrollment/learning/cohorts; TL-5 revisioned assessment/authoritative grades; TL-7 approved
private source/search; TL-8 permitted grounded assistance/revocation; TL-10 integrations ngoài core
MVP, yêu cầu được duyệt trước thực thi. Không suy diễn Instructor có quyền admin từ tên epic.

## 3. Hiện trạng source: phân biệt thiếu màn và thiếu hành vi

`Partial` nghĩa đã có route/thành phần nhưng chưa có toàn bộ hành trình. `Missing` nghĩa chưa tìm
thấy capability tương ứng trong các file đã kiểm chứng, không có nghĩa toàn portal trống. Tài liệu
này chưa chạy browser QA; nhận định là **source evidence**, không khẳng định screenshot đã pass.
Một screenshot có nút hoặc badge không chứng minh onClick, form, scope hay transaction tồn tại.

| Khu vực | Phân loại thực tế | Bằng chứng source và phần cần bổ sung |
| --- | --- | --- |
| Khung Instructor | Partial, có shell | [LearningShell](../../../../trellis-web/src/features/learning/shell/LearningShell.tsx), [Studio layout](../../../../trellis-web/src/app/[locale]/(protected)/studio/layout.tsx): sidebar desktop, locale/theme, **mobile Menu đã có**; persona/scope hiện chưa là capability matrix, một số link đi learner screen. |
| Course versioning | Missing | [CourseStudioPage](../../../../trellis-web/src/features/learning/studio/CourseStudioPage.tsx), [StudioSettingsTab](../../../../trellis-web/src/features/learning/studio/StudioSettingsTab.tsx): content/details/settings, draft/published badge; chưa có version history/snapshot/new-version journey. |
| Lesson prerequisites | Missing | Outline có selection nhưng `LessonEditor` luôn đọc `STUDIO_COURSE.openLesson`; chưa có dependency editor/graph validation. Phải nối selected lesson trước để tránh sửa nhầm bài trong mock. |
| CEFR/Chinese outcomes | Partial hiển thị, thiếu taxonomy | Editor có objectives/tags tự do; chưa có taxonomy ID/version/language hoặc framework validation. Không coi tag văn bản là CEFR/HSK outcome editor. |
| Publish | Partial | [PublishPreflightPage](../../../../trellis-web/src/features/learning/studio/PublishPreflightPage.tsx): checklist chặn fail/pending; Recheck/Publish chưa có transition và chưa liên kết draft version/outcomes/prerequisites/source eligibility. |
| Question bank | Partial | [QuestionBankPage](../../../../trellis-web/src/features/learning/studio/QuestionBankPage.tsx): search hoạt động, frozen/usedBy metadata; Create/Edit/New revision chưa có handler. [studio.types](../../../../trellis-web/src/entities/learning/studio.types.ts) mới có revision metadata, prompt/points nằm ở question. |
| Assessment composition | Partial, cần reuse | [AssessmentAuthorPage](../../../../trellis-web/src/features/learning/studio/AssessmentAuthorPage.tsx): add/remove selected revision IDs hoạt động, publish inert; reference pinning là nền để review tác động câu hỏi, không dựng quiz builder mới. |
| Delegated submission | Missing | [teaching.types](../../../../trellis-web/src/entities/learning/teaching.types.ts) và [GradingQueuePage](../../../../trellis-web/src/features/learning/studio/GradingQueuePage.tsx): chưa có delegation target/scope/expiry, queue đang lấy toàn bộ fixture. |
| Manual grading | Partial | Queue có waiting/marked cards và nút Chấm inert; thiếu actual response, rubric/feedback, adjustment history, quyền chấm và đối chiếu điểm trước/sau. Không hiển thị waiting `undefined` score thành điểm 0. |
| Cohort/instructor assignment | Missing ở Instructor | [StudentsPage](../../../../trellis-web/src/features/learning/studio/StudentsPage.tsx) là learner rows/progress; thiếu lớp được giao, nguồn assignment và thời hạn. Admin cohort governance đã có trong P2, không copy sang Instructor. |
| Course-to-cohort assignment | Missing hành trình | [/studio/assignments route](../../../../trellis-web/src/app/[locale]/(protected)/studio/assignments/page.tsx) dùng learner `AssignmentsPage`; danh sách bài tập không phải form assign course/edition/due-date/exception. |
| Upload/approval | Partial | [/studio/resources route](../../../../trellis-web/src/app/[locale]/(protected)/studio/resources/page.tsx) dùng learner [ResourceLibraryPage](../../../../trellis-web/src/features/learning/learner/ResourceLibraryPage.tsx); có scan pending/clean/rejected, upload inert; không có review/license/provenance/approval. Clean không đồng nghĩa approved/published. |
| QTI import, LTI selection, unpublish/revoke | Missing | Chưa có route/constants/form/transition tương ứng trong [studio.routes](../../../../trellis-web/src/shared/constants/routes/studio.routes.ts) và các trang Studio đã đọc. Không tuyên bố đã kiểm chứng integration runtime. |

Giữ các course/question/assessment/resource IDs đang có; bổ sung relationship có kiểu thay vì
tạo lại bộ demo độc lập. Source hiện có các câu essay/multi-choice/short-answer rộng hơn initial
scope TL-27; không vì fixture đã có enum mà tuyên bố tất cả loại được support runtime.

## 4. Phân trách nhiệm và tránh trùng Admin

| Trách nhiệm | Instructor / TA trong kế hoạch | Admin và phần ngoài kế hoạch |
| --- | --- | --- |
| Tổ chức, lớp và người dạy | Danh sách lớp được giao, membership đã được phép đọc; thông tin ai phụ trách; assign course trong scope | TL-37/admin P2 sở hữu create cohort, membership, assign instructor; không có nút self-assign hoặc chỉnh toàn tổ chức. |
| Câu hỏi | Tự soạn câu hỏi thuộc course/bank được giao, revisions, preview và import staging | Admin P5/TL-134 sở hữu review queue, family/master/variant, comparison và bulk approve/reject. Reuse entity/reference, không thêm review engine vào Studio. |
| Tài liệu | Upload mẫu, provenance/license và approval theo capability trong course; xem tác động tới lesson | Admin P5/TL-135 sở hữu dataset governance, lineage toàn hệ thống, reindex; giữ cùng source ID/version/license/eligibility semantics. |
| AI | Hiện trạng nội dung có thể dùng để hỗ trợ học tập, mô phỏng bị thu hồi truy cập | Admin P4/TL-132–133 sở hữu provider, budget, run/tool timeline, retry/cancel; Instructor không thấy credential/config/token ledger hoặc job controls. |
| QTI/LTI | QTI import draft preview; chọn tool/course-resource link được duyệt | Admin sở hữu LTI connection/deployment/issuer/identity mapping; không có client-secret/JWKS form hoặc external launch thật trong Instructor mock. |
| Hủy xuất bản | Chọn lesson/version, xem ảnh hưởng, nêu lý do và xem blocked access | Admin operations sở hữu retry/rebuild/reindex; Instructor không cần thao tác worker để nội dung ngừng truy cập trong scenario. |

Không để Instructor import admin feature pages/studio internals của nhau. Dữ liệu/read model có thể
chia sẻ ở owning entity; helper app-agnostic đã có có thể dùng lại đúng tầng. Khi Admin P4/P5 đổi
source/question shape, thống nhất field và fixture links trước, không tạo bản sao song song.

## 5. Sitemap và hành trình review

Route dưới bỏ locale để dễ đọc, vẫn khai báo constants tại `studio.routes.ts`, dùng next-intl Link.
Tiếp tục **`/[locale]/(protected)/studio` đang có**, không tạo portal thứ hai. Page route mỏng,
locale metadata đầy đủ, giữ `RequireAuth` parent. Các màn/transition mô phỏng bổ sung chỉ được bật
khi `mockedDomains().has(MOCK_DOMAIN.AUTH)`; khi tắt, new-only routes trả not found và không có
mock actions/nav. Existing routes giữ hành vi baseline ngoài nhánh mock, không tự gắn runtime API.
Không gate theo NODE_ENV và không tự thêm fake permission vào token, `useMe` hoặc `PERMISSIONS`.

| Trang/route hoặc panel | Nội dung và tương tác phải thao tác được |
| --- | --- |
| `/studio` hiện có | Course list giữ lại; filter course/version state; dẫn tới studio và attention items từ chính fixture, không thêm KPI tùy ý. Nav có khu vực Nhóm giảng dạy, Bài được giao, Tài liệu với scope phù hợp. |
| `/studio/courses/[courseSlug]` hiện có | Chọn lesson đổi đúng editor; unsaved draft indication; lưu cục bộ có kết quả; Version summary, prerequisite/outcome entry points, source links; read-only khi xem published snapshot. Không sửa outline ngoài nhu cầu kết nối các flow này. |
| `/studio/courses/[courseSlug]/versions` mới | Lịch sử draft/published/unpublished, author/time/change summary; chọn hai bản để so sánh nội dung, outcomes và prerequisite; xem version cũ read-only; Create new draft dialog chọn source version và mô tả thay đổi. |
| Lesson prerequisite panel trong CourseStudio | Chọn lesson/assessment từ cùng course version; điều kiện hoàn thành hoặc score minh họa; danh sách phụ thuộc và accessible text graph; add/remove, cycle/self-link/out-of-scope validation; preview khóa/mở theo learner fixture, có nhãn mô phỏng. |
| Lesson outcomes panel trong CourseStudio | Chọn language/framework/taxonomy version, tìm outcome, add/remove; chip có tên kỹ năng và level; CEFR và Chinese outcomes độc lập. HSK chỉ là bộ mẫu được đánh dấu chưa chốt, không tự đặt phiên bản chính thức. |
| `/studio/courses/[courseSlug]/publish` hiện có | Preflight từ draft hiện tại; chặn pending/invalid; back-to-fix đúng panel; summary version mới và pin cũ; Publish simulation confirmation và snapshot mới cục bộ, không claim enrollment migration. |
| `/studio/question-bank` hiện có; `/studio/question-bank/new`; `/studio/question-bank/[questionId]` mới | Search/filter scope/type/revision, create/edit form, revision selector, history và used-by; frozen revision chỉ xem; New revision sao chép nội dung vào draft mới; compare old/new. QTI entry point ở đây. |
| `/studio/question-bank/import` mới | Wizard Chọn gói mẫu → Ánh xạ/kiểm tra → Review → Nhập vào bản nháp; hiển thị accepted/unsupported/invalid/conflict rows; retry/cancel an toàn; import tạo draft revisions cục bộ chỉ sau confirm. |
| `/studio/grading` hiện có; `/studio/grading/[submissionId]` mới | Scoped queue, search/filter waiting/marked/delegated, empty explanation; detail có đề + response + pinned question/rubric + prior results, feedback và grade adjustment timeline. TA read-only không có form chấm nếu chỉ có delegation đọc. |
| `/studio/cohorts`; `/studio/cohorts/[cohortId]` mới | My teaching groups, active assignment scope/period, permitted membership và assigned course versions; read-only instructor assignment; không có create cohort/assign teacher. Link tới course assignment trong cùng scope. |
| `/studio/assignments` hiện có thay nội dung Instructor | Instructor course-to-cohort list, course version/nhóm/due date/exception/status; Create/edit draft dialog, affected learner preview từ membership fixture. Không đổi learner `/learn` assignments. |
| `/studio/resources` hiện có; `/studio/resources/[assetId]` mới | Instructor resource list tách khỏi learner screen; upload mẫu, course/version/lesson relation, MIME/size/scan/license/provenance/review/publication; detail approve/reject/resubmit theo capability; không hiện nguồn ngoài scope. |
| External tool panel tại lesson editor | Tool picker từ approved deployment fixture; xem resource link/course scope; invalid/untrusted/expired/mismatched launch chỉ là scenario feedback, không gọi external site. Chưa có tool hợp lệ thì empty với hướng dẫn liên hệ người quản lý, không có nút Connect giả. |
| Unpublish/revoke dialog tại lesson/version | Chọn đúng lesson/version, reason, impact preview, xác nhận; sau simulation authoritative access blocked ngay, cleanup trạng thái riêng; history/grades vẫn xem theo quyền. Không tự thêm action revoke toàn khóa nếu scope ticket chưa được duyệt. |

Mỗi detail mới lookup ID/slug từ fixture thật của phiên mô phỏng; ID lạ hoặc ngoài scope dùng cùng
not found. Không trả một sample record cho mọi tham số như mock đầu tiên. Không thêm route rỗng;
nav chưa có màn là inert, có mô tả chưa khả dụng. Không link tới admin-preview để thực hiện nghiệp
vụ thật; chỉ liên kết giữa các màn demo đã tồn tại và vẫn giữ nhãn mô phỏng.

### 5.1. Course version → prerequisites → outcomes → publish

1. Mở published v1: toàn bộ snapshot read-only, hiển thị reference đang dùng và nút tạo bản nháp mới
   nếu có capability. Draft tạo từ v1 có ID khác, giữ v1 nguyên vẹn. Nếu đã có draft thì đề xuất mở
   draft đó, không silently tạo thêm nhiều bản; đây là quy tắc demo cần product chốt cho runtime.
2. Chọn lesson trong outline phải đổi cả heading, fields, prerequisites/outcomes/source links;
   state editor keyed theo lesson/version. Nếu có thay đổi chưa lưu, confirm discard hoặc giữ lại;
   không dùng effect để reset chuỗi state theo selected ID.
3. Prerequisite editor xác thực self-link/cycle và scope; cycle error nêu chuỗi bài theo tên trong
   scope. Rule score có min/max và required value; không tạo default AND/OR sản phẩm khi chưa duyệt.
   Demo dùng một rule-combination preset được ghi rõ ở scenario panel.
4. Outcomes hiển thị taxonomy/version chưa chọn, invalid/retired ID và mismatch language; giữ input
   khi thất bại. Không suy level tiếng Trung từ CEFR hoặc đổi level tự động khi đổi language.
5. Preflight tính từ đúng draft, approved source và assessment revision đã chọn. Retry mô phỏng
   không tự biến mọi fail thành pass. Published snapshot mới chỉ chứa state đã lưu; toast nói
   “Đã mô phỏng tạo phiên bản …”, enrollment/attempt cũ vẫn trỏ v1. Migration chưa duyệt không có CTA.

### 5.2. Author question và import QTI

Form chung create/revise dùng draft payload có stem, type, points, difficulty, language, skill tag;
single-choice có option ID ổn định khi reorder, ít nhất một correct answer theo preset single-choice;
exact-answer có tập đáp án chấp nhận minh họa. Normalization/case/diacritic/scoring policy chưa duyệt
hiện rõ giới hạn, không giả deterministic engine. Types ngoài initial scope chỉ hiển thị fixture
read-only hoặc nhãn cần chốt, không tự mở rộng TL-27 bằng enum hiện tại.

Prompt/options/key/points phải nằm trong **revision snapshot**, không ở mutable question root để
revision cũ bị đổi nội dung khi edit. Reuse question IDs và `selectedRevisionIds` hiện có, chuyển
display read model của assessment sang selected revision tương ứng trong nhánh mock. Khi tạo r3
từ frozen r2, preview so sánh cho thấy quiz/attempt đang giữ r2, không tự thay reference. Action
update assessment draft sang r3 chỉ xuất hiện với quyền chỉnh assessment draft và confirm riêng.
Learner-facing data không import instructor answer-key fixture; hiding JSX không đủ ngăn bundling key.

QTI không đọc hay giải nén gói thật. Picker chọn bộ fixture “hợp lệ”, “không hỗ trợ”, “mapping thiếu”,
“trùng câu hỏi”, “kết quả chưa biết”; có thể chọn tên file local cho review metadata nhưng không upload
hay tuyên bố file đã scan. Version/subset ghi “bộ mẫu đang review”; không claim QTI compliant. Nếu có
row lỗi blocking thì không commit một phần. Save failure giữ staging/draft, retry không nhân đôi rows
trong phiên. Chỉ sau confirm mới append các draft revision hợp lệ; không tự publish và không có Export
vì round-trip chưa thuộc scope đã duyệt.

### 5.3. Delegation và manual grading

Queue lấy submission IDs qua course/cohort assignment hoặc delegation còn hiệu lực tại thời điểm
scenario cố định. Expired/revoked/cross-course deep link không tiết lộ tên học viên, bài làm hoặc
answer key. Banner bài được ủy quyền nêu phạm vi và hết hạn bằng ngày locale; không dùng tên role
Teaching Assistant để cấp tất cả quyền. Creation/revocation delegation là thông tin read-only của
fixture; chưa thêm nút quản lý lifecycle khi TL-15 chưa chốt policy.

Detail phải có actual response mẫu, pinned prompt/question revision/rubric version, attachment
metadata được phép và grade history. Chưa chấm hiển thị “Chưa có điểm”; không biến thiếu điểm thành
0 như expression `pointsAwarded ?? 0` hiện tại. Rubric minh họa có tiêu chí/max và feedback; total
được tính khi render. Rubric không phải yêu cầu đã được Jira duyệt: cung cấp preset để review, không
khẳng định tính điểm chính thức. Grade adjustment yêu cầu reason, old/new score và actor/time mẫu,
không sửa original entry. Lưu nháp feedback riêng với confirm điều chỉnh; feedback release/appeal
chưa chốt thì không tự gửi hoặc thông báo học viên đã nhận.

Confirm nêu học viên/bài/khóa và tác động điểm hiệu lực; double submit khi pending bị chặn. Scenario
version conflict giữ input, hiện grade history mới và yêu cầu review lại thay vì silently overwrite.
Read-only TA vẫn xem được response đã delegate nhưng không nhận answer key/grade form trừ capability
được cấp riêng và đúng scope. “Adjustment được ghi trong mô phỏng” khác “điểm đã được lưu trên hệ thống”.

### 5.4. Cohort assignment, nguồn học liệu và thu hồi

Course assignment picker chỉ có cohort mà actor được assigned; chọn published course version và
dueAt có timezone hiển thị. Preview membership/exception lấy cùng fixture, không tự enroll thành viên.
Exception editor mẫu cho learner được phép, reason và due override; approved business semantics
chưa có thì giữ dưới nhãn đề xuất, không bỏ qua validation. Existing duplicate assignment/version
scenario chỉ cho mở bản hiện có, không silently ghi đè. Notification failure sau core assignment
mô phỏng vẫn giữ assignment với status thông báo riêng; không nói email đã gửi.

Resource workflow tách rõ **đã chọn mẫu → đang kiểm tra → cần review/đã từ chối → đủ điều kiện duyệt
→ đã duyệt → được dùng trong phiên bản đã xuất bản**. Scan clean chỉ là một điều kiện, license
unknown không được approve. Inspector xem MIME/size, nguồn, quyền sử dụng, file/hash version, nơi
đang dùng; rejected text cho bước sửa tiếp theo. Duplicate hash ở hai course vẫn hai ACL/reference;
không tự deduplicate quyền. Chỉ actor có approval capability trong course mới được approve/reject;
không mặc định uploader được tự duyệt, dùng preset pending policy. Không giả download URL có hiệu lực;
download/preview chưa có file mẫu an toàn thì disabled với lý do, không link 404.

Unpublish confirmation hiển thị lesson/version, những nơi dùng từ fixture và điều gì chưa biết;
reason bắt buộc, explicit acknowledgment và nút Hủy rõ. Sau confirm, scenario lập tức chặn content,
asset/search snippet/RAG citation preview được liên kết; hiển thị “Truy cập đã chặn trong mô phỏng,
việc dọn dữ liệu tìm kiếm đang chờ” thay vì “RAG đã xóa hoàn toàn”. Có scenario worker stopped/stale
index/in-flight citation/late publish, tất cả vẫn blocked. Không gọi worker hoặc hứa thời gian dọn.
Historical grades/pinned attempts không đổi; route unauthorized không lộ revoked text. Republish
là quyết định riêng, không có Undo tự phục hồi quyền.

## 6. Fixture graph, state và cấu trúc FE

Tiếp tục `entities/learning` làm owning UI read model của Studio, bổ sung file theo capability thay
vì 13 entity theo 13 ticket. Tên dự kiến: `courseVersion.types/constants/fixtures`,
`questionAuthoring.types/constants/fixtures`, `instructorScope.types/constants/fixtures`,
`contentSource.types/constants/fixtures`; giữ và mở rộng `studio.*`, `teaching.*` khi responsibility
đã đúng. Đây là UI-shaped types có header fixture nói chưa có API và nguồn thay thế khi contract
được duyệt; không tự chế DTO giống backend. Không tổ chức lại các feature không liên quan.

```text
actor + capability + resource scope + fixed scenario time
  → instructor assignment → cohort + permitted membership
  → course → version → lesson → prerequisite edges + taxonomy outcomes
                     → resource reference → asset/source version + review/license/eligibility
                     → assessment → explicit question revision snapshot
cohort + course version → course assignment + learner exceptions
learner + pinned assessment → submission/response + original grade + appended adjustments
delegation → explicit submission IDs + course + expiry + permitted read actions
approved tool deployment → permitted course/resource link (mock metadata only)
source/lesson revoke → access denied + cleanup pending, without changing grade history
QTI staging → mapped draft revisions → existing question bank IDs
```

- Dùng ID ổn định, ISO timestamp cố định và actor/time từ scenario; không dựa đồng hồ máy để demo
  delegation bất chợt hết hạn. Mọi reference tồn tại, used-by/count/impact lấy từ cùng graph.
- Baseline có ít nhất: course English + Chinese; published v1, draft v2; learner pinned v1; prerequisite
  chain hợp lệ và invalid-cycle preset; CEFR và Chinese taxonomy tách rời; frozen + editable question;
  waiting + graded submission; assigned + unrelated cohort; active/expired/revoked delegation; nguồn
  clean-unapproved, approved-published, rejected, unknown-license, revoked-stale-index; approved và
  invalid tool; QTI valid/invalid mapping. Sample data trung tính, `example.test`, không ticket ID trong source.
- Instructor simulation provider đặt trong feature/layout mock branch, giữ local transitions giữa
  các route Studio; reset/reload về baseline, không persistence/localStorage khi chưa có nhu cầu.
  State chỉ là draft form/simulation, không copy React Query/useMe server state vào store.
- Form state dùng `useState`/reducer hoặc typed preview model; selectors derive filters/counts/score
  khi render; transition trong event handler, không chain effect. Side effect chỉ cho external system
  thực sự và không phát sinh integration trong scope này.
- Feature tiếp tục dưới `features/learning/studio/`, nhóm component theo nhiệm vụ khi cần;
  shared helper chỉ đưa vào `features/learning/shared/` khi dùng chung. Giữ
  `app → features → entities → shared → ui`; không import learner pages vào Instructor mới,
  không import admin pages/provider để “đóng vai admin”. Route constants và scenario/status là named constants.
- Không thêm `.api.ts`, `.queries.ts`, raw fetch hoặc mock handler cho capability chưa có endpoint.
  Entity `course` có API runtime hiện tại nằm ngoài kế hoạch; không trộn nó với fixture version graph.
- Guard/layout mới không sửa global auth/token; scenario capabilities là kiểu riêng không giả API
  permission catalog. Preview có thể mô phỏng denied trong phiên signed-in, không vượt RequireAuth.

## 7. Năm trạng thái, quyền và lỗi theo phạm vi

Mọi màn dữ liệu dùng `PageShell` với `loading`, `empty`, `error`, `notFound`, `ready`. Không tạo
HTTP request chỉ để đạt năm state; panel scenario chọn state độc lập với capability/scope. Giữ shell
và filter khi retry, skeleton theo shape, input sau failed mutation; error không biến thành empty.
Capability denied ở khu vực chung giải thích không có quyền thao tác; resource ngoài scope/ID lạ
đều cùng `notFound`, không leak existence. Scene state không tự cấp quyền hoặc bypass action guard.

| Nhóm màn | Empty/Not found và lỗi bắt buộc ngoài ready/loading |
| --- | --- |
| Version/course/lesson | Chưa có version mới → Create draft nếu có quyền; version/lesson lạ hoặc not yours → not found; preflight invalid, unsaved/conflict, publish failure giữ draft. |
| Prerequisite/outcome | Chưa có rule/tag → giải thích tự do học/chưa gắn outcome; taxonomy unavailable/retired và validation khác empty; không hiển thị tên prerequisite ngoài scope. |
| Question/detail/import | Bank chưa có câu hỏi khác search no results; ID/revision lạ not found; missing key, duplicate option ID, unsupported type/import mapping conflict, pending/unknown outcome không có toast thành công. |
| Queue/submission | Không có bài trong quyền đọc khác filter không khớp; delegation expired/revoked/cross-course not found; read-only TA ready không có controls chấm; save/conflict giữ feedback. |
| Cohort/assignment | Chưa có lớp được giao → nhờ người quản lý phân công; scope mismatch not found; stale membership/duplicate assignment/due error; thông báo thất bại khác assignment thất bại. |
| Resources/tools/revoke | Chưa có tài liệu/tool hợp lệ → next step trong trách nhiệm; rejected/unknown license/approval denied; invalid launch; revoked dù index stale; cleanup unavailable khác access allowed. |

Local capability matrix tối thiểu:

| Persona scenario | Cho phép và giới hạn |
| --- | --- |
| Assigned instructor | View assigned course/cohort; edit draft, question hoặc assign course chỉ khi từng capability có mặt; publish/approve/unpublish/grade độc lập, không role shortcut. |
| Instructor read-only | View permitted content/history, không mutation; direct action handler vẫn kiểm scope/capability. |
| TA delegated read | Chỉ explicit submission IDs trong course + expiry; không course-wide students list, question key hoặc grade adjustment. |
| TA có capability chấm riêng | Chỉ submission được cấp cả read + grade đúng scope; UI thể hiện nguồn quyền riêng, không suy từ delegated read. |
| Unrelated/expired/revoked actor | Không thấy row/nav/sensitive content; direct URL cùng not found; chuyển scenario khi dialog mở phải recheck trước submit. |
| Organization admin reference | Dùng để giải thích nguồn phân công/tool đã duyệt; không thêm admin mutation vào Instructor; admin quyền tổng thể không được suy diễn trong local model. |

## 8. UX, Design System, mobile và i18n

Màn hình mặc định trả lời: **đang làm gì, ảnh hưởng ai/nội dung nào, bước tiếp theo là gì**.
Title dùng tên course/lesson/question/cohort; ID kỹ thuật nằm trong chi tiết thu gọn chỉ khi cần và
có capability. Không đưa revision UUID, checksum, worker lag hoặc RAG jargon thành thông tin chính.
Revision/version vẫn hiện bằng nhãn dễ hiểu khi đó là đối tượng quyết định. Diagnostics không có
raw payload, thông tin người học ngoài scope, credential hoặc unrestricted controls.

- Reuse Astryx và theme Trellis hiện có. Khi triển khai đọc block/template gần nhất và props bằng
  CLI `npm exec -- astryx component <Name>` trước dùng; `Button`, `Badge`, `TextInput`, `TextArea`,
  `Selector`, `Dialog`, `EmptyState`, `Skeleton`, `ProgressBar`, toast theo đúng API. Không tự vẽ controls.
- Token-only: `bg-canvas`, `bg-surface`, `bg-surface-sunken`, `border-border`, `text-fg`,
  `text-fg-muted`, `bg-info-subtle` + `text-fg-brand` cho selection; danger/success/warning đúng nghĩa;
  `rounded-control/card/dialog`; motion/z-index tokens. Không raw màu, palette class, shadow mới hoặc
  override Astryx tokens; theme/generated CSS không thay khi chưa có gap được duyệt. Icon từ `@/ui/icons/lucide`.
- Giữ mobile **Menu** đang có trong LearningShell; không áp dụng horizontal primary nav trong worked
  example cũ. Tại 375px Menu mở thành panel danh sách, có close/navigate/expanded state; nội dung không
  đẩy topbar/locale/theme ra ngoài. Không nhét 13 nav items thành thanh ngang.
- Version/question comparison và rubric chuyển thành stacked cards trên mobile; table có card view
  hoặc scroll chỉ cục bộ khi cần, không làm page ngang; các course/lesson tabs dài dùng selector/stacked
  navigation phù hợp. `min-w-0` tại grid content, label dài và Chinese không bị ép khỏi viewport.
- All chrome, aria-label, status/error/reason hints và feedback qua `vi`, `en`, `zh`; namespace theo
  khu vực `learning`/instructor tương thích cấu trúc hiện có. Nếu thêm namespace phải đăng ký messages,
  NAMESPACES/AppMessages và parity. Course/question/response data giữ nguyên ngôn ngữ của nội dung.
  Date/time/number/points qua locale formatter và ICU placeholders, không nối câu thủ công.
- Dialog có heading/description, focus trap/return, Escape khi an toàn, nút Hủy luôn rõ; destructive
  action cần reason và explicit confirmation của đúng resource. Validation gắn field, error summary
  focusable; pending aria-busy/loading, chặn double click và giữ input sau failure.
- Keyboard hoàn thành được menu, form, reorder options bằng nút lên/xuống thay drag-only, rubric,
  compare và confirm. Status có text/icon không chỉ màu; progress có label; focus ring/reduced motion;
  tablist nếu giữ phải có keyboard navigation/tabpanel semantics đúng, không chỉ aria-selected.
- Scenario panel thu gọn riêng khỏi sản phẩm: capability/scope/time/data-state, Reset và cases fail.
  Không bắt người dùng đọc lỗi sản phẩm rồi “đổi fixture”; local-only banner vẫn xuất hiện trên detail
  và dialog. Chỉ hiển thị report/contact action khi có đường dẫn thật, không nút giả thành công.

## 9. Phases, dependencies và checkpoint

Đây là thứ tự đề xuất triển khai sau khi owner duyệt, không phải lệnh thực thi ngay. Mỗi phase gồm
locale, mobile, five states và browser verification; không dồn tới phase cuối. Không đổi Jira status
theo phase mock. Không cam kết thời gian khi policy còn mở.

| Phase | Phạm vi | Dependency / checkpoint để sang bước tiếp |
| --- | --- | --- |
| I0 — Khung và fixture liên kết | Confirm route strategy/scope, capability model, mock-only branch, banner/scenario/reset, graph IDs; giữ protected auth và Menu; sửa selected lesson/editor connection vừa đủ | Tất cả existing Studio route còn render; mock off không mở new-only route/action; không sửa runtime API/token; question/source shapes thống nhất với Admin P4/P5 nếu đang triển khai song song. |
| I1 — Course versions và learning rules | TL-19/20/21; version list/compare/new draft, selected lesson editor, prerequisite/outcome panels và publish-preflight composition | v1/enrollment/attempt immutable; v2 edit/publish simulation chỉ tạo snapshot mới; cycle/mismatch/stale taxonomy errors; unknown migration/HSK policy không được tự chốt. |
| I2 — Question revision authoring | TL-27/91; create/revise form + history/diff, explicit snapshot payload, reuse assessment author references | r2 frozen không đổi khi tạo r3; missing key/duplicate option IDs bị chặn; initial type subset rõ; learner bundles không kéo answer-key fixture; admin review không bị duplicate. |
| I3 — Teaching groups và course assignment | TL-37 read-only + TL-38; my cohorts/detail, scope/instructor information, replace Instructor assignments page | No self-assign/cohort management; correct course version/due/exception preview; unrelated cohort denied; notification failure không xóa assignment; assignment/enrollment distinction rõ. Có thể làm sau I0 và I1, song song thứ tự với I2 khi cùng graph ổn định. |
| I4 — Delegated work và grading | TL-15/32; queue filters, submission detail, response/rubric/feedback, append-only adjustment history | I2 pinned revision và I3 scope graph sẵn; TA read không tự có grade/key; expired/cross-course not found; original grade giữ nguyên; conflict/failure giữ input. Rubric/regrade/release vẫn là preset đề xuất. |
| I5 — Documents và safe access lifecycle | TL-44/64; Instructor resource surface, sample upload/review eligibility, source links, unpublish impact dialog và blocked previews | I1 version references + Admin P5 source semantics; pending scan/unknown license không approve/publish; revoked-stale-index và late publish vẫn denied; historical grades từ I4 giữ nguyên. Không cần Admin worker controls để demo block. |
| I6 — Integration previews và tổng review | TL-60 QTI staging/import; TL-61 approved-tool picker; end-to-end mock journey, link/source/i18n/permission review | I2 revision model cho QTI, I1 lesson source/tool links, I5 eligibility. Không parser/launch thật; atomic staging, invalid mapping/unauthorized/untrusted scenarios; gates và browser matrix toàn phạm vi pass, policy mở vẫn được ghi rõ. |

I0 phải chốt “mock off” và composition trước đổi shared LearningShell. Thay đổi Menu hoặc layout dùng
chung phải kiểm learner và instructor, không vô tình làm learner queue/resource có quyền instructor.
I3/I4 không chờ API thật; fixture dependency vẫn có thứ tự. I5 có thể tiến hành phần upload mẫu trước
I4, nhưng checkpoint unpublish/history cần graph grades đã nối. P4/P5 Admin chỉ là dependency về
data shape/review semantics, không yêu cầu tự triển khai các admin screen đang thiếu.

## 10. Verification gates và bằng chứng bàn giao

Áp dụng **T5: không viết feature unit/e2e tests mới** nếu owner chưa yêu cầu. Dùng tooling tests
hiện có, static gates và browser/manual scenarios; không thêm feature test dưới danh nghĩa mock
verification. Không chạy backend build hay sửa backend tests để chứng minh UI fixture.

Mỗi phase chạy các gate thích hợp của FE, cuối phạm vi chạy đầy đủ gate trước push theo Web AGENTS:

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

`npm test` ở đây là tooling suite hiện có. Không thêm dependency hoặc tăng budget chỉ để né failure;
format source bằng formatter dự án. Generated API/schema không thay ở plan mock; nếu contracts gate
fail từ baseline phải ghi nguồn và giải quyết theo owner, không sửa generated bằng tay.

Browser checklist bắt buộc sau khi có implementation:

1. Mở mọi route trong sitemap với valid fixture ID, unknown ID và out-of-scope ID; đi bằng nav lẫn
   direct URL; locale metadata/link, selected section, Back và Reset đúng. Signed out vẫn qua RequireAuth.
2. Với mỗi nhóm màn, review đủ five states; loading có shape, error retry không mất form, empty có
   next step, not found không leak; mock off không mở phần bổ sung. Panel controls không thay auth thật.
3. Walkthrough v1 → draft v2 → prerequisites/outcomes → new question revision → selected draft
   assessment → preflight → publish simulation; xác nhận learner/attempt pinned v1/r2 nguyên vẹn.
4. Walkthrough assigned cohort → course assignment/due/exception → notification failed → queue →
   submission → rubric/feedback → grade adjustment; TA read-only và expired delegation không chấm được.
5. Walkthrough sample upload → needs-review/approve → lesson publish eligibility → unpublish →
   stale-index/in-flight citation/late-publish cases; không có snippet/key/content ngoài quyền; historical
   grade không đổi. QTI invalid không partial import, retry không duplicate; LTI không external launch.
6. Check `vi/en/zh`, 375px và desktop, light/dark; focus/keyboard/Escape/return focus, label/error,
   long titles, compare/rubric layouts; `document.documentElement.scrollWidth` không vượt viewport.
   Không có horizontal primary navigation hoặc console/runtime error; kiểm learner smoke sau shell changes.
7. Safety confirmations đúng resource/scope/reason, pending chặn repeat, failure/cancel không mutate,
   success wording có “mô phỏng”; không tuyên bố upload/scan/RAG/API/notification đã chạy thật.

Bằng chứng phase tương lai nằm trong FE task folder phù hợp, gồm baseline/commit thực tế, routes,
scenario và ảnh ở 375px/desktop/light/dark/locale đại diện, gate results, limitation và policy chưa chốt.
Cập nhật task README cùng thay đổi theo task planning skill; không tạo report “passed” trước khi run.
Root sẽ thêm impact-index row cho tài liệu kế hoạch này trong cùng thay đổi tài liệu; không có commit
implementation cho plan hiện tại. Mọi relative link và `git diff --check` phải pass trước bàn giao.

## 11. Điểm cần chốt trước runtime, không chặn dựng fixture trung thực

| Quyết định còn mở | Cách xử lý trong mock để không tự chốt sản phẩm |
| --- | --- |
| Course edition/enrollment migration, số draft đồng thời | Cho xem preset một draft + pinned enrollment; migration không có action; hỏi product khi chuẩn bị runtime. |
| Prerequisite combination/score policy và graph scope | Preset có nhãn minh họa, validation self/cycle/scope; không claim server enforcement. |
| Chinese framework/HSK version và taxonomy lifecycle | Dùng sample có version marker đề xuất; không CEFR conversion hoặc khẳng định chuẩn HSK chính thức. |
| Exact-answer normalization/types ngoài single-choice | Hiển thị subset và giới hạn; giữ fixture loại khác read-only khi chưa được duyệt. |
| Delegation create/revoke/expiry và grade capability | Lifecycle fixtures read-only; explicit submission scope; grade tách read. Không thêm grant-management flow. |
| Rubric, manual grade rounding/release/regrade/appeal | Preset review được, original grade immutable; không tuyên bố học viên đã nhận điểm/feedback. |
| Organization ownership, membership, assignment ≠ enrollment | My cohorts theo scoped fixture; admin giữ mutation; không giả full multi-tenancy. |
| Upload limits/license policy/self-approval và private delivery | Limits là preset cấu hình demo, unknown license blocked, approval riêng; không upload/scan/download thật. |
| QTI version/subset, atomic import và export | Staging fixtures có valid/unsupported; all-or-block trong demo; không chọn standard version thay owner, không export. |
| LTI deployment/launch/identity mapping | Admin owns connection; approved picker metadata, no secrets/launch; invalid launch là nhãn mô phỏng. |
| Unpublish phạm vi lesson/version, retention, republish | Scope cụ thể trong confirm, grade history giữ; cleanup riêng; không auto-undo hoặc retention guarantee. |

Kết quả cần đạt khi mock được triển khai là UI review được trách nhiệm, dữ liệu nối đúng, thao tác
có hậu quả cục bộ nhất quán và các trường hợp bị chặn rõ ràng. “Mock UI ready” vẫn tách khỏi Jira Done,
production integration và mọi cam kết bảo mật/runtime của backend.

## Owner execution amendment — 03/12/2026

Owner đã yêu cầu triển khai các phase Instructor sau khi hoàn tất, pass và commit/push Admin P5.
I0–I6 được phép triển khai theo thứ tự checkpoint ở trên; commit/push từng phase đã pass.
Admin P6 hoãn. Không thực hiện Jira writes hoặc runtime integration. Baseline thực thi sẽ là
commit P5 thực tế, thay vì baseline planning `8692930`; kiểm lại source trước khi áp dụng.
