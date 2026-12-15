# Kế hoạch mock UI Learner Portal — luyện tập, AI Tutor và quyền riêng tư

Jira owner: [TL-9 — [EPIC-08] Practice, Personalization & Analytics](https://tama-nguyen.atlassian.net/browse/TL-9)

> **Outcome** (checked against `origin/main`, 2026-12-15)
> Historical: learner mock L0-L5 was delivered in trellis-web (L0-L1 merged `955c496`, L2-L5 `3dfabee`);
> the "PLAN ONLY" status below is stale. Open: runtime integration.

Ngày kiểm tra: **02/12/2026**. Trạng thái: **PLAN ONLY, chưa triển khai**. Jira owner và cả mười story
trong ma trận dưới đây đều **To Do**, được đọc trực tiếp cùng description/acceptance criteria/parent.
TL-9 sở hữu quyết định tổ chức trải nghiệm luyện tập vì chứa bảy story; hai story Tutor vẫn thuộc
[TL-8 — [EPIC-07] AI Tutor & RAG](https://tama-nguyen.atlassian.net/browse/TL-8), privacy vẫn thuộc
[TL-10 — [EPIC-09] External Integration & Privacy](https://tama-nguyen.atlassian.net/browse/TL-10).
Việc đặt một kế hoạch tại TL-9 không chuyển parent, scope hoặc trạng thái Jira của các story.

Baseline source đã đọc: backend `5bf7a12407a5baaba6e9456accb4e4f789836b02`, web
`86929302ec77ec97b20f3c8dd4481f5900d4dbfd`. Đây là checkout cục bộ, không phải bằng chứng production.
Tài liệu này chỉ lập kế hoạch; không tạo backend/API/schema, tích hợp vendor, ghi Jira, branch,
commit hoặc feature test. Mock hoàn tất cũng không đủ để đóng acceptance của các story nghiệp vụ.

## 1. Nguồn và mục tiêu bàn giao

Đã đọc [AGENTS backend](../../../AGENTS.md),
[task-planning](../../../.agent-skills/task-planning/SKILL.md),
[AGENTS web](../../../../trellis-web/AGENTS.md),
[mock-ui](../../../../trellis-web/.agent-skills/mock-ui/SKILL.md),
[learning mock reference](../../../../trellis-web/.agent-skills/mock-ui/references/learning-mock.md),
[protected routes](../../../../trellis-web/docs/architecture/protected-routes.md),
[Admin UI content](../../../../trellis-web/docs/guide/admin-ui-content.md),
[Admin mock plan](../TL-124/plan-admin-mock-ui.md) và
[FE phase index](../../../../trellis-web/docs/tasks/TL-124/README.md).

Kết quả cần có khi được giao triển khai: bộ màn hình learner có thể đi hết một buổi học bằng fixture
nhất quán: tìm việc nên học tiếp → mở bài → hỏi giải thích và kiểm tra nguồn → lưu từ/cấu trúc → ôn
thẻ → xem gợi ý luyện tập/phát âm → hiểu tiến bộ và giới hạn của ước lượng → quản lý lựa chọn dữ liệu.
Mỗi màn hình nói rõ **mình đang học gì, thông tin đáng tin đến đâu, làm gì tiếp**. Nội dung hướng tới
người học; không đưa model routing, vector index, worker hay correlation ID thành công việc của họ.

Đầu ra là source FE, navigation, list/detail, forms/dialogs, kịch bản lỗi/từ chối, fixture liên màn hình,
kiểm tra giao diện và biên bản verification. Không bao gồm tính toán AI/FSRS/knowledge tracing thật,
ghi âm thật, gửi file/feedback/privacy request ra dịch vụ hoặc thay đổi điểm, hoàn thành, enrollment.
Thời hạn, thuật toán, rubric và retention chưa duyệt phải hiện là chưa xác định, không thành cam kết UI.

## 2. Ma trận Jira và khoảng trống có bằng chứng

Quy ước: **Missing** = chưa có workflow/màn hình đúng use case; component hoặc màn hình gần giống
không đủ. **Partial** = đã có phần UI có ích nhưng thiếu tương tác và trạng thái của use case.
Đánh giá này là độ phủ mock trong FE, không đánh giá backend hoặc khẳng định story đã hoàn tất.

| Jira / exact title / parent | AC cần phản ánh bằng UI mô phỏng | Hiện trạng, bằng chứng source web | Bổ sung cần bàn giao |
| --- | --- | --- | --- |
| [TL-46](https://tama-nguyen.atlassian.net/browse/TL-46) — **[UC-034] Ask AI Tutor about a lesson** / TL-8 | Chỉ bài published và enrollment phù hợp; kiểm tra corpus/quota; câu trả lời có nguồn; thiếu chứng cứ phải từ chối; outage có retry/fallback; không lộ nội dung khóa khác hoặc đáp án quiz đang làm; không đổi grade/enrollment/completion | **Missing**. `CoursePlayerPage.tsx` có Notes/Overview/Resources/QNA; QNA là EmptyState, không phải Tutor. `MessagesPage.tsx` và `MESSAGE_THREADS` là instructor/support, không phải lịch sử AI | Chat theo lesson, lịch sử hội thoại theo khóa/bài, answer/source drawer, refusal/quota/unavailable/revoked; câu trả lời fixture được dán nhãn mẫu |
| [TL-47](https://tama-nguyen.atlassian.net/browse/TL-47) — **[UC-035] Report hallucinated tutor responses** / TL-8 | Feedback gắn answer run/source/version và metadata được phép; không lộ secret/dữ liệu người khác; categories/review process cần refinement | **Missing**. Không có answer model hoặc feedback action trong learner/player | Helpful/not helpful và report dialog; danh mục đề xuất, mô tả tùy chọn, xem trước phạm vi gửi; pending/error/duplicate/saved local |
| [TL-50](https://tama-nguyen.atlassian.net/browse/TL-50) — **[UC-038] Save vocabulary and grammar for review** / TL-9 | Collection cá nhân, item unique, history/schedule/source; duplicate policy rõ; không truy cập người khác hoặc đổi official grade | **Partial**. `BookmarksPage.tsx` lọc `SAVED_KINDS`; `library.types.ts` có vocabulary/grammar/lesson và `isSourceAvailable`; fixture có từ/cấu trúc và source unavailable. Chưa có save/edit/remove/detail hoặc schedule | Giữ bookmark lesson; nâng phần từ/grammar thành library có search/filter/detail, save từ nguồn hợp lệ, duplicate feedback, remove confirmation và trạng thái nguồn |
| [TL-51](https://tama-nguyen.atlassian.net/browse/TL-51) — **[UC-039] Review flashcards and reschedule** / TL-9 | Again/Hard/Good/Easy; log + review ID + algorithm version; retry/concurrent rating không tạo lịch trùng; UTC lưu, local display; không đổi grade | **Missing**. Nút `review` trong `BookmarksPage.tsx` không có handler; `SavedItem` chưa có schedule/review log | Due list, lật thẻ, tự đánh giá sau khi xem đáp án, next due mẫu, phiên ôn và summary; failure/retry/conflict fixture giữ đúng một kết quả |
| [TL-53](https://tama-nguyen.atlassian.net/browse/TL-53) — **[UC-041] Recommend next lesson using rules** / TL-9 | Bài accessible + progress; lý do/confidence hoặc unavailable; fallback deterministic; không gợi ý tài nguyên không được phép | **Partial ở discovery**. Dashboard chọn course bằng `RECOMMENDED_SLUGS` trong `course.fixtures.ts`, không phải next lesson; chưa có reason/eligibility/fallback | Recommendation card theo bài/luyện tập, “Vì sao?”, duration/prerequisite, mở đúng bài, unavailable với lựa chọn tiếp tục bài đang học |
| [TL-54](https://tama-nguyen.atlassian.net/browse/TL-54) — **[UC-042] Estimate mastery with knowledge tracing** / TL-9 | Ticket có actor **Data Scientist**: dữ liệu time-ordered, baseline/evaluation/version/leakage checks/reproducibility/uncertainty; prediction không gate access, privacy cần duyệt | **Missing cho mastery**. `LearnerProgressPage.tsx`, `progress.types.ts` chỉ completion, study time/streak, grade và `asOf`; completion % không phải skill mastery | Chỉ learner-facing projection: skill evidence, mức ước lượng/uncertainty/insufficient/stale và gợi ý luyện; không dựng lab/model training hoặc tuyên bố đã đáp ứng AC nghiên cứu |
| [TL-55](https://tama-nguyen.atlassian.net/browse/TL-55) — **[UC-043] Serve personalization with fallback** / TL-9 | Recommendation có reason/confidence/version, kiểm tra eligibility; outage/thiếu chứng cứ dùng rule fallback; không tự thay quyền | **Partial về trình bày kế hoạch**. `StudyPlanPage.tsx` render `STUDY_SESSIONS` cố định, nút addSession chưa handler; chưa có personalized path/AI mode/fallback | Nâng study plan với lộ trình mẫu, mục tiêu/time preference, rule fallback và lý do; mục chưa đủ điều kiện không có CTA mở; không quảng cáo lịch tĩnh là ML |
| [TL-58](https://tama-nguyen.atlassian.net/browse/TL-58) — **[UC-046] Submit pronunciation practice audio** / TL-9 | Authenticated/scoped audio, size/type/ownership, processing/retry, consent/retention; supported formats/provider policy phải duyệt | **Missing**. Weekly goal `practiceSpeaking` chỉ là dữ liệu mục tiêu; player controls không tạo audio; `ResourceLibraryPage.tsx` là upload resource của Studio, không phải learner pronunciation | Prompt practice, sample reference, consent mẫu, mô phỏng permission/device/record/preview/submit/retry; không gọi microphone/upload thật |
| [TL-59](https://tama-nguyen.atlassian.net/browse/TL-59) — **[UC-047] Receive pronunciation feedback and retry suggestions** / TL-9 | Gợi ý có giải thích/retry, không phải điểm chính thức; giáo viên là authority; thiếu chứng cứ/provider failure không bịa feedback; rubric/privacy cần duyệt | **Missing**. Không có pronunciation attempt/feedback read model hay route | Feedback mẫu theo phát âm cụ thể và lần thử; “thử lại đoạn này”, so sánh các mẫu cùng prompt; no audio/insufficient/provider error không hiện score giả |
| [TL-62](https://tama-nguyen.atlassian.net/browse/TL-62) — **[UC-050] Request personal data export or deletion** / TL-10 | Verify requester, personal scope, retention exceptions/audit; không lộ người khác; policy/identity/fulfillment phải duyệt trước implementation thật | **Missing cho learner workflow**. `/account` render `AccountPanel.tsx` chỉ displayName/email/permissions; Admin P2 có privacy operator view nhưng chưa là self-service learner | Learning settings + privacy overview, lựa chọn dữ liệu, form export/delete mẫu, verification-needed/retention/processing/rejected/completed sample states; không xóa/export thật |

Mười story đều ghi current implementation **not verified**; các nhãn trên dựa vào source FE đã đọc,
không thay đổi nhận định Jira. Không thêm course completion workflow hoặc đổi logic assessment
để tạo dữ liệu cho các mock này. History Tutor là phạm vi trình bày hỗ trợ TL-46, không tự suy ra
quy định lưu giữ hoặc một use case backend mới.

## 3. Sitemap, shell và ranh giới preview

Giữ **LearningShell** hiện có: sidebar thu gọn trên desktop, menu dưới top bar ở màn hình hẹp,
locale/theme/search và các đường căn lề. Không thay bằng AdminShell hay scaffold một shell khác.
Reference file mô tả horizontal nav ở phiên bản cũ; source hiện tại dùng mobile menu nên source
hiện tại là baseline để mở rộng.

Đề xuất một cây `/[locale]/learner-preview/*` trong `(protected)` ngoài `(site)`:

- Dùng lại `LearningShell` bằng cấu hình navigation/routes tùy chọn có type; default giữ các route
  `/learn` hiện tại và instructor role. Không cấp authorization bằng prop `role` của shell.
- Layout preview có provider in-memory, nhãn “Dữ liệu minh họa — thay đổi chỉ trong phiên này” và
  scenario panel thu gọn. Dùng `mockedDomains()` hiện có để chỉ mở khi auth mock được bật; trả
  not found khi tắt. Không thêm điều kiện `NODE_ENV` hoặc fake permission vào token/generated types.
- Kế thừa một `RequireAuth`, Suspense, noindex của protected parent. Không đặt feature logic,
  browser API hoặc private server fetch trong route. Client guard chỉ là UX; không chứng minh authorization.
- Không đổi `/learn/catalog` đang dùng authorized REST, không thay `/account` đang dùng `useMe()`.
  Product paths bên dưới là đích có thể tích hợp sau, không cam kết API hoặc chuyển route thật ở pha mock.
- Page là server component mỏng render feature + `createLocalizedMetadata`; dynamic ID lookup từ
  fixture ở feature/provider, ID lạ hoặc không thuộc learner trả cùng not-found presentation.

| Product path dự kiến | Route preview (bỏ locale) | Màn hình / phần tái sử dụng |
| --- | --- | --- |
| `/learn` | `/learner-preview` | Learner home: resume, due cards, next lesson/reason, entry Tutor/pronunciation; số liệu từ cùng fixture |
| `/learn/tutor`, `/learn/tutor/[conversationId]` | `/learner-preview/tutor`, `/learner-preview/tutor/[conversationId]` | Conversation list/detail; lesson selector, transcript, composer, citations drawer và report dialog |
| `/learn/bookmarks` | `/learner-preview/library` | Reuse bookmark presentation và saved kinds; tabs words/grammar/lesson, search, filters, item drawer, save/remove |
| `/learn/review`, `/learn/review/[sessionId]` | `/learner-preview/review`, `/learner-preview/review/[sessionId]` | Due overview, flashcard session và inline summary; session ID giữ chuỗi fixture để back/forward không tạo review lặp |
| `/learn/study-plan` | `/learner-preview/study-plan` | Existing weekly layout được bổ sung path và recommendation/fallback; edit goal/time dialog |
| `/learn/progress` | `/learner-preview/progress` | Giữ completion/official-grade section tách riêng; thêm skill estimates, evidence detail và uncertainty |
| `/learn/practice/pronunciation`, `/learn/practice/pronunciation/[attemptId]` | `/learner-preview/pronunciation`, `/learner-preview/pronunciation/[attemptId]` | Prompt/consent/session, attempt detail/feedback, retry suggestions/history |
| `/learn/settings`, `/learn/settings/privacy`, `/learn/settings/privacy/requests/[requestId]` | `/learner-preview/settings`, `/learner-preview/settings/privacy`, `/learner-preview/settings/privacy/requests/[requestId]` | Preference form, data/consent summary, export/delete request dialogs và personal request detail |
| Bài học hiện có | `/learner-preview/courses/[courseSlug]` | Reuse/extract phần lesson presentation cần thiết từ learner player; context CTA hỏi/lưu/luyện; chỉ nhận đúng fixture course/lesson |

Không cần route riêng cho mọi dialog. Citation/skill/item drawer phải có back/close, heading và focus
return đúng. Tách phần trình bày dùng lại tại learner/shared hoặc components; không import page để
nhúng page khác. Chỉ thêm navigation khi route hoạt động; mục chưa triển khai disabled và có nhãn,
không link tới 404. Active state đúng cả list/detail, locale và query context.

## 4. Thiết kế từng luồng và feedback có ích

### 4.1. Tutor, lịch sử, nguồn và báo cáo

Đầu chat cho biết khóa/bài đang hỏi, giới hạn phạm vi và cảnh báo đây là phản hồi mẫu. Lịch sử lọc
theo khóa/bài, trạng thái conversation và thời điểm locale; đổi bài không âm thầm đổi scope một
conversation cũ. Composer giữ draft khi lỗi, trim/validate input, không gửi rỗng, ngăn submit lặp;
Enter gửi và Shift+Enter xuống dòng với hướng dẫn bàn phím, tôn trọng IME tiếng Trung.

Gửi mô phỏng tạo question local rồi chọn một **answer fixture định trước**, kèm nhãn “Câu trả lời
minh họa”; không giả câu trả lời đó được sinh dựa trên nội dung tự nhập. Có thể dùng prompt chip
mẫu để review những câu trả lời tương ứng. Pending/cancel/retry là state local có thể chọn trong
scenario; không fake token streaming hoặc claim đang kết nối AI. Retry cùng câu không nhân đôi
history. Refusal nêu thiếu nội dung/chứng cứ hoặc ngoài bài; đề xuất xem lại nguồn hoặc chọn câu hỏi
trong phạm vi, không đoán đáp án quiz và không cho CTA thay đổi điểm/hoàn thành/enrollment.

Nguồn hiển thị tên dễ hiểu, bài, đoạn/trang khi có, version và availability. Click citation mở excerpt
của đúng nguồn fixture; có CTA về đúng bài. Mỗi câu trả lời có ít nhất một kịch bản citation mất
quyền/revoked và source unavailable: không hiện lại excerpt đã bị hạn chế, không link chết, nêu
không thể kiểm tra nguồn hiện tại và cho quay về nội dung còn xem được. Lịch sử không là đường
vòng xem nội dung bị thu hồi; message/source bị giới hạn cũng phải được redaction trong scenario.
Quota exhausted, không có corpus, provider unavailable và insufficient evidence là trạng thái khác
nhau; không thay refusal bằng câu trả lời tự tin hoặc retry vô hạn.

Report dialog từ đúng answer: đề xuất categories “Thông tin có vẻ sai”, “Nguồn không hỗ trợ câu trả
lời”, “Nội dung không phù hợp”, “Khác”; đây là danh mục mẫu chờ product duyệt. Hiển thị excerpt
được phép, bài và nội dung nào sẽ được gửi; không hiển thị run ID kỹ thuật ở mặc định, không đính
kèm toàn bộ lịch sử/PII hay file. User có thể sửa ghi chú/hủy. Helpful feedback và report là hai hành
động khác nhau; report pending disables submit, failure giữ draft, duplicate báo đã có bản mẫu.
Success phải nói “Đã lưu báo cáo minh họa trong phiên”; không nói đội hỗ trợ đã nhận/xử lý hoặc hứa SLA.

### 4.2. Thư viện và flashcards

Thư viện giữ bookmark lesson hiện tại, tách words/grammar bằng filter/tab, có search theo term và
meaning, language/source và due status. Detail có ví dụ, nghĩa, ghi chú cá nhân và nguồn. Save từ
lesson/Tutor chỉ lưu item mẫu được phép; trùng cùng item chuyển sang “Đã lưu”/mở item cũ, không
tăng due count. Khóa unique fixture dự kiến theo learner + language + loại + item identity; chuẩn hóa
term và duplicate policy thật là quyết định cần duyệt, không tự áp vào API.

Remove nêu đúng item, ảnh hưởng library/schedule trong preview, có hủy và feedback local. Source
unavailable giữ item personal được phép cùng nhãn nguồn không còn xem được; không phục hồi excerpt
bị revoked. Cần quyết định riêng phần nội dung nào được phép còn lại khi quyền nguồn thay đổi.

Phiên ôn chỉ gồm due item trong scenario, mỗi thẻ có front → reveal answer → Again/Hard/Good/Easy.
Không cho rating trước reveal; thao tác không dựa vào hover. Nhãn tiếng Việt giải thích mức nhớ và
ngày ôn tiếp theo **mẫu** trước khi chọn. Interval lấy từ fixture/version cố định, không tuyên bố
đang chạy FSRS; timestamp UTC fixture được format theo timezone/locale người xem. Review event có
ID stable, mỗi thẻ chỉ apply một lần, pending disable bốn rating; failure/retry dùng cùng attempt;
conflict báo lịch vừa thay đổi và cho tải lại phiên mẫu. Back/reload trong provider không tự rate.

Summary có reviewed count, remaining due, lịch tiếp theo và CTA về library/next lesson. Exit sớm có
confirmation nếu mất tiến độ chưa ghi nhận. Không tính review thành official grade hoặc tự hoàn
thành bài. Nếu chưa có due cards nói “Hiện chưa có thẻ đến hạn”; khác empty library “Lưu một từ
hoặc cấu trúc từ bài học để bắt đầu”. Không tự tạo lịch nhắc/email hoặc hứa sync nhiều thiết bị.

### 4.3. Next lesson, study path và mastery

Recommendation card cho biết bài nào, mất khoảng bao lâu, lý do cụ thể từ fixture (ví dụ tiếp nối
bài đang học/ôn kỹ năng ít chứng cứ), và CTA đúng bài. “Vì sao được gợi ý?” trình bày lý do, thời điểm
và mức tin cậy theo ngôn ngữ dễ hiểu; version chỉ là thông tin mở rộng. Chỉ hiển thị destination được
phép trong persona/scenario hiện tại; thu hồi quyền sau khi card đã hiện phải khiến open thành
not found hoặc unavailable, không tự đăng ký khóa.

Study plan tách lịch user chủ động lên kế hoạch với suggested path. Đổi goal/time là local draft,
save/cancel thực sự thay đổi bản mô phỏng và recommendation được dẫn xuất nhất quán; không tự
chỉnh lịch user từ feedback AI. Với model unavailable/consent off/insufficient evidence dùng
**baseline thứ tự bài hợp lệ đã định trước**; nhãn “Gợi ý theo thứ tự bài học” và lý do thay thế. Nếu
không còn bài phù hợp, hiện unavailable + resume/duyệt khóa; không gọi một list tùy ý là fallback
đã được đánh giá. Khuyến nghị không phải yêu cầu bắt buộc, user vẫn chọn bài có quyền xem.

Skill mastery đặt cạnh nhưng tách khỏi completion và official grade. Mỗi skill: mục tiêu, estimate
range/level từ fixture, lượng chứng cứ, lần cập nhật, uncertainty/insufficient/stale và action luyện
tiếp. Không dùng một % hoàn thành khóa để điền mastery. Không có chứng cứ hiển thị “Chưa đủ dữ
liệu để ước lượng”, không phải 0% hoặc “yếu”. Chart có legend, đơn vị, text/table equivalent và
không chỉ dựa vào màu. Detail chỉ có evidence của learner hiện tại, không cohort ranking hoặc
dữ liệu khác; không đưa claim chuẩn đoán năng lực, tính chính xác model hoặc đánh giá chính thức.
TL-54 training/evaluation/leakage remain ngoài learner UI; không dựng chúng cho đủ màn hình.

### 4.4. Pronunciation và gợi ý thử lại

Prompt ghi ngôn ngữ, câu cần đọc, mục đích luyện và sample reference nếu có asset hợp lệ. Trước
session có giải thích dữ liệu âm thanh có thể chứa thông tin cá nhân, lựa chọn consent mẫu, liên kết
privacy, cách bỏ qua. Consent không được prechecked hoặc gộp vào consent marketing; mẫu chưa
duyệt retention/provider không được nói “xóa sau N ngày”, “không bao giờ lưu” hoặc “an toàn tuyệt đối”.

Pha mock **không gọi `getUserMedia`, `MediaRecorder`, permission prompt thật, upload hoặc vendor**.
Nút ghi rõ “Thử luồng ghi âm minh họa”; recording timer/waveform giả nếu cần phải có nhãn cùng khu
vực, không tạo ấn tượng đang thu tiếng người dùng. Permission/device/no-audio chọn qua scenario
panel; preview audio chỉ play file fixture có sẵn và được phép sử dụng. Nếu chưa có asset thì không
hiện nút play hoạt động giả, dùng text preview. Không lưu audio/blob vào localStorage, không tải
file cá nhân để mô phỏng. Capture thật là công việc riêng sau duyệt policy và contract.

| Tình huống mô phỏng | Nội dung/next action |
| --- | --- |
| Permission chưa hỏi | Giải thích cần micro trong phiên bản có tích hợp; cho thử luồng minh họa hoặc tiếp tục đọc không ghi âm |
| Permission denied | Nêu quyền micro bị từ chối trong kịch bản; hướng dẫn kiểm tra quyền nếu dùng bản có ghi âm, đổi sang bài luyện đọc; không gọi lặp permission |
| No device / unavailable | Không tìm thấy micro ở kịch bản; chọn thiết bị khác khi chức năng thật có hỗ trợ hoặc quay lại bài |
| Recording simulation / stopped | Nhãn mô phỏng luôn nhìn thấy; stop/discard/retry local; discard reset timer/attempt, không báo đã xóa file thật |
| No audio / too short / noisy | Không đủ âm thanh để nhận xét; gợi ý đọc lại rõ hơn; không tạo score hoặc suy diễn lỗi ngôn ngữ từ im lặng |
| File type/size invalid | Hiển thị trạng thái validation mẫu và hướng dẫn đúng phạm vi; không khẳng định định dạng/size limit thật khi chưa duyệt |
| Processing / failed / provider unavailable | Chờ mô phỏng, retry/cancel có state; failure giữ prompt/attempt local; không “AI đã phân tích” khi không có kết quả |
| Feedback ready | Feedback mẫu, evidence đủ trong fixture, gợi ý âm/đoạn cụ thể; nêu hỗ trợ học tập, không phải điểm chính thức |

Retry suggestions có cue dễ hiểu, nút luyện lại cùng prompt/đoạn, attempt history và liên kết về bài.
So sánh chỉ giữa những attempt mẫu có cùng prompt/rubric; không xếp hạng accent, không tự tăng điểm
hoặc mastery sau một retry. Result insufficient evidence không có “nhận xét tích cực” thay cho lỗi.

### 4.5. Settings, consent và privacy requests

Learning settings gồm language/timezone hiển thị và learning goal/time preference, consent minh
họa cho personalization/audio. Locale/theme thực tế vẫn qua controls sẵn có; setting mẫu không
âm thầm đổi account hoặc marketing preferences thật. Consent summary ghi trạng thái/updatedAt/
policy version mẫu và công dụng cụ thể. Rút lựa chọn trong preview cập nhật recommendation sang
baseline; không tự xóa history, audio hoặc gửi privacy request. Unknown policy là unavailable với
giải thích, không biến thành consent mặc định.

Privacy overview giải thích loại dữ liệu cá nhân có thể yêu cầu, phạm vi tài khoản của chính mình,
các ngoại lệ retention/audit cần xác nhận. Export và deletion là hai form/confirmation riêng. Không
nhập target user ID/email người khác; identity lấy từ persona fixture, không copy token hoặc PII thật.
Form có scope rõ, optional explanation, acknowledgment phù hợp; không yêu cầu nhập mật khẩu,
OTP, giấy tờ định danh hay thông tin nhạy cảm trong mock.

Request detail có **verification required → submitted → in review → processing → completed**,
rejected/failed và retention exception từ scenario. Không tự chuyển state theo timer để ám chỉ có
người xử lý. Confirmation deletion nói phạm vi, khả năng mất dữ liệu khi được xử lý thật và ngoại lệ;
action ghi “Tạo yêu cầu minh họa”, success “Yêu cầu chỉ được lưu trong phiên demo”. Không xóa account,
đăng xuất, reset điểm hoặc download export thật. Completed sample được dán nhãn trạng thái ví dụ,
không báo dữ liệu thật đã bị xóa; export expired/unavailable không có link tệp giả.

Pending khóa submit, duplicate mở request đã tạo, failure giữ scope/draft. Hủy chỉ xuất hiện khi
scenario cho phép và nêu giới hạn; request processing không hứa có thể thu hồi. Admin P2 có operator
view TL-130: chỉ đối chiếu vocabulary/state và stable neutral sample references; không import Admin
provider/page hoặc xây thêm fulfillment engine, audit explorer hay operator approval ở learner.

## 5. Read model, fixture và cấu trúc triển khai dự kiến

Giữ hướng `app → features → entities → shared → ui`, TypeScript strict, `type`, explicit imports,
không `any`, barrel hoặc import feature page xuyên audience. Tổ chức learner theo capability ở một
cấp thư mục; không đưa toàn bộ mười ticket vào một page/provider khổng lồ.

```text
src/entities/learning/
  tutor.types.ts                 tutor.constants.ts           tutor.fixtures.ts
  library.types.ts               library.fixtures.ts           (mở rộng có kiểm soát)
  review.types.ts                review.constants.ts           review.fixtures.ts
  personalization.types.ts       personalization.constants.ts  personalization.fixtures.ts
  pronunciation.types.ts         pronunciation.constants.ts    pronunciation.fixtures.ts
  learnerPrivacy.types.ts        learnerPrivacy.constants.ts   learnerPrivacy.fixtures.ts
src/features/learning/learner/
  tutor/       library/       review/       personalization/
  pronunciation/             privacy/      shared/
src/features/learning/shell/                  (LearningShell hiện có, nav injection có type)
src/shared/constants/routes/learnerPreview.routes.ts
src/app/[locale]/(protected)/(learner-preview)/learner-preview/...
src/i18n/messages/{vi,en,zh}/learnerPractice.json, learnerTutor.json, learnerPrivacy.json
```

Đây là nhóm file dự kiến, không bắt buộc tạo file rỗng hoặc entity mới cho mỗi story. Reuse existing
course/library/progress read models và helper `useDateLabel`, `useDurationLabel`, `learning.format`,
`learning.tones`, `CourseArtwork`, `AsOfBadge` khi đúng nghĩa. Không sửa generated files và không
thêm `.api.ts`, `.queries.ts`, handler/endpoint để che việc chưa có contract. Fixture header ghi mock
và nguồn thay thế khi contract được duyệt; không ghi Jira ID vào production source/fixture/comment.

| Quan hệ fixture | Quy tắc nhất quán liên màn hình |
| --- | --- |
| Learner → enrollment → course → lesson → entitlement | Một learner baseline và persona khác chỉ dùng để review ownership. Dùng slug/lesson ID hiện có khi đúng; không giả mọi slug đều là `COURSE_DETAIL`. Unknown, unpublished, expired/revoked đều chặn destination |
| Lesson → conversation → answer → citation → report | Source/citation có version và availability; report trỏ đúng answer fixture. Drawer và lịch sử cùng redaction; không chứa answer key quiz |
| Source → saved item → due card → review session/log | Saved item có source reference ổn định, duplicate identity rõ; save/review/remove cập nhật due count trên home/library/session từ cùng model |
| Skill → evidence → estimate → recommendation → study path | Có amount/asOf/uncertainty/reason/source mode/version/eligibility. Dữ liệu insufficient/stale không hiện thành zero/healthy; không đồng nhất grade truth và estimate |
| Pronunciation prompt → attempt → feedback → retry | Consent, processing và evidence quality đi cùng attempt; retry có parent reference; mẫu lỗi không có feedback giả |
| Personal preferences → consent → privacy request | Bật/tắt consent thay đổi recommendation mode phù hợp; request scope/history chỉ thuộc persona. Request mẫu không làm mất user data thật |

Provider đặt tại preview layout giữ session state giữa route, chỉ chứa fixture simulation và draft
form; `useMe()`/server state không bị copy vào store. Chia reducer/actions theo capability nếu cần,
không để component feature gọi private reducer của feature khác. Một typed command layer cho
save/review/report/request giúp mô phỏng duplicate/pending/conflict nhất quán. Không thêm dependency
global store chỉ để giữ fixture.

Reset phục hồi baseline, draft/history/review/consent/request mẫu cùng lúc. Reload về baseline được
thông báo rõ; không persist transcript/audio/privacy data vào browser storage. Derived counts/filter/
eligibility tính khi render/selector; state changes trong event handler, không dùng `useEffect` nối state.
Scenario chọn được, không random và không cần chỉnh fixture/source để review lỗi. Action outcome là
named constant/type; mọi route/status/storage key nếu có là constants có owner.

## 6. Bộ trạng thái và quy tắc Design System

Mọi data-driven screen có đủ **loading, empty, error, notFound, ready**, kể cả detail, library, due
list, history, progress và privacy requests. Screen boundary chuẩn hóa `SCREEN_STATES`/ErrorState/
Skeleton hiện có, skeleton đúng hình nội dung, empty có next action theo use case, error có retry
giữ input, notFound không phân biệt “không tồn tại” với “không thuộc bạn”. Không copy nguyên
`AdminPreviewScreen`: helper này có Admin capability/provider và PageShell render `<main>` trong
khi LearningShell đã sở hữu `<main>`. Dùng boundary trả fragment/section hoặc khả năng composition
được kiểm chứng để giữ đúng **một main landmark**, không thêm một nested PageShell main.

Scenario panel được tách khỏi tác vụ sản phẩm, có reset, five states và per-feature conditions:
Tutor refusal/quota/outage/revoked citation; library duplicate/source gone; review not due/conflict;
recommendation fallback/no eligible lesson; mastery low evidence/stale; microphone denied/no device/
no audio; privacy verification/retention/expired export. Retry chuyển local scenario có thể review
được; product copy không bảo người học sửa scenario/fixture. Mỗi domain condition là substate trong
ready hoặc form state phù hợp, không đánh đồng mọi trường hợp thành page error.

- **Astryx/Trellis:** đọc `npm exec -- astryx component <Name>` trước dùng; Button/Selector/TextInput/
  TextArea/Dialog/Badge/Skeleton/EmptyState/ProgressBar, layout primitives của Astryx; chỉ dùng `ui/`
  cho khoảng trống app-agnostic. Không tự viết button/dialog/toast hoặc thêm UI package.
- **Tokens:** giữ `trellisTheme` và `.dark`; màu semantic `bg-surface`, `text-fg-muted`, `bg-info-subtle`,
  `text-fg-brand`, `border-border`, status tokens; spacing/type/radius/motion/z-index theo AGENTS.
  Không raw colors, gradient/glow/shadow, token override hoặc tạo theme learner riêng.
- **Layout:** `min-w-0` trên content và flex/grid con; một primary action rõ; chat desktop có history
  rail và transcript, mobile đổi rail thành list/drawer; nguồn/feedback detail không tạo cột tràn.
  Bảng dày có scroll riêng; long Chinese/English term và URL không làm trang tràn 375px.
- **Mobile/dark:** kiểm tra 375px, tablet, desktop; composer và consent/dialog actions còn thấy khi
  bàn phím mở; tránh fixed footer che nội dung. Focus mode flashcard nếu cần fullscreen phải nằm
  ngoài route segment sở hữu shell; mặc định session trong shell để không đổi route group tùy tiện.
- **Keyboard/a11y:** heading hierarchy, tab order, focus visible/return/trap, Escape đóng dialog,
  label cho controls/icons/progress, status có chữ/icon, live region có tiết chế. Rating có nút nhãn
  rõ, flip không bắt buộc animation; shortcut không hoạt động trong input và có hướng dẫn. Chart
  có bảng/text; audio preview có text equivalent. Reduced motion không cản xem đáp án/tiến trình.
- **vi/en/zh:** tất cả chrome, trạng thái, confirm, aria/hints dùng next-intl; namespace đăng ký tại
  NAMESPACES/AppMessages/request loader theo repo. Fixture term/question/source giữ ngôn ngữ
  nội dung, `lang` đúng CJK snippet; dates/numbers/timezone dùng helper locale/ICU placeholders.
  Không dịch content data như label; tránh ghép câu bằng chuỗi và không hardcode locale.

## 7. Các pha triển khai, dependency và checkpoint

Các pha chỉ là kế hoạch; bắt đầu khi được giao triển khai. Không dùng việc chia pha để bỏ story.
Không tự tạo branch/Jira write; từng lần triển khai phải theo owner task thực tế được giao.

| Pha | Scope và đầu ra review được | Dependency | Checkpoint nghiệm thu |
| --- | --- | --- | --- |
| L0 — nền preview và contract UI nội bộ | Sitemap/nav config tái dùng LearningShell; typed fixture graph, provider/reset, five states; baseline consent/privacy vocabulary; locales/tokens | Không phụ thuộc Admin P4/P5. Cần re-read current source trước edit | Existing `/learn`, `/studio`, `/account`, real catalog giữ hoạt động; auth mock off → preview not found; no nested main/dead links; unknown fixture ID not found |
| L1 — library và review | TL-50/TL-51: library/detail/save/remove/duplicate, due/session/ratings/summary, history và conflict/error | L0, source availability/duplicate/interval mẫu đã chốt | Save → count → reveal/rate → next due mẫu → summary nhất quán; retry không thêm log lần hai; timezone display và source revoked kiểm được |
| L2 — next lesson, path và skill evidence | TL-53/TL-54/TL-55; home, study plan, progress projection, reason/uncertainty/fallback | L0; dùng review evidence từ L1 nếu có, không bắt buộc fake mastery từ rating | Model unavailable/consent off dùng baseline hợp lệ; không đủ evidence không hiện 0%; quyền revoked không mở bài; completion/grade không đổi |
| L3 — Tutor, citations và report | TL-46/TL-47, chat/history/source drawer/refusal/quota/report; contextual CTA từ bài và save library | L0 + L1; phụ thuộc semantic references, không phụ thuộc runtime AI/Admin P4 | Message mẫu đúng scope; revoked sources không lộ excerpt trong history; report có pending/error/duplicate và local-only success; không leak active quiz keys |
| L4 — pronunciation practice/feedback | TL-58/TL-59; prompt/consent, simulated capture/preview/processing/feedback/retry/history | L0, consent copy; L2 chỉ cung cấp entry suggestion, không đợi model | Permission/no device/no audio/invalid/provider failure đều có next step; không thu micro/upload thật, không bịa feedback; đủ mobile/keyboard |
| L5 — settings/privacy và review toàn hành trình | TL-62; settings/consent/export/delete/request detail; tổng hợp route/state matrix, browser evidence | L0; đối chiếu Admin P2 vocabulary. Consent UX dùng từ L0/L4, không trì hoãn consent đến cuối | Yêu cầu chỉ là mẫu, identity/retention unresolved rõ; không xóa/export thật; full vi/en/zh/light/dark/responsive; gates và báo cáo giới hạn |

Trong mỗi pha: model/fixture → shared blocks → feature screens → route constants/thin pages → locale
→ gates → render mọi route/state → cập nhật verification/task impact index. Không scaffold đè source
cũ. Commit grouping nếu owner yêu cầu sau này phải theo hành vi, không tạo commit tests hay fixup
riêng chỉ để lấp kế hoạch. Không dùng `--no-verify`.

Admin P1–P3 đã Mock UI ready; P4 AI runtime management và P5 question/dataset governance là công
việc khác, có thể đang triển khai sau baseline. Learner chỉ dùng ngữ nghĩa nguồn/quota/feedback;
không dựng provider/budget/run management, review queue/dataset approval hay evaluation lab.
Kết nối thật giữa learner report và Admin queue phải đợi contract, không đồng bộ hai provider mock
bằng hidden cross-feature imports. Không ghi đè source/untracked work của nhánh Admin.

## 8. Kế hoạch verification và definition of done cho mock

Không thêm feature test theo T5. Giữ tooling/guardrail checks hiện có; kiểm tra hành vi bằng manual
browser checklist có evidence, không viết test mới chỉ để minh họa plan. Với plan-only hiện tại,
chỉ kiểm links và `git diff --check`; các gate FE dưới đây là công việc khi triển khai, **chưa được chạy
hay tuyên bố pass bởi tài liệu này**.

1. Trong `trellis-web`: chạy sequential sau edit `npm run typecheck`, `npm run lint`,
   `npm run format:check`, `npm run i18n:check`; formatting mutation xong mới chạy checks.
2. Gate cuối: `npm run contracts:check`, `npm test`, `npm run build`, `npm run budget:check` sau
   production build; ghi exact command/result, existing failures riêng, không sửa contract snapshot,
   giảm budget hoặc weaken lint để vượt gate. Plan-only không cần Gradle/backend tests.
3. Mở mọi route trong sitemap, deep link với query/locale và ID lạ; anonymous/login return path,
   auth mock on/off, back/forward/reset/reload. Kiểm five states ở mỗi màn hình bằng panel.
4. Walkthrough A: bài → Tutor mẫu → citation → save vocabulary → library → review → summary;
   source revoked ở giữa → excerpt ẩn; retry report/rating giữ một outcome; grade không đổi.
5. Walkthrough B: home → why next lesson → path → skill evidence → personalization off → baseline;
   empty/no eligible/stale/uncertain đều khác nhau và vẫn có next action trong phạm vi quyền.
6. Walkthrough C: pronunciation consent → denied/no device/no audio → feedback mẫu → retry;
   theo dõi browser không có microphone permission prompt/upload/vendor request; UI không nói
   thu/phân tích audio thật hoặc có official pronunciation grade.
7. Walkthrough D: settings → export/delete dialog → verification/retention/error/duplicate/detail;
   kiểm đúng learner, không real download/delete, không hứa fulfillment/date/reversal chưa có.
8. Ma trận visual: ít nhất vi/en/zh × light/dark ở các màn hình đại diện; tất cả route ở 375px và
   desktop, thêm tablet với layout nhiều cột; keyboard-only cho chat/citation/dialog/review/privacy,
   IME chat, reduced motion, chart text equivalent. Ghi route/viewport/theme/locale/scenario/result
   và screenshot khi cần; không coi screenshot ready-only là đủ.

Mock DoD: đủ 10 ticket có màn hình/interaction/states mapped; cross-screen fixture counts đúng;
không dead CTA hoặc silent failure; mọi claim minh họa/trạng thái nguồn/uncertainty rõ; giữ shell/
layering/locale/tokens/auth boundary; no backend/contract/vendor effects; existing gates pass hoặc
blocker có evidence; verification document và impact index cùng task được cập nhật. Jira business
DoD vẫn cần backend authorization, idempotency, persistence, model/policy approval và automated
evidence theo scope triển khai thật được owner cho phép sau này.

## 9. Quyết định còn mở và cách không chặn phần độc lập

| Quyết định cần owner/product/policy xác nhận trước tích hợp thật | Giả định an toàn cho mock / giới hạn |
| --- | --- |
| History Tutor retention, visibility sau revoked enrollment/source, quota policy và approved fallback | Chỉ session fixture; source mất quyền được redaction, quota/unavailable riêng; không hứa retention hoặc fallback câu trả lời ngoài nguồn |
| Feedback categories, metadata được gửi và người review | Categories/metadata minh họa như mục 4.1; no external send/SLA, không mở Admin workflow mới |
| Unique review item và chính sách duplicate/remove, thuật toán/interval/version thật | Stable fixture identity, duplicate mở item cũ, lịch mẫu cố định có version; không chọn FSRS thay owner |
| Ranking/fallback, confidence semantics, mastery rubric và evidence/privacy threshold | Rule sequence fixture, uncertainty mô tả + sample range, missing không là zero; không chặn course bằng prediction |
| Pronunciation languages/formats/size/duration, provider, scoring rubric, consent/retention | Text/sample fixture và simulated states; không thu âm/upload hoặc công bố limit/provider/grade chưa duyệt |
| Privacy identity verification, export format, scope, retention exceptions, procedure/SLA/cancel limits | Form và timeline minh họa; không thu giấy tờ/password, không export/delete thật; policy unavailable có trạng thái riêng |
| Đích route thật và authorization/capability contracts | Preview dùng guard hiện có; product path chỉ là định hướng, không thêm quyền giả/generated API; việc promote khỏi preview là task tích hợp riêng |

Các quyết định này không chặn dựng shell, read models, fixture và state UX mô phỏng như đã mô tả.
Chúng chặn những lời hứa sản phẩm và tích hợp thật tương ứng. Khi được duyệt, cập nhật kế hoạch/
README owner và cross-link story; không ghi đè canonical ADR/contract hoặc coi fixture là contract API.

## Owner amendment 2026-12-02 — Human messaging

The owner authorized a separate [Chat rebuild](plan-messaging-mock-ui.md), immediately after
Admin P4 and before Admin P5. This supplements the existing human `/learn/messages` screen;
L3 AI Tutor remains separate and the rest of this Learner plan remains plan only.
