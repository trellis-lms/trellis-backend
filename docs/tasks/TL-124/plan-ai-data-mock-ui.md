# Kế hoạch bổ sung mock UI AI & Data Engineering

Jira: [TL-124 — [EPIC-10] Admin Control Center & AI/Data Governance](https://tama-nguyen.atlassian.net/browse/TL-124)

Ngày khảo sát: **02/12/2026**. Jira TL-124: **To Do**. Tài liệu này là **kế hoạch**, chưa phải
bằng chứng triển khai, duyệt mở rộng nghiệp vụ hay hoàn tất acceptance criteria của các ticket.
Owner của kế hoạch là TL-124 vì quyết định đang được thiết kế là trải nghiệm quản trị dùng chung;
các ticket AI, search, worker và operations tiếp tục sở hữu workflow/engine của mình.

## 1. Kết luận về phạm vi

Không cần tạo thêm một cổng AI/Data Engineering độc lập. Dùng Admin preview hiện có và bốn nhóm
công việc: **Admin Operations**, **AI Center**, **Data Center**, **Evaluation Lab**. Đây là cách
nhóm màn hình, không phải bốn module backend hoặc bốn shell mới. Admin mặc định vẫn giải thích
tính năng nào bị ảnh hưởng, tình trạng hiện tại, nguồn dữ liệu nào liên quan và bước tiếp theo.
Chi tiết kỹ thuật chỉ mở khi cần và có quyền chẩn đoán riêng.

Phần còn thiếu thực sự sau khi tính các phase đã có:

1. Bổ sung trace một tác vụ qua frontend/BFF, Java và Python vào Operations, nối với event/job
   hiện có; thiếu span phải được thể hiện trung thực.
2. Bổ sung góc nhìn chuyên sâu về trạng thái search index và pipeline nguồn → extraction → chunk
   → embedding → index; dùng lại nguồn, giấy phép, lineage và recovery đã được P3/P5 sở hữu.
3. Trong P6, mở rộng Evaluation Lab dùng chung bằng các profile search relevance, RAG,
   hybrid/reranking và FSRS; dùng chung cấu hình phiên bản, so sánh và gate bằng chứng.
4. Nối model selection/authoring của TL-123 với policy/run P4 và benchmark P6; không dựng lại
   giao diện provider, budget hay agent run.
5. TL-139 chỉ là nghiên cứu/POC Content Collector. Không đưa một console collector vào danh mục
   tính năng bắt buộc; nếu sau này được duyệt thì bổ sung view bằng chứng nghiên cứu có nhãn rõ.

Phạm vi bàn giao sau khi kế hoạch được triển khai là FE fixture, route/section/dialog và tương tác
cục bộ. Không triển khai API, engine RAG/search/FSRS, worker, Kafka, Go runtime, provider thật,
schema/database hay generated contract. Kế hoạch không cấp quyền tạo issue, sửa Jira, commit,
đổi branch hoặc push.

## 2. Nguồn và hiện trạng đã kiểm tra

Đọc [AGENTS backend](../../../AGENTS.md), [task-planning](../../../.agent-skills/task-planning/SKILL.md),
[AGENTS FE](../../../../trellis-web/AGENTS.md), [mock-ui](../../../../trellis-web/.agent-skills/mock-ui/SKILL.md),
[learning mock](../../../../trellis-web/.agent-skills/mock-ui/references/learning-mock.md),
[Admin content](../../../../trellis-web/docs/guide/admin-ui-content.md),
[task index](README.md), [kế hoạch Admin tổng thể](plan-admin-mock-ui.md),
[kế hoạch runtime identity/realtime](plan-admin-instructor-realtime.md) và
[FE task index](../../../../trellis-web/docs/tasks/TL-124/README.md).

Baseline backend quan sát: `5bf7a12`; FE HEAD: `8692930`. FE có thay đổi chưa commit trong
`src/entities/adminAi/` tại thời điểm đọc. Đây là checkpoint đang thực hiện P4, không được ghi là
P4 đã pass, đã commit hay đã có đầy đủ route. Mọi triển khai sau phải đọc lại source hiện hành;
không dùng danh sách thiếu tại checkpoint này để ghi đè công việc đồng thời.

| Bằng chứng repository | Hiện trạng và cách tái sử dụng |
| --- | --- |
| [P3 verification](../../../../trellis-web/docs/tasks/TL-124/verification-admin-operations-mock.md), commit `8692930` | Đã có events/detail, dead letters, jobs/detail, health, projections; recovery có reason/confirmation/audit, scope, chặn job trùng và technical disclosure. Dùng lại toàn bộ. |
| [Route constants](../../../../trellis-web/src/shared/constants/routes/adminPreview.routes.ts) | Preview routes hiện có dưới `/admin-preview`; chưa thấy route chuyên biệt search index/trace/evaluation ở checkpoint đọc. Không thay đổi route đã công bố chỉ để đổi tên nhóm UI. |
| [Operations model](../../../../trellis-web/src/entities/adminOperations/adminOperations.types.ts), [fixture](../../../../trellis-web/src/entities/adminOperations/adminOperations.fixtures.ts) | Có event/correlation, recovery jobs, projections có source/indexed revision và worker health. Search/library đã có trạng thái và hành động đồng bộ; không tạo recovery store thứ hai. |
| [P4 model đang làm](../../../../trellis-web/src/entities/adminAi/adminAi.types.ts), [fixture](../../../../trellis-web/src/entities/adminAi/adminAi.fixtures.ts) | Có provider, allowlist/model, budget, run, datasetId, timeline, version, usage reservation/reconciliation và audit. Dùng run/ledger này khi nối dữ liệu và evaluation; file chưa commit chưa là hợp đồng ổn định. |
| P5 theo [kế hoạch hiện có](plan-admin-mock-ui.md#6-các-giai-đoạn-thực-hiện) | Đã được phân phạm vi datasets/license/lineage và question families/review. Phần ingestion chuyên sâu là extension vào P5 hoặc sau P5, không dựng catalog/review queue song song. |
| P6 theo kế hoạch hiện có | Đã bao gồm evaluation/analytics. Bổ sung profile và fixture cho các UC dưới đây vào P6, không tạo phase nền evaluation trùng. |

Kế hoạch này **bổ sung chi tiết phần AI/data còn thiếu**, không thay thế kế hoạch Admin tổng thể
hoặc kế hoạch runtime. Không kết luận Python/Java thiếu engine chỉ từ việc thiếu màn hình FE.

## 3. Ma trận Jira đã xác minh

Đọc trực tiếp summary, description/acceptance criteria, status và parent ngày 02/12/2026.
**Tất cả các ticket trong bảng đều To Do** tại lần đọc này. Các tên dưới đây giữ nguyên Jira;
trong sản phẩm phải dùng ngôn ngữ theo trách nhiệm người dùng. Mô tả acceptance trong bảng là
tóm tắt phạm vi cần thể hiện, không thêm yêu cầu nghiệp vụ mới.

| Ticket và exact title | Parent đã xác minh | Tiêu chí cần thể hiện và quyết định UI |
| --- | --- | --- |
| [TL-34 — [UC-022] Rebuild incorrect projections](https://tama-nguyen.atlassian.net/browse/TL-34) | TL-6 — [EPIC-05] Platform Operations & Contracts | Restore derived data theo scope; canonical attempts/grades không đổi; concurrency/recovery cần xác định. **Reuse P3**, chỉ nối thêm evidence/trace; không console rebuild mới. |
| [TL-35 — [UC-023] Handle Kafka DLQ and replay](https://tama-nguyen.atlassian.net/browse/TL-35) | TL-6 | Scoped replay, audit/lock, dedup, poison failure và reconciliation. **Reuse P3**; không chỉnh payload hoặc reset offset. |
| [TL-41 — [UC-029] Index lessons on publication and unpublication](https://tama-nguyen.atlassian.net/browse/TL-41) | TL-7 — [EPIC-06] Search & Content Ingestion | Latest authoritative revision, ACL/visibility, tombstone, duplicate/late event safety; **thêm index detail chuyên sâu**, recovery vẫn P3. Đây là worker workflow, không phải bằng chứng Jira yêu cầu một console mới. |
| [TL-43 — [UC-031] Evaluate search ranking quality](https://tama-nguyen.atlassian.net/browse/TL-43) | TL-7 | Versioned labeled queries, English/Chinese corpus, baseline, relevance/latency và metric còn cần chọn; **P6 search profile**. |
| [TL-45 — [UC-033] Chunk and embed approved content](https://tama-nguyen.atlassian.net/browse/TL-45) | TL-8 — [EPIC-07] AI Tutor & RAG | Exact source/revision/page/course/lesson scope, approved/license/revocation gate, chunk → embedding → index; **mở rộng P5 ingestion detail**. Không ngầm coi hashing stand-in là semantic embedding thật. |
| [TL-48 — [UC-036] Evaluate RAG offline](https://tama-nguyen.atlassian.net/browse/TL-48) | TL-8 | Permitted versioned questions/evidence, unauthorized/insufficient-evidence cases, retrieval/citation metrics, model/prompt/corpus; **P6 RAG profile**. |
| [TL-49 — [UC-037] Optimize hybrid retrieval and reranking](https://tama-nguyen.atlassian.net/browse/TL-49) | TL-8 | Same dataset/scope, BM25/vector/reranker, latency/cost, ACL/citations/fallback; **P6 comparison profile**, không bật engine hoặc tự promote. |
| [TL-52 — [UC-040] Compare FSRS with baseline](https://tama-nguyen.atlassian.net/browse/TL-52) | TL-9 — [EPIC-08] Practice, Personalization & Analytics | Versioned recall history, time-aware split, fixed-interval baseline, assumptions/metrics; **P6 FSRS profile**, không viết lại lịch sử ôn tập hoặc tự đổi scheduler. |
| [TL-63 — [UC-051] Trace assessment attempt across three runtimes](https://tama-nguyen.atlassian.net/browse/TL-63) | TL-6 | BFF → Java → outbox → Python → outcome, duplicate replay correlated, no PII/secret; **thêm trace view nối P3**, thiếu runtime/span hiện partial. |
| [TL-123 — [AI] Spike: Validate data-first agentic authoring and cost-optimized model routing](https://tama-nguyen.atlassian.net/browse/TL-123) | Không có parent trong dữ liệu Jira trả về | **Offline spike**, pilot master/variants + held-out families, benchmark A–D, money/token/call/time bounds. Model policy/run do P4, dataset/review P5, benchmark P6; không biến spike thành authoring/PPTX production. |
| [TL-139 — [RESEARCH] Evaluate Go integration for Trellis — Content Collector POC](https://tama-nguyen.atlassian.net/browse/TL-139) | Không có parent trong dữ liệu Jira trả về | **Research/POC**, benchmark Go/Python và xem xét Java, bounded concurrency, rights/provenance/SSRF, decision report; không production architecture/deployment. **Deferred UI**, chỉ optional research evidence khi được ưu tiên riêng. |
| [TL-131 — [ADM-007] Expose safe event operations and worker health](https://tama-nguyen.atlassian.net/browse/TL-131) | TL-124 | P3 đã có mock; read/replay/rebuild riêng, redaction, safe recovery. Core vẫn TL-34/35/41/63. |
| [TL-132 — [ADM-008] Manage AI provider policies, budgets and usage ledger](https://tama-nguyen.atlassian.net/browse/TL-132) | TL-124 | P4 đang làm: provider/model/routing/budget/ledger/kill switch. Không tạo lại ở plan này. |
| [TL-133 — [ADM-009] Inspect agent runs, tool calls and generation jobs](https://tama-nguyen.atlassian.net/browse/TL-133) | TL-124 | P4 đang làm: run timeline/version, permitted tool results, retry/cancel. Không private reasoning/secret, completed khác approved. |
| [TL-134 — [ADM-010] Review question families, variants and content quality](https://tama-nguyen.atlassian.net/browse/TL-134) | TL-124 | P5 sở hữu family/variant/answer checks và review, pinned attempt revision; link từ run/evaluation, không tạo review queue khác. |
| [TL-135 — [ADM-011] Govern educational datasets, licenses and lineage](https://tama-nguyen.atlassian.net/browse/TL-135) | TL-124 | P5 sở hữu catalog/license/revision/lineage và revoke impact; unknown rights/revoked chặn retrieval dù index cũ. |
| [TL-136 — [ADM-012] Build AI evaluation and experiment lab](https://tama-nguyen.atlassian.net/browse/TL-136) | TL-124 | P6 sở hữu Lab chung; holdout, independent review, predeclared thresholds, reproducibility, giả lập có nhãn và không auto-promote. |
| [TL-137 — [ADM-013] Expose curriculum coverage and question item analytics](https://tama-nguyen.atlassian.net/browse/TL-137) | TL-124 | P6 analytics dùng denominator/asOf/cohort/version, small-cohort suppression; chỉ liên kết, không coi observed accuracy là calibrated difficulty hoặc quyết định xử phạt. |

Các parent được nêu là quan hệ Jira thực tế, không phải quan hệ phụ thuộc do kế hoạch tự tạo.
TL-123/TL-139 không có parent trả về không có nghĩa được nhập vào epic TL-124. Mock coverage
không hoàn tất runtime DoD của các issue, kể cả nơi Jira có nhắc automated test evidence.

## 4. Kiến trúc trải nghiệm và inventory

Các đường dẫn là đề xuất FE dưới `/[locale]/admin-preview`; bỏ locale trong bảng. Đích tích hợp
về sau giữ suffix dưới `/admin` khi đủ contract/permission. Không chuyển preview vào `/admin`
trong phạm vi này. Giữ protected parent và auth-mock gate hiện có; không thêm lại NODE_ENV guard.

| Nhóm / route hoặc section | Loại và dữ liệu mặc định | Dialog, thao tác và liên kết |
| --- | --- | --- |
| **Admin Operations** — `/operations/health`, `/events`, `/events/[eventId]`, `/dead-letters`, `/jobs`, `/jobs/[jobId]`, `/projections` | **Reuse P3**. Affected feature, failed/pending work, freshness và next action. Không thay bằng dashboard Kafka. | RecoveryDialog hiện có; bổ sung link trace/index/ingestion có quyền, giữ filter/scope khi quay lại. |
| `/operations/traces/[traceId]` | **Mới, specialist**. Timeline theo frontend/BFF/Java/outbox/Python/projection; từng bước có evidence available/missing, outcome, thời điểm. Đầu trang vẫn là tên tác vụ/attempt giả lập và ảnh hưởng sản phẩm. | Chỉ đọc; mở event/job/run/attempt summary đúng scope. Không nút replay trực tiếp từ span; điều hướng về nơi đang sở hữu action. Không giả tạo span để làm trace trông hoàn chỉnh. |
| `/operations/search-indexes`, `/operations/search-indexes/[indexId]` | **Mới, specialist**. Inventory index theo tính năng/scope, freshness, coverage known/unknown, source/index version và trạng thái ACL/revocation kiểm chứng. Detail có document sample đã làm sạch, revision mismatch, tombstone và last job. | Request update mở recovery flow P3 với target allowlist; link job hiện có. Không nhập tên index tùy ý, câu truy vấn raw, offset, reset/drop/recreate index. |
| **AI Center** — `/ai/providers`, `/ai/providers/[providerId]`, `/ai/budgets`, `/ai/usage`, `/ai/runs`, `/ai/runs/[runId]` | **Reuse P4**, route cụ thể đối chiếu lại khi P4 xong. Business summary: tác vụ, tài nguyên/chi phí, chất lượng review, model policy. Advanced: versions/routing evidence. | Policy/budget/test/retry/cancel/kill switch thuộc P4. Chỉ thêm links dataset revision → output draft → review → evaluation, và lý do chọn model theo policy có phiên bản; không hiển thị private reasoning. |
| **Data Center** — `/datasets`, `/datasets/[datasetId]` | **Reuse P5** catalog, License/Versions/Lineage/Indexing. Nguồn, quyền sử dụng, tình trạng xử lý và downstream impact là nội dung mặc định. | Approval/revoke/reindex và review vẫn P5/P3. Thêm ingestion summary; mở chuyên sâu khi có quyền. |
| `/datasets/[datasetId]/ingestion/[ingestionId]` | **Mới khi cần deep link**, vào từ Indexing tab P5; không thêm ingestion catalog song song. Stages extraction/chunk/embedding/index, stage errors và blocked causes; chunk/page/revision evidence ở specialist section. | Chunk evidence drawer chỉ có excerpt synthetic được phép; link exact source revision/page, index/job/run. Retry stage chuyển tới bounded recovery của owner; không tự thiết kế action retry nếu runtime chưa có semantics. |
| **Evaluation Lab** — `/ai/evaluations`, `/ai/evaluations/[evaluationId]`, `/ai/evaluations/compare` | **Reuse P6**, chung list/detail/compare; profile selector cho authoring, search, RAG, retrieval và FSRS. Tên thí nghiệm, câu hỏi quyết định, dữ liệu, baseline và mức bằng chứng trước metric kỹ thuật. | Setup dialog/drawer mô phỏng; snapshot config, review sample, compare. Không thêm `/fsrs-console`, `/rag-console` hoặc route evaluation riêng cho mỗi thuật toán. |
| Research collector evidence | **Chưa thêm route/nav**. Nếu TL-139 được ưu tiên và duyệt UI: section research có link report/benchmark và trạng thái chưa adopt. | Read-only mặc định. Không nút crawl website, nhập credentials/URL bất kỳ, deploy Go, vận hành collector production hay đổi runtime. |

Nếu một section đủ đáp ứng review thì không thêm route. Route mới phải có thin page, route constant,
localized metadata, not-found và back link. Mục chưa dựng hiển thị disabled hoặc không hiện theo
capability, không dẫn tới 404. Không đưa ID nội bộ lên nhãn navigation chính.

## 5. Evaluation: một framework trình bày, nhiều profile

Mỗi experiment có hypothesis/decision, baseline, dataset revision/rights/scope, split, corpus/index
snapshot, sample denominator, runner/config version, model/prompt/tool/embedding/reranker version
khi liên quan, seed nếu áp dụng, thời điểm, units/currency và nguồn chi phí. Thông tin không có
phải là `unknown`/`notApplicable` có kiểu, không điền chuỗi rỗng hoặc số 0.

| Profile | Setup và evidence cụ thể | Failure/limitation bắt buộc |
| --- | --- | --- |
| Authoring — TL-123 | A baseline; B cùng model + curated data; C thêm domain tools/checks; D thêm routing/cache/batch nếu áp dụng. Family-separated pilot/holdout, reviewer/rubric, answer correctness, alignment/equivalence, duplicates, accepted count, cost/time per approved output. | Không so A–D nếu model/corpus/split khác ngoài biến đang nghiên cứu mà không nêu rõ. Không reviewer độc lập, accepted count = 0, hoặc thiếu giá thì không tính cost per approved như một kết quả tin cậy. PPTX chỉ ghi feasibility, không pretend renderer. |
| Search — TL-43 | English/Chinese labeled query sets, language slices, corpus snapshot, ranking version; relevance + latency, ví dụ nDCG/Recall/MRR là metric đề xuất cần owner chốt. | Label coverage, query count, no judgments, missing language slice, timeout và confidence/uncertainty; không chọn metric sau khi thấy kết quả để tuyên bố thắng. |
| RAG — TL-48 | Question/evidence revision, retrieval hit, answer/citation correctness và exact citation source/page; authorized, denied, insufficient-evidence slices. | Không có gold evidence/rubric, source revoked, citations mismatch, privacy/ACL failure; output restricted không xuất hiện trong sample drawer. Không coi refusal ở case thiếu evidence là hallucination mặc định. |
| Hybrid/reranking — TL-49 | BM25/vector mix, reranker/config version, same dataset/scope/filter/corpus, quality/latency/cost, declared fallback. | Incomparable snapshots, unknown cost, access leakage hoặc citation loss thì blocked/limited evidence; không nút bật production chỉ vì metric giả lập cao hơn. |
| FSRS — TL-52 | Recall-history revision, eligibility/filter, time-aware split, fixed-interval baseline, scheduler/version/parameters, horizon; metric/cost cần xác định. | Insufficient histories, leakage do split sai, thiếu follow-up, cohort imbalance; không sửa past reviews, lịch học cá nhân hoặc live scheduler. |

Compare cần tối thiểu hai kết quả có provenance và một bảng **điều kiện so sánh**. Khác dataset,
scope, split, rubric, metric definition, measurement window hoặc currency/pricing basis phải chỉ ra
cụ thể; mặc định không xếp hạng winner khi không tương đương. Nếu người dùng vẫn xem cạnh nhau,
gắn “Không thể kết luận từ so sánh này”. Chỉ gọi khác biệt có ý nghĩa khi phương pháp và khoảng
bất định có dữ liệu; fixture không tự sinh p-value/confidence interval.

Gate riêng: rights/access, completeness, reproducibility, review independence, quality và cost.
Threshold được snapshot trước run; ghi rõ chưa được chốt nếu chỉ là demo policy. “Passed gate”
không là approval xuất bản hoặc production promotion. Result giả lập luôn có nhãn; graph có bảng
tương đương, đơn vị, denominator, `asOf` và trạng thái missing/stale.

## 6. Fixture graph và ownership của state

Giữ `app → features → entities → shared → ui`, TypeScript strict, không `any`, không barrel.
Entity mock gồm `.constants.ts`, `.types.ts`, `.fixtures.ts` và transition/helper khi thực sự cần.
Header ghi rõ local-only và contract adapter nào sẽ thay thế. Không tạo `.api.ts`, `.queries.ts`,
MSW handlers hoặc BFF route cho endpoint chưa tồn tại chỉ để mô phỏng một màn hình.

```text
dataset → version/license/visibility → approved source revision/page
   ├→ ingestion job → extraction → chunks → embedding version → index revision
   │      └→ event/correlation → recovery job → trace evidence → audit
   ├→ question master revision → variant draft → review decision → approved artifact
   └→ evaluation dataset/split/rubric → experiment config → result/sample/gates

provider policy/model + budget → AI run → permitted tool evidence → draft artifact
                                 ├→ usage ledger → reserved/reconciled budget totals
                                 ├→ dataset/source revision + question family
                                 └→ evaluation + operation/trace reference + audit
```

Đây là graph fixture, không đề xuất entity/database hoặc event contract. Dùng ID ổn định, timestamp
cố định, dữ liệu neutral/synthetic; không ticket ID, customer/host thật, PII, answer keys không có
quyền hoặc secret trong source/fixture/comment. Dùng `example.test` khi cần domain mẫu.

- OperationsModel hiện có sở hữu event/job/projection/recovery audit; AiModel P4 sở hữu
  provider/budget/run/usage. P5 sở hữu dataset/family/review. Chỉ thêm typed specialist read model
  cho ingestion/trace/index và experiment read model của P6 khi loại hiện tại chưa biểu diễn được.
  Không tạo bản sao ledger hoặc tự tính budget từ một tập fixture khác.
- Giao diện composition nối bằng references có kiểu; không import feature page của nhau hoặc
  buộc entities phụ thuộc features. Cross-domain fixture associations được lắp ở composition/factory
  phù hợp; derived counts/filter/freshness tính từ cùng graph.
- Các ID dataset mẫu P4 (`dataset-language`, `dataset-library`) và P3 (`dataset-sample`) hiện là
  baseline độc lập. Khi P5 có registry, chốt explicit mapping hoặc thêm records tương ứng; không
  đổi ID âm thầm, không link đến record không tồn tại và không giả rằng chúng đã là cùng nguồn.
- Source revoke tạo trạng thái denied ngay ở mô hình mô phỏng retrieval/use; index stale vẫn có
  thể hiện metadata nhưng không excerpt hoặc evidence bị cấm. Không tự xóa lịch sử audit/run đã
  xảy ra; thể hiện downstream needs review. Grant/scope không hợp lệ phải bị chặn cả detail/action.
- Run hoàn tất chỉ có draft; ingestion hoàn tất chưa chứng minh license approved; index fresh
  chưa chứng minh ACL đúng; job queued chưa là recovery succeeded; budget pending chưa là miễn phí.
- Draft form và fixture transitions ở local preview state; không copy live React Query/useMe vào
  store. Reuse provider/panel hiện có, không timer/background engine giả. Reset fixture chỉ ở
  scenario panel, không có reset hệ thống trong sản phẩm.

## 7. Quyền đọc, chẩn đoán và thao tác đặc quyền

Tên dưới đây là trách nhiệm/capability mock đề xuất, không phải permission string runtime đã chốt.
Dùng capability model hiện có khi khớp; diagnostics dùng capability riêng hiện có. Preview persona
không cấp role thật, không sửa token, PERMISSIONS/generated types hoặc `/api/auth/me`.

| Trách nhiệm | Được đọc | Đặc quyền tách riêng |
| --- | --- | --- |
| Admin nghiệp vụ | Summary đúng scope: affected feature, data freshness, task status và next action | Không tự có diagnostics, replay, model/budget edit hoặc quyền xem restricted samples. |
| System operator | Operations và task impact | Recovery/rebuild/reindex theo target allowlist; diagnostics không tự cấp quyền recovery. |
| AI operator | Policy summary, permitted runs, usage | Policy/budget/stop/retry/cancel theo P4; budget admin không tự được xem prompt/tool results nhạy cảm. |
| Data steward | Source/license/provenance/downstream usage | Approve/revoke theo P5; technical ingestion evidence riêng; không mặc định được answer-key review. |
| Evaluator/researcher | Permitted experiment/config/result/sample | Setup/run request/review có capability riêng; không được promote, đổi scheduler hoặc publish. |
| Technical specialist | Collapsed diagnostics theo resource scope | Read-only trace/index/chunk evidence; mutation vẫn đòi capability owner tương ứng. |

Đọc list/detail/related links phải cùng resource scope. Object tồn tại ngoài scope không bị lộ qua
counts, search suggestion, trace edges, sample, error text hoặc export. Không có grant toàn cục chỉ
vì được vào Admin. UI hiding chỉ phục vụ UX; tích hợp thật vẫn cần server enforcement riêng.

Mọi action đặc quyền trong mock phải kiểm tra lại capability, scope, current state/revision,
reason và explicit confirmation trong transition. Dialog nêu rõ đối tượng/phạm vi, dữ liệu nào
thay đổi, tác động downstream, background behavior, giới hạn cancel/reversal và nhãn local-only.
Giữ input khi fail; pending khóa submit lặp; conflict cho biết cần đọc trạng thái mới. Queue accepted
điều hướng tới existing job/run; không toast rằng đã khôi phục hoặc đã nâng chất lượng.

Audit dùng cùng model owner, có actor/scoped target/action/reason/time/outcome/correlation, liên kết
vào audit P2/P3/P4 hiện có. Không thêm “audit” chỉ là toast hoặc bảng log độc lập không nối workflow.
Retry chỉ cho state cho phép, có bounded attempts và chặn active duplicate; nếu runtime semantics
chưa chốt thì nút yêu cầu recovery phải disabled với lý do thay vì tự tạo promise an toàn.

Không raw Kafka payload, offset reset, payload editing, raw SQL, arbitrary broker/index/URL input,
secret/key/token, private reasoning, unrestricted logs hoặc free-form tool execution. Không gọi
model, download/crawl nguồn, gửi email, sửa điểm hoặc ghi dữ liệu thật. Các giới hạn calls/tokens/
money/time trong TL-123 chỉ được minh họa bằng fixture policy, không tuyên bố đã enforce runtime.

## 8. States và kịch bản review

Mỗi list/detail có **loading, empty, error + retry, not found, ready**. Denied portal và denied
capability/scope là trạng thái riêng; không giả error 500, không render dữ liệu trước rồi che.
Panel scenario hiện có là công cụ review thu gọn; nội dung product không hướng người dùng sửa fixture.

| Nhóm scenario | Điều phải kiểm chứng bằng thao tác UI |
| --- | --- |
| State nền | Năm state ở list/detail, filtered-empty khác chưa có dữ liệu; unknown ID có not-found/back link; retry màn lỗi không phải retry worker. |
| Quyền | Business admin không thấy technical section; specialist thấy diagnostics nhưng không recovery; evaluator không thấy restricted source/sample; deep link ngoài scope không lộ dữ liệu. |
| Recovery/trace | Event failed → request replay P3 → job queued/running/failed hoặc succeeded → trace bổ sung evidence đúng sự kiện. Duplicate replay/in-progress bị chặn; missing Python span hiển thị partial, không successful end-to-end. |
| Search/index | Revision stale, late publish sau revoke, tombstone pending, permission mismatch, freshness unavailable; request update không làm nguồn revoked khả dụng. |
| Ingestion | Rights unknown/unapproved/revoked blocked; extraction/chunk/embed/index có failure riêng; chunk source/page mismatch; synthetic chunk evidence chỉ ở scope cho phép; duplicate job không tạo duplicate lineage. |
| AI graph | Run từ P4 nối dataset P5, review draft và usage ledger; pending/reconciled phân biệt; denied budget/paused policy không tự fallback đắt hơn. Model policy change không sửa config snapshot của run/evaluation cũ. |
| Evaluation evidence | No results, partial run, failed slice, tiny sample, missing independent review, missing cost, no accepted artifacts, incomparable configs, stale corpus và unknown thresholds. Không hiện winner/0% như kết quả xác nhận. |
| FSRS/analytics | Time leakage hoặc thiếu recall history chặn kết luận; small cohort suppressed; aggregate không mở individual histories; không đổi past reviews/grades. |
| Research | TL-139 không có nav/action bắt buộc; nếu optional view được duyệt thì research label và recommendation adopt/defer/reject không đồng nghĩa production adopted. |

## 9. Design System, nội dung và responsive

Theo [Admin content guide](../../../../trellis-web/docs/guide/admin-ui-content.md), giữ default bằng
ngôn ngữ công việc: “Cập nhật dữ liệu tìm kiếm”, “Nguồn gốc và lịch sử sử dụng dữ liệu”, “Tác vụ AI”,
“Thông tin chưa có”; consumer/revision/event/attempt identifiers ở **Chi tiết kỹ thuật** thu gọn.
Không bịa affected-user count, successful timestamp, retry schedule, ETA hoặc SLA. Automatic
recovery chỉ được mô tả nếu policy fixture chỉ rõ; không ngụ ý có engine đang chạy.

UI mới dùng Astryx + Trellis semantic tokens hiện có. Đọc template/block/props bằng Astryx CLI;
mở rộng frame hiện có, không scaffold đè. Dữ liệu dày là Table/List; graph lineage/trace có readable
list/table fallback. Không palette/font/shadow/token mới cho console kỹ thuật, không raw hex/px
hoặc inline style. Icons qua `@/ui/icons/lucide`; chỉ thêm `ui/` khi app-agnostic và Astryx chưa có.

Mọi copy/aria/dialog/state/filter qua next-intl đủ **vi/en/zh**, ICU placeholders parity; dịch câu tự
nhiên theo trách nhiệm. Nội dung fixture giữ ngôn ngữ nguồn; dates/numbers/currency theo locale.
English/Chinese query corpus không biến thành nghĩa vụ dịch dataset sang mọi locale.

375px: Menu bên phải dùng mobile navigation hiện có; không primary nav cuộn ngang. Summary/filter
stack dọc, compare chọn từng configuration/metric ở mobile, lineage/trace thành danh sách. Trang
không tràn ngang; bảng chuyên sâu nếu cần có vùng cuộn riêng nhưng action/ảnh hưởng chính vẫn thấy
không cần cuộn ngang. Dialog nằm trong viewport; keyboard/focus trap/focus return, visible focus,
status có chữ/icon, heading order và reduced motion phải review. Kiểm tra light/dark, tablet/desktop
và cả ba locale; chart không dựa màu đơn độc.

## 10. Thứ tự triển khai và review gates

Không đổi tên P3–P6 hiện có. Các bước dưới là work package bổ sung, ghép vào phase phù hợp; không
là một backlog mới tự động được phép thực hiện. Không ước lượng runtime effort từ mock effort.

| Bước | Dependency và phạm vi cụ thể | Điều kiện kết thúc |
| --- | --- | --- |
| A0 — Chốt extension contract của fixture | Đọc lại P4 hiện hành và P5/P6 plan; xác nhận route/capability/read-model owner; registry IDs dataset/run/job/index và localization namespace. | Ma trận reuse/new/deferred đúng source; không duplicate console/store; link targets tồn tại hoặc inert có lý do. Không sửa đè worktree P4. |
| A1 — Trace extension sau P3 | P3 đã pass; thêm trace read model/view và permission-scoped links. Model liên kết phải chạy được mà không cần backend/Python live. | Một trace có đủ evidence giả lập và một trace partial; event/job deep links đúng; no secrets/PII/raw payload; recovery vẫn do P3. |
| A2 — Data diagnostics sau/ghép P5 | P5 license/catalog/lineage fixture và P4 run references đã có; thêm index inventory/detail và ingestion stages/chunk evidence. | Source approved → ingestion/index → run/draft liên kết; revoked/stale không dùng được; reindex dùng job P3, không mutation engine thứ hai. |
| A3 — Evaluation profiles trong P6 | P4 usage/policy, P5 rights/family/review và P6 common Lab. Thực hiện authoring baseline trước, sau đó search/RAG/retrieval/FSRS theo fixture sẵn có. | Cùng setup/list/detail/compare; reproducible snapshot; every profile có missing/uncertain/incomparable path; không auto-promote, không false improvement claim. |
| A4 — Review xuyên màn hình | A1–A3 + existing P4/P5/P6. Chỉ bổ sung optional collector evidence nếu có quyết định ưu tiên riêng. | Route/scenario manifest, permission pass, DS/i18n/mobile/light-dark/keyboard evidence, kết quả gates và limitations được ghi vào task index. |

Mỗi bước giữ phase verification ở FE task folder, canonical plan/impact index ở backend. Khi scope
đổi phải cập nhật README cùng change và ghi rõ phần superseded; không để hai plan cùng nhận mình
là nguồn quyết định độc lập. Không đổi Jira status khi chỉ hoàn thành mock.

Đối với lần triển khai FE sau này: chạy `npm run contracts:check`, `npm run typecheck`, `npm run lint`,
`npm run format:check`, `npm test` (tooling suites hiện có), `npm run i18n:check`, `npm run build`,
`npm run budget:check`, cùng Astryx doctor cho vùng đã dựng. Không nâng bundle budget để né lỗi.
Không viết feature tests mới theo T5; manual/browser scenario evidence không được gọi là E2E runtime
acceptance. Mở từng route mới và mọi luồng chính, vi/en/zh, 375px/light-dark/keyboard; ghi actual
pass/fail, không ghi “đã kiểm tra” chỉ từ typecheck. Nếu phát hiện contract/API cần đổi, tách yêu cầu
tích hợp và theo workflow generator hiện có, không hand-edit generated output.

Riêng change kế hoạch này chỉ cần kiểm link, đối chiếu Jira/evidence, `git diff --check` và README
index đồng bộ; không yêu cầu chạy FE/backend build khi chưa có source implementation thay đổi.

## 11. Các quyết định thực sự còn mở

1. **Quyền specialist khi tích hợp:** reuse permission domain nào cho trace/index/chunk/evaluation
   samples, scope inheritance và quyền source vs artifact; mock capability không quyết định hợp đồng.
2. **Runtime action semantics:** projection concurrency, per-stage ingestion retry/cancel, dedup,
   audit retention và trace data availability; chưa có thì chỉ read-only/disabled, không tự suy ra.
3. **Evidence policy:** metric/threshold cho search và FSRS, minimum sample, uncertainty method,
   independent review và allowlist synthetic excerpts. Mock được biểu diễn “chưa chốt”.
4. **Reproducibility:** snapshot schema cho corpus/index/policy/pricing, comparability rules và
   accepted-artifact attribution của cost per approved output cần owner AI/data xác nhận trước runtime.
5. **TL-139:** tiếp tục defer UI; chỉ cân nhắc sau báo cáo POC/adoption decision và scope được giao.
   Không cần Go/runtime decision để hoàn tất mock extension AI/data hiện được lập kế hoạch.

Các điểm mở này không ngăn chuẩn bị fixture mock có nhãn đề xuất. Chúng ngăn việc khẳng định policy,
engine hoặc production readiness đã được chốt. Kế hoạch không yêu cầu owner duyệt lại phần P3/P4/P5/P6
đã được phân phạm vi và không tự mở rộng quyền ghi Jira hay triển khai runtime.
