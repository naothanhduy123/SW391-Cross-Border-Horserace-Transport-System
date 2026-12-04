# TASK_BREAKDOWN — Chia việc FE / BE cho nhóm

Chia theo **chức năng** (không theo vai trò người dùng). Mỗi chức năng có phần Backend và Frontend, tách thành task nhỏ có mã, người làm, phụ thuộc và tiêu chí hoàn thành. Nội dung bám theo repo gốc: mỗi task ghi rõ module/trang cần tham chiếu. Bảng dạng bảng tính nằm ở `docs/tasks.csv` (mở bằng Excel/Google Sheets, hoặc nhập vào GitHub Projects).

## 1. Quy ước
- **Mã task**: `F<chức năng>-<BE|FE>-<số>`, ví dụ `F1-BE-05`. Phụ thuộc ghi bằng mã task.
- **Cỡ**: S ≈ nửa ngày (1 điểm), M ≈ 1 ngày (2 điểm), L ≈ 2 ngày (3 điểm). Đây là ước lượng sơ bộ, nhóm tự hiệu chỉnh sau tuần đầu.
- **Giai đoạn (GĐ)**: nhóm task có thể làm song song; task chỉ phụ thuộc task ở cùng hoặc giai đoạn trước.
- **Một task = một nhánh + một Pull Request**: tách từ nhánh cá nhân, đặt tên `be/<tên>/F1-BE-05-ngan-gon` hoặc `fe/<tên>/F1-FE-05-ngan-gon`. Quy trình chi tiết: `GIT_WORKFLOW.md`.
- **Làm theo hợp đồng API (contract-first)**: trước khi bắt đầu mỗi chức năng, người làm BE chốt endpoint + DTO vào `API_CONTRACT.md`; người làm FE dựa vào đó dựng giao diện, không chờ code BE xong. Xem `TEAM-01`.
- **Migration**: mỗi chức năng dùng dải số Flyway riêng (F0: `V10–V19`, F1: `V20–V29`, F2: `V30–V39`, …) để không đụng nhau; đã bật `spring.flyway.out-of-order`. Không sửa migration đã chạy.

## 2. Phân công theo chức năng
| Chức năng | Giai đoạn | Backend | Frontend |
|---|---|---|---|
| **F0 Nền tảng & Xác thực** | 1 | Bảo (7), Đại (2), Duy (2) | Long (6), Đạt (3) |
| **F1 Hồ sơ ngựa & Yêu cầu vận chuyển** | 2 | Bảo (9) | Long (8) |
| **F2 Tài liệu & Tuân thủ** | 2 | Đại (11) | Đạt (8) |
| **F3 Báo giá & Thanh toán** | 3 | Đại (8), Bảo (1) | Đạt (7) |
| **F4 Đội xe, Nhân sự & Tuyến đường** | 2 | Duy (7) | Long (3), Đạt (3) |
| **F5 Lập chuyến, Theo dõi & Bàn giao** | 3 | Duy (9) | Long (9) |
| **F6 Sức khoẻ, Sự cố & Bồi thường** | 3–4 | Bảo (6), Đại (5) | Đạt (6) |
| **F7 Thông báo, Dashboard, Báo cáo & Dữ liệu demo** | 4–5 | Duy (4), Bảo (2) | Long (2), Đạt (2) |

(Số trong ngoặc là số task. Cột Giai đoạn là số GĐ bắt đầu–kết thúc.)

## 3. Tải công việc (cân bằng)
| Thành viên | Nhóm | Số task | Tổng điểm | Ước tính ngày công |
|---|---|---|---|---|
| Trần Vũ Gia Bảo | BE | 25 | 50 | ≈ 25 |
| Trần Bình Hoàng Đại | BE | 26 | 53 | ≈ 26 |
| Não Quảng Thành Duy | BE | 22 | 49 | ≈ 24 |
| Hàn Thành Long | FE | 28 | 60 | ≈ 30 |
| Hồ Thành Đạt | FE | 29 | 59 | ≈ 30 |

Tổng 130 task + 3 task chung của cả nhóm. FE mỗi người nhiều điểm hơn BE vì chỉ có 2 người FE cho 19 nhóm trang; nếu FE bị quá tải, BE rảnh ở GĐ4–5 hỗ trợ (ví dụ viết test FE, rà soát giao diện).

## 4. Lộ trình theo giai đoạn
| Giai đoạn | Mục tiêu hoàn thành (Definition of Done) | Chức năng |
|---|---|---|
| GĐ1 – Nền tảng | Đăng ký/đăng nhập được, phân quyền theo vai trò, khung giao diện + menu theo vai trò chạy, `mvn test` và `npm test` xanh. | F0 |
| GĐ2 – Dữ liệu gốc & hồ sơ | Khách tạo ngựa & yêu cầu; nội bộ duyệt yêu cầu; tải/duyệt tài liệu; quản lý xe, nhân sự, tuyến. | F1, F2, F4 |
| GĐ3 – Giao dịch & vận hành | Báo giá → chấp nhận → hóa đơn → thanh toán mô phỏng; lập chuyến có kiểm tra xung đột; theo dõi và bàn giao; sự cố & khiếu nại phía BE. | F3, F5, F6 |
| GĐ4 – Hoàn thiện nghiệp vụ | Sức khoẻ ngựa, sự cố, khiếu nại có đủ giao diện; thông báo; báo cáo. | F6, F7 |
| GĐ5 – Tích hợp & hoàn tất | Dashboard, dữ liệu demo, rà soát phân quyền, chạy trơn toàn luồng A–H, tài liệu cuối. | F7 |

## 5. Chi tiết task theo chức năng

### F0 — Nền tảng & Xác thực
Khung dự án, bảo mật JWT, tài khoản, hồ sơ cá nhân, dữ liệu tham chiếu, design system và khung giao diện.

**Backend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F0-BE-01` | Khởi tạo Spring Boot 3.5 / Java 21, cấu trúc package theo module, profile dev/test/prod | `pom.xml`, `application*.yml`, `.env.example` | S | Bảo | — | `mvn test` chạy được; profile `dev` đọc `backend/.env` | 1 |
| `F0-BE-02` | Cấu hình Flyway + quy ước đánh số migration theo từng tính năng | `db/migration/V*`; bật `out-of-order` | S | Bảo | — | Mỗi tính năng có dải số riêng (F0: V1x, F1: V2x…); migration rỗng chạy được trên SQL Server | 1 |
| `F0-BE-03` | Lớp dùng chung: ApiResponse/lỗi chuẩn, GlobalExceptionHandler, AppClock, CodeGenerator, Money | `common/*`, `config/AppClock` | M | Bảo | F0-BE-01 | Mọi lỗi trả JSON thống nhất (mã, thông điệp); có unit test | 1 |
| `F0-BE-04` | Bảo mật: JWT filter, UserPrincipal, SecurityConfig, CORS, phân quyền theo vai trò | `security/*`, `config/SecurityConfig` | L | Bảo | F0-BE-03 | Gọi API không token → 401; sai vai trò → 403; token hết hạn bị từ chối | 1 |
| `F0-BE-05` | Entity AppUser + enum Role + BCrypt, tài khoản theo 5 vai trò | `user/entity`, V1 `app_user` | S | Bảo | F0-BE-02 | Ràng buộc CHECK role ở DB; email duy nhất | 1 |
| `F0-BE-06` | Auth: đăng ký (chỉ tạo CUSTOMER), đăng nhập, `GET /api/auth/me` | `AuthController`, `AuthService` | M | Bảo | F0-BE-04, F0-BE-05 | Đăng ký không tạo được vai trò khác CUSTOMER; đăng nhập sai trả 401 | 1 |
| `F0-BE-07` | Quên / đặt lại mật khẩu (token dùng một lần, lưu băm SHA-256, có hạn) | `PasswordResetService`, V4 `password_reset_token` | M | Đại | F0-BE-06 | Token dùng 2 lần bị từ chối; token hết hạn bị từ chối | 1 |
| `F0-BE-08` | Tài khoản & hồ sơ khách: `PUT/POST /api/users/me`, `/password`, `/api/customers/me` | `AccountController`, `CustomerController` | M | Đại | F0-BE-06 | Đổi mật khẩu yêu cầu mật khẩu cũ; hồ sơ khách chỉ sửa được của chính mình | 1 |
| `F0-BE-09` | Dữ liệu tham chiếu: quốc gia, loại chuồng (`/api/reference/*`) + migration dữ liệu | `ReferenceController`, V2 | S | Duy | F0-BE-02 | API trả đủ quốc gia/loại chuồng; migration chạy lặp lại không lỗi | 1 |
| `F0-BE-10` | Swagger/OpenAPI, profile test H2, tiện ích test (TestData) | `application-test.yml`, `springdoc` | S | Duy | F0-BE-04 | Swagger mở được ở profile dev, tắt ở prod; `mvn test` không cần SQL Server | 1 |
| `F0-BE-11` | Test tích hợp xác thực & phân quyền | `AuthApiIntegrationTest`, `AccessControlIntegrationTest` | M | Bảo | F0-BE-07, F0-BE-08 | Test xanh; phủ 401/403/đăng ký/đổi mật khẩu | 1 |

**Frontend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F0-FE-01` | Khởi tạo Vite + React 18 + TypeScript, cấu trúc thư mục, cấu hình vitest | `frontend/` (`vite.config.ts`, `tsconfig*`) | S | Long | — | `npm run dev`, `npm test`, `npx tsc -b` chạy được | 1 |
| `F0-FE-02` | Design system: token CSS màu xanh lá–đen, Button, Form, Modal, Badge, DataTable, States, Navigation | `styles/design-system.css`, `components/*` | L | Đạt | F0-FE-01 | Có đủ trạng thái hover/focus/disabled/error; tương phản đạt chuẩn | 1 |
| `F0-FE-03` | API client axios (gắn token, xử lý 401/403/lỗi), `endpoints.ts`, `types/api.ts`, `types/enums.ts` | `api/client.ts`, `api/endpoints.ts`, `types/*` | M | Long | F0-FE-01 | Hết phiên tự về trang đăng nhập; lỗi API hiện thông báo thân thiện | 1 |
| `F0-FE-04` | Auth context, route guards, `routes/access.ts`, AppLayout (sidebar theo vai trò, topbar, menu tài khoản) | `auth/*`, `routes/*`, `layouts/AppLayout.tsx` | L | Long | F0-FE-02, F0-FE-03, F0-BE-06 | Mỗi vai trò chỉ thấy menu/route của mình; vào route cấm → trang 403 | 1 |
| `F0-FE-05` | Trang đăng nhập & đăng ký | `features/auth/LoginPage`, `RegisterPage` | M | Long | F0-FE-04 | Validate form; hiện lỗi từ server; chuyển trang sau đăng nhập | 1 |
| `F0-FE-06` | Quên / đặt lại mật khẩu | `ForgotPasswordPage`, `ResetPasswordPage` | S | Đạt | F0-FE-05, F0-BE-07 | Luồng gửi yêu cầu → nhập mật khẩu mới hoạt động | 1 |
| `F0-FE-07` | Hồ sơ & cài đặt (thông tin, đổi mật khẩu) | `ProfilePage` | M | Long | F0-FE-05, F0-BE-08 | Sửa thông tin và đổi mật khẩu thành công/hiện lỗi đúng | 1 |
| `F0-FE-08` | Trang lỗi 403/404, tiện ích định dạng tiền/ngày, validation dùng chung | `features/common/*`, `lib/format` | S | Đạt | F0-FE-02 | Định dạng VND/ngày đúng locale; có unit test | 1 |
| `F0-FE-09` | Test component, guards, trang đăng nhập/đặt lại mật khẩu | `test/components`, `guards`, `LoginPage`, `PasswordReset` | M | Long | F0-FE-06, F0-FE-07 | `npm test` xanh | 1 |

### F1 — Hồ sơ ngựa & Yêu cầu vận chuyển
Khách quản lý ngựa, tạo yêu cầu vận chuyển; máy trạng thái yêu cầu và các bước thẩm định/duyệt.

**Backend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F1-BE-01` | Migration + entity ngựa (`horse`, giá trị khai báo, loại chuồng) | `horse/entity`, V1 | M | Bảo | F0-BE-05 | Giá trị khai báo chỉ để tham chiếu bảo hiểm, không dùng tính giá | 2 |
| `F1-BE-02` | API ngựa: list/get/create/update/delete, kiểm tra quyền sở hữu, xoá mềm | `HorseController` (5 endpoint) | M | Bảo | F1-BE-01, F0-BE-04 | Khách chỉ thấy/sửa ngựa của mình; xoá ngựa đang trong yêu cầu bị chặn | 2 |
| `F1-BE-03` | Migration + entity yêu cầu, ngựa trong yêu cầu, lịch sử trạng thái | `transportationrequest/entity` | M | Bảo | F1-BE-01 | Mỗi lần đổi trạng thái ghi `request_status_history` | 2 |
| `F1-BE-04` | RequestWorkflow: bảng chuyển trạng thái + kiểm tra hợp lệ | `RequestWorkflow` (xem BUSINESS_WORKFLOWS A) | M | Bảo | F1-BE-03 | Chuyển trạng thái sai trả 409; có test cho mọi cặp hợp lệ/không hợp lệ | 2 |
| `F1-BE-05` | Yêu cầu: tạo/sửa/list/detail, mã `REQ-năm-số`, lọc theo vai trò | `TransportationRequestController` GET/POST/PUT | L | Bảo | F1-BE-04, F1-BE-02 | Chỉ DRAFT/INFORMATION_REQUIRED được sửa; mỗi vai trò thấy đúng danh sách | 2 |
| `F1-BE-06` | Yêu cầu (khách): submit, cancel | `POST /{id}/submit`, `/cancel` | S | Bảo | F1-BE-05 | Submit kiểm tra đủ dữ liệu; huỷ ghi lịch sử | 2 |
| `F1-BE-07` | Yêu cầu (nội bộ): start-review, request-information, reject, complete-document-review, complete-compliance, approve | `POST /{id}/…` các bước thẩm định | L | Bảo | F1-BE-05 | Từ chối/yêu cầu bổ sung bắt buộc có lý do; phân quyền đúng vai trò | 2 |
| `F1-BE-08` | Lưu trữ/xoá yêu cầu đã kết thúc (`archive-finished`, cờ `archived`) | V3, `POST /archive-finished`, `DELETE /{id}` | S | Bảo | F1-BE-05 | Yêu cầu đã lưu trữ không hiện trong danh sách làm việc | 2 |
| `F1-BE-09` | Test workflow và luồng yêu cầu | `RequestFlowIntegrationTest`, `RequestWorkflowTest` | M | Bảo | F1-BE-07 | Test xanh toàn bộ luồng A | 2 |

**Frontend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F1-FE-01` | Danh sách ngựa + tìm kiếm/lọc | `features/horses/HorseListPage` | M | Long | F1-BE-02, F0-FE-04 | Phân trang, lọc, trạng thái rỗng/lỗi/đang tải | 2 |
| `F1-FE-02` | Form tạo/sửa ngựa (validation) | `HorseForm` | M | Long | F1-FE-01 | Báo lỗi theo trường; lưu thành công làm mới danh sách | 2 |
| `F1-FE-03` | Chi tiết ngựa (thông tin, tài liệu, lịch sử sức khoẻ) | `HorseDetailPage` | M | Long | F1-FE-01 | Tab tài liệu/sức khoẻ có chỗ gắn cho F2/F6 | 2 |
| `F1-FE-04` | Danh sách yêu cầu (lọc trạng thái, theo vai trò) | `RequestListPage` | M | Long | F1-BE-05, F0-FE-04 | Huy hiệu trạng thái đúng nhãn tiếng Việt | 2 |
| `F1-FE-05` | Wizard tạo yêu cầu nhiều bước (ngựa, tuyến, ngày, chuồng) | `RequestWizard` | L | Long | F1-FE-02, F1-FE-04 | Lưu nháp; kiểm tra từng bước; submit thành công | 2 |
| `F1-FE-06` | Chi tiết yêu cầu: dòng thời gian trạng thái + nút hành động theo vai trò | `RequestDetailPage`, `requestStages.ts` | L | Long | F1-BE-07, F1-FE-04 | Nút hành động chỉ hiện đúng vai trò/trạng thái | 2 |
| `F1-FE-07` | Hộp thoại duyệt / từ chối / yêu cầu bổ sung (lý do bắt buộc) | `RequestDetailPage` (dialog) | M | Long | F1-FE-06 | Không cho gửi khi thiếu lý do | 2 |
| `F1-FE-08` | Test trang ngựa và yêu cầu | `test/pages.test.tsx` | M | Long | F1-FE-05, F1-FE-06 | `npm test` xanh | 2 |

### F2 — Tài liệu & Tuân thủ
Khách tải tài liệu của ngựa; chuyên viên rà soát, duyệt và kiểm tra danh mục tuân thủ theo tuyến/quốc gia.

**Backend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F2-BE-01` | Migration + entity tài liệu, loại tài liệu, tệp đính kèm | `document/entity` | M | Đại | F1-BE-03 | Lưu hạn dùng, trạng thái duyệt, liên kết ngựa/yêu cầu | 2 |
| `F2-BE-02` | FileStorageService: lưu tệp, giới hạn loại/dung lượng, chống path traversal, tải tệp | `FileStorageService`, `app.storage` | M | Đại | F0-BE-03 | Từ chối tệp sai loại/quá lớn; không đọc được tệp ngoài thư mục upload | 2 |
| `F2-BE-03` | API tài liệu: upload (chỉ CUSTOMER), list/filter, get, tải tệp | `DocumentController` | M | Đại | F2-BE-01, F2-BE-02 | Vai trò khác khách upload → 403; khách chỉ thấy tài liệu của mình | 2 |
| `F2-BE-04` | Duyệt/từ chối tài liệu (lý do bắt buộc) + lịch sử | `POST /api/documents/{id}/review` | M | Đại | F2-BE-03 | Từ chối thiếu lý do → 400; ghi người duyệt/thời gian | 2 |
| `F2-BE-05` | Tài liệu sắp hết hạn + tác vụ định kỳ `mark-expired` | `GET /expiring`, `POST /mark-expired` | M | Đại | F2-BE-03 | Tài liệu quá hạn tự chuyển EXPIRED; có test thời gian với AppClock | 2 |
| `F2-BE-06` | Tài liệu theo yêu cầu / theo ngựa | `GET /transportation-requests/{id}/documents`, `/horses/{id}/documents` | S | Đại | F2-BE-03, F1-BE-05 | Kiểm tra quyền truy cập theo chủ sở hữu | 2 |
| `F2-BE-07` | Attachment dùng chung (sự cố, khiếu nại) | `AttachmentController` (3 endpoint) | S | Đại | F2-BE-02 | Dùng được cho nhiều loại đối tượng (`AttachmentRefType`) | 2 |
| `F2-BE-08` | Migration + entity yêu cầu tuân thủ, checklist, mục checklist | `compliance/entity` | M | Đại | F1-BE-03 | Dữ liệu demo yêu cầu tuân thủ theo quốc gia | 2 |
| `F2-BE-09` | API yêu cầu tuân thủ: list/create/update | `GET/POST/PUT /api/compliance/requirements` | S | Đại | F2-BE-08 | Chỉ vai trò thẩm định được sửa | 2 |
| `F2-BE-10` | Checklist: generate theo tuyến, cập nhật mục, notify-missing, open-items | `/checklists/*`, `/open-items` | L | Đại | F2-BE-09, F2-BE-04 | Sinh đúng mục theo quốc gia đi/đến; thiếu mục → gửi thông báo cho khách | 2 |
| `F2-BE-11` | Test tài liệu & tuân thủ | `DocumentServiceTest`, `ComplianceServiceTest` | M | Đại | F2-BE-10 | Test xanh; phủ quyền upload/duyệt | 2 |

**Frontend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F2-FE-01` | Bảng tài liệu + danh sách có lọc | `DocumentsTable`, `DocumentListPage` | M | Đạt | F2-BE-03, F0-FE-04 | Lọc theo trạng thái/loại/hạn dùng | 2 |
| `F2-FE-02` | Modal tải lên tài liệu (chỉ khách) + kiểm tra tệp | `UploadDocumentModal` | M | Đạt | F2-FE-01 | Chặn sai loại/dung lượng trước khi gửi; nút ẩn với vai trò khác | 2 |
| `F2-FE-03` | Chi tiết tài liệu: xem tệp, duyệt/từ chối | `DocumentDetailPage` | M | Đạt | F2-BE-04, F2-FE-01 | Từ chối bắt buộc lý do; xem được PDF/ảnh | 2 |
| `F2-FE-04` | Thành phần Attachments dùng chung | `features/common/Attachments.tsx` | S | Đạt | F2-BE-07 | Dùng được cho sự cố và khiếu nại | 2 |
| `F2-FE-05` | Trang yêu cầu tuân thủ (xem/tạo/sửa) | `RequirementsPage` | M | Đạt | F2-BE-09, F0-FE-04 | CRUD hoạt động theo quyền | 2 |
| `F2-FE-06` | Checklist tuân thủ của yêu cầu | `ChecklistPanel`, `ChecklistPage` | M | Đạt | F2-BE-10, F1-FE-06 | Tick mục, gửi nhắc thiếu tài liệu | 2 |
| `F2-FE-07` | Trang tài liệu còn thiếu | `MissingDocumentsPage` | S | Đạt | F2-BE-10 | Liệt kê mục còn mở theo yêu cầu | 2 |
| `F2-FE-08` | Test tài liệu & tuân thủ | `test/pages.test.tsx` | S | Đạt | F2-FE-03, F2-FE-06 | `npm test` xanh | 2 |

### F3 — Báo giá & Thanh toán
Lập báo giá từ bảng giá (tổng tiền do backend tính), khách chấp nhận, sinh hóa đơn và thanh toán mô phỏng.

**Backend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F3-BE-01` | Migration + entity bảng giá, hạng mục chi phí, báo giá, dòng báo giá | `quotation/entity` | M | Đại | F1-BE-03 | Tiền dùng DECIMAL; có `version_no`, trạng thái | 3 |
| `F3-BE-02` | Bảng giá + QuoteCalculator (tính tổng ở backend, làm tròn theo Money) | `PricingRate`, `QuoteCalculator`, `GET /api/pricing-rates` | L | Đại | F3-BE-01 | Frontend không tự tính tổng; test số tiền biên | 3 |
| `F3-BE-03` | EstimateService: ước tính khoảng cách/số ngày/chi phí theo tuyến | `EstimateService`, `DistanceEstimator` | M | Bảo | F3-BE-02 | Ước tính ổn định và có test với tuyến quốc tế/nội địa | 3 |
| `F3-BE-04` | Báo giá: tạo/sửa/list/detail + phiên bản (bản cũ → SUPERSEDED) | `QuoteController`, `QuoteService` | L | Đại | F3-BE-02 | Gửi bản mới làm bản cũ thành SUPERSEDED | 3 |
| `F3-BE-05` | Báo giá: send/accept/reject, hiệu lực 14 ngày, chuyển trạng thái yêu cầu | `POST /api/quotes/{id}/send|accept|reject` | M | Đại | F3-BE-04, F1-BE-04 | Báo giá hết hạn không chấp nhận được | 3 |
| `F3-BE-06` | Migration + entity hóa đơn, thanh toán | `payment/entity` | M | Đại | F3-BE-01 | Có hạn thanh toán, số tiền cọc | 3 |
| `F3-BE-07` | Hóa đơn tự sinh khi chấp nhận (cọc 50%, hạn 7 ngày) + API hóa đơn | `InvoiceService`, `/api/invoices` | M | Đại | F3-BE-05, F3-BE-06 | Chấp nhận báo giá tạo đúng 1 hóa đơn | 3 |
| `F3-BE-08` | Thanh toán mô phỏng (thẻ kết thúc `0002` thất bại), cập nhật trạng thái, → READY_FOR_PLANNING | `PaymentService`, `POST /api/payments/simulate` | L | Đại | F3-BE-07 | Thanh toán ≥ tiền cọc chuyển yêu cầu sang READY_FOR_PLANNING; không xử lý thẻ thật | 3 |
| `F3-BE-09` | Test báo giá, tính tiền, thanh toán | `QuoteCalculatorTest`, `PaymentServiceTest` | M | Đại | F3-BE-08 | Test xanh | 3 |

**Frontend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F3-FE-01` | Trang bảng giá | `PricingPage` | M | Đạt | F3-BE-02, F0-FE-04 | Hiển thị và (nếu có quyền) sửa bảng giá | 3 |
| `F3-FE-02` | QuoteBuilder: thêm dòng/phụ phí, hiển thị tổng từ backend | `QuoteBuilder` | L | Đạt | F3-BE-04, F3-FE-04 | Không tự tính tổng; lưu nháp và gửi | 3 |
| `F3-FE-03` | Danh sách & chi tiết báo giá, gửi/chấp nhận/từ chối | `QuoteListPage`, `QuoteDetailPage` | M | Đạt | F3-BE-05, F1-FE-06 | Nút theo vai trò và trạng thái | 3 |
| `F3-FE-04` | Component CostTable | `components/CostTable.tsx` | S | Đạt | F0-FE-02 | Hiển thị dòng chi phí, tổng, tiền tệ đúng định dạng | 3 |
| `F3-FE-05` | Danh sách & chi tiết hóa đơn | `InvoiceListPage`, `InvoiceDetailPage` | M | Đạt | F3-BE-07 | Hiện cọc/đã trả/còn lại | 3 |
| `F3-FE-06` | Thanh toán + mã QR dẫn tới trang `/pay` thanh toán giả (không có thông tin ngân hàng thật) | `PaymentsPage`, `QrPaymentPanel`, `QrPayPage` | L | Đạt | F3-BE-08, F3-FE-05 | Trang giả không chứa tài khoản/chủ thẻ thật; thất bại với thẻ 0002 | 3 |
| `F3-FE-07` | Test QR, thanh toán, báo giá | `test/QrPayment.test.tsx`, `pages.test.tsx` | M | Đạt | F3-FE-06 | `npm test` xanh | 3 |

### F4 — Đội xe, Nhân sự & Tuyến đường
Quản lý phương tiện, tài xế/áp tải/trưởng nhóm và tuyến đường với các điểm dừng.

**Backend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F4-BE-01` | Migration + entity phương tiện (loại, sức chứa, tiện ích, bảo dưỡng) | `fleet/entity` | M | Duy | F0-BE-05 | Có ngày bảo dưỡng gần nhất/tiếp theo | 2 |
| `F4-BE-02` | API phương tiện: list, `/available`, get, create, update, đổi trạng thái, xoá | `VehicleController` (7 endpoint) | M | Duy | F4-BE-01 | Xe đang dùng/đang bảo dưỡng không nằm trong `/available` | 2 |
| `F4-BE-03` | Migration + entity hồ sơ nhân sự (tài xế, áp tải, trưởng nhóm) | `user/entity/EmployeeProfile`, `StaffRole` | M | Duy | F0-BE-05 | Có trạng thái làm việc, cờ lưu trữ | 2 |
| `F4-BE-04` | API nhân sự: list, `/available` theo khoảng ngày, create, đổi trạng thái, xoá | `EmployeeController` (6 endpoint) | L | Duy | F4-BE-03 | `/available` loại người trùng lịch chuyến | 2 |
| `F4-BE-05` | Migration + entity tuyến, điểm dừng (biên giới/hải quan) | `route/entity` | M | Duy | F0-BE-02 | Điểm dừng có thứ tự, loại điểm dừng | 2 |
| `F4-BE-06` | API tuyến: list/get/create/update/delete + thêm/sửa/xoá điểm dừng | `RouteController` (8 endpoint) | L | Duy | F4-BE-05 | Sắp xếp lại thứ tự điểm dừng nhất quán | 2 |
| `F4-BE-07` | Test đội xe, nhân sự, tuyến | `VehicleServiceTest`, `RouteServiceTest` | M | Duy | F4-BE-02, F4-BE-04, F4-BE-06 | Test xanh | 2 |

**Frontend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F4-FE-01` | Trang đội xe: bảng, bộ lọc, drawer chi tiết, form thêm/sửa (có cột Bảo dưỡng gần nhất) | `FleetPage` | L | Long | F4-BE-02, F0-FE-04 | Chỉ Điều phối viên được sửa; hiện cảnh báo đến hạn bảo dưỡng | 2 |
| `F4-FE-02` | Trang nhân sự (tài xế/áp tải/trưởng nhóm) | `StaffPage` | M | Long | F4-BE-04 | Lọc theo vai trò nhân sự, đổi trạng thái | 2 |
| `F4-FE-03` | Danh sách tuyến | `RouteListPage` | S | Đạt | F4-BE-06 | Tìm kiếm, lọc theo quốc gia | 2 |
| `F4-FE-04` | Form tuyến + quản lý điểm dừng | `RouteFormPage` | L | Đạt | F4-BE-06, F4-FE-03 | Thêm/sửa/xoá điểm dừng, validate bắt buộc | 2 |
| `F4-FE-05` | Chi tiết tuyến + bản đồ | `RouteDetailPage`, `RouteMap` | M | Đạt | F4-FE-03 | Hiển thị điểm dừng trên bản đồ | 2 |
| `F4-FE-06` | Test đội xe, tuyến | `test/routeEstimate.test.ts`, `pages.test.tsx` | S | Long | F4-FE-01, F4-FE-04 | `npm test` xanh | 2 |

### F5 — Lập chuyến, Theo dõi & Bàn giao
Điều phối lập chuyến (gán xe, nhân sự), thực hiện và theo dõi hành trình, biên bản bàn giao.

**Backend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F5-BE-01` | Migration + entity chuyến, phân công nhân sự, lịch sử trạng thái | `trip/entity` | M | Duy | F4-BE-02, F4-BE-04, F4-BE-06, F1-BE-05 | Mã `TRIP-…`; liên kết yêu cầu | 3 |
| `F5-BE-02` | TripStateMachine + TripStatusService | `TripStateMachine` (xem BUSINESS_WORKFLOWS E) | M | Duy | F5-BE-01 | Chuyển trạng thái sai trả 409; test mọi cặp | 3 |
| `F5-BE-03` | Chuyến: tạo/sửa/list/detail, yêu cầu → TRIP_PLANNED | `TripController` GET/POST/PUT | L | Duy | F5-BE-02 | Tạo chuyến cập nhật trạng thái yêu cầu | 3 |
| `F5-BE-04` | Gán xe: kiểm tra sức chứa/loại chuồng và xung đột lịch | `POST /api/trips/{id}/assign-vehicle` | M | Duy | F5-BE-03 | Trùng lịch/thiếu sức chứa bị từ chối | 3 |
| `F5-BE-05` | Gán/bỏ gán nhân sự, kiểm tra xung đột lịch | `assign-staff`, `DELETE /{id}/staff/{staffId}` | M | Duy | F5-BE-03 | Một người không bị gán hai chuyến trùng lịch | 3 |
| `F5-BE-06` | Huỷ/bắt đầu/đổi trạng thái chuyến, lưu trữ, xoá | `/cancel`, `/start`, `PATCH /status`, `archive-finished` | M | Duy | F5-BE-04, F5-BE-05 | Huỷ chuyến đưa yêu cầu về READY_FOR_PLANNING | 3 |
| `F5-BE-07` | Theo dõi: checkpoint, tracking, timeline | `tracking/*`, `POST /{id}/checkpoints`, `GET /tracking`, `/timeline` | M | Duy | F5-BE-03 | Checkpoint theo thứ tự thời gian; timeline gộp mọi sự kiện | 3 |
| `F5-BE-08` | Bàn giao: migration/entity + tạo/sửa/xác nhận/danh sách theo chuyến | `HandoverController` (6 endpoint) | L | Duy | F5-BE-06 | Chỉ bên liên quan xác nhận; gửi thông báo cho khách khi có bàn giao | 3 |
| `F5-BE-09` | Test chuyến, xung đột lịch, bàn giao | `TripServiceTest`, `TripStateMachineTest` | M | Duy | F5-BE-06, F5-BE-08 | Test xanh | 3 |

**Frontend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F5-FE-01` | Danh sách chuyến (lọc, lưu trữ) | `TripListPage` | M | Long | F5-BE-03, F0-FE-04 | Ẩn chuyến đã lưu trữ khỏi bảng làm việc | 3 |
| `F5-FE-02` | Trang lập chuyến: chọn yêu cầu, gán tuyến/xe/nhân sự | `PlanningPage` | L | Long | F5-BE-04, F5-BE-05, F4-FE-03 | Chặn gán sai/trùng lịch, hiện lý do từ server | 3 |
| `F5-FE-03` | Bộ chọn nhân sự rảnh: nhóm theo tài xế/áp tải/trưởng nhóm, mỗi nhóm 5 người, nút xem thêm | `AvailableStaffPicker` | M | Long | F4-BE-04 | Hiện 5 người/nhóm, “Xem thêm n người rảnh” và “Thu gọn” hoạt động | 3 |
| `F5-FE-04` | Chi tiết chuyến + modal đổi trạng thái/checkpoint | `TripDetailPage`, `TripModals` | L | Long | F5-BE-06, F5-BE-07 | Nút trạng thái chỉ hiện bước hợp lệ | 3 |
| `F5-FE-05` | Bảng theo dõi + bản đồ thực tế | `TrackingPanel`, `RealMap` | M | Long | F5-BE-07 | Hiện vị trí và dòng thời gian | 3 |
| `F5-FE-06` | Test lập chuyến và chọn nhân sự | `test/availableStaff.test.tsx`, `pages.test.tsx` | M | Long | F5-FE-02, F5-FE-03 | `npm test` xanh | 3 |
| `F5-FE-07` | Danh sách biên bản bàn giao (huy hiệu số đơn chờ ở menu khách) | `HandoverListPage` | S | Long | F5-BE-08 | Menu khách hiện số đơn chờ bàn giao | 3 |
| `F5-FE-08` | Form tạo/sửa biên bản bàn giao | `HandoverFormModal` | M | Long | F5-FE-07 | Validate các trường bắt buộc | 3 |
| `F5-FE-09` | Chi tiết bàn giao + xác nhận | `HandoverDetailPage` | M | Long | F5-FE-07 | Xác nhận cập nhật trạng thái chuyến | 3 |

### F6 — Sức khoẻ, Sự cố & Bồi thường
Kiểm tra sức khoẻ ngựa trước/sau vận chuyển, báo cáo sự cố và xử lý khiếu nại bồi thường.

**Backend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F6-BE-01` | Migration + entity sức khoẻ (kiểm tra trước, đến nơi, quan sát, thú y) | `health/entity` (10 entity) | L | Đại | F5-BE-01 | Enum mức độ căng thẳng/vận động khớp CHECK ở DB | 4 |
| `F6-BE-02` | API kiểm tra trước vận chuyển và khi đến nơi | `POST /api/health-checks/pre-transport|arrival` | M | Đại | F6-BE-01 | Không cho xuất phát nếu kiểm tra trước không đạt | 4 |
| `F6-BE-03` | Quan sát sức khoẻ trên chuyến + lịch sử sức khoẻ ngựa | `/api/health-observations`, `/horses/{id}/health-history` | M | Đại | F6-BE-01 | Lịch sử xếp theo thời gian | 4 |
| `F6-BE-04` | Tư vấn thú y + báo cáo | `/api/veterinary-consultations*` | M | Đại | F6-BE-01 | Chỉ vai trò được phép tạo báo cáo | 4 |
| `F6-BE-05` | Test sức khoẻ | `HealthServiceTest` | S | Đại | F6-BE-02, F6-BE-03, F6-BE-04 | Test xanh | 4 |
| `F6-BE-06` | Migration + entity sự cố (loại, mức độ, hành động, quyết định vận hành) | `incident/entity` (7 entity) | M | Bảo | F5-BE-01 | Có mức độ nghiêm trọng, trạng thái | 3 |
| `F6-BE-07` | API sự cố: báo cáo, list/detail, hành động, đổi trạng thái | `IncidentController` (5 endpoint) | L | Bảo | F6-BE-06, F2-BE-07 | Sự cố nghiêm trọng thông báo cho quản lý | 3 |
| `F6-BE-08` | Migration + entity khiếu nại (9 entity: bằng chứng, giải quyết…) | `claim/entity` | M | Bảo | F5-BE-01 | Ràng buộc trạng thái ở DB | 3 |
| `F6-BE-09` | Khiếu nại: tạo + bằng chứng (upload/tải) | `ClaimController` POST/GET, `/evidence` | M | Bảo | F6-BE-08, F2-BE-02 | Khách chỉ khiếu nại chuyến của mình | 3 |
| `F6-BE-10` | Khiếu nại: review, approve, reject, settlement, close | `/review|approve|reject|settlement|close` | L | Bảo | F6-BE-09 | Từ chối cần lý do; đóng chỉ sau khi tất toán | 3 |
| `F6-BE-11` | Test sự cố & khiếu nại | `IncidentServiceTest`, `ClaimServiceTest` | M | Bảo | F6-BE-07, F6-BE-10 | Test xanh | 3 |

**Frontend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F6-FE-01` | Biểu mẫu sức khoẻ: kiểm tra trước/đến nơi, quan sát, tư vấn thú y | `health-observations/HealthForms` | L | Đạt | F6-BE-02, F6-BE-03, F5-FE-04 | Validate mức độ/giá trị bắt buộc | 4 |
| `F6-FE-02` | Danh sách sự cố | `IncidentListPage` | M | Đạt | F6-BE-07 | Lọc theo mức độ/trạng thái | 4 |
| `F6-FE-03` | Báo cáo sự cố + chi tiết (hành động, đính kèm, đổi trạng thái) | `IncidentReportModal`, `IncidentDetailPage` | L | Đạt | F6-BE-07, F2-FE-04 | Ghi nhận hành động theo thứ tự thời gian | 4 |
| `F6-FE-04` | Danh sách + tạo khiếu nại | `ClaimListPage`, `ClaimCreatePage` | M | Đạt | F6-BE-09 | Chọn chuyến, đính kèm bằng chứng | 4 |
| `F6-FE-05` | Chi tiết khiếu nại (bằng chứng, duyệt, tất toán, đóng) | `ClaimDetailPage` | L | Đạt | F6-BE-10, F6-FE-04 | Nút theo trạng thái/vai trò | 4 |
| `F6-FE-06` | Test sức khoẻ, sự cố, khiếu nại | `test/pages.test.tsx` | M | Đạt | F6-FE-01, F6-FE-03, F6-FE-05 | `npm test` xanh | 4 |

### F7 — Thông báo, Dashboard, Báo cáo & Dữ liệu demo
Thông báo trong ứng dụng, dashboard theo vai trò, báo cáo KPI, dữ liệu demo và rà soát phân quyền cuối.

**Backend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F7-BE-01` | Notification: entity, service, API (list, chưa đọc, đánh dấu đã đọc, xoá) | `notification/*` (6 endpoint) | M | Bảo | F0-BE-04 | Thông báo chỉ người nhận đọc được | 4 |
| `F7-BE-02` | Gắn thông báo vào các sự kiện nghiệp vụ (duyệt, báo giá, bàn giao, sự cố…) | `NotificationService.notify(...)` gọi từ các service | M | Bảo | F7-BE-01, F5-BE-08, F6-BE-07 | Mỗi sự kiện chính có thông báo đúng người nhận | 4 |
| `F7-BE-03` | Dashboard theo vai trò (thẻ số liệu + biểu đồ) | `DashboardService`, `GET /api/dashboard` | L | Duy | F7-BE-02 | Số liệu đúng theo vai trò (gồm số đơn chờ bàn giao cho khách) | 5 |
| `F7-BE-04` | Báo cáo: doanh thu, vận chuyển, sự cố, khiếu nại, KPI | `ReportController` (5 endpoint) | L | Duy | F3-BE-08, F5-BE-06, F6-BE-07, F6-BE-10 | Lọc theo khoảng thời gian; có test với dữ liệu mẫu | 4 |
| `F7-BE-05` | Seeder dữ liệu demo cho profile dev (đi qua các service nghiệp vụ) | `config/seed/*` | L | Duy | F7-BE-04 | Chỉ chạy khi bảng `app_user` trống; tài khoản demo mật khẩu `12345` | 5 |
| `F7-BE-06` | Rà soát phân quyền toàn hệ thống (`@PreAuthorize`) và test truy cập | `AccessControlIntegrationTest` | M | Duy | F7-BE-05 | Mỗi endpoint khớp bảng quyền ở `routes/access.ts` | 5 |

**Frontend**

| Mã | Công việc | Tham chiếu repo gốc | Cỡ | Người làm | Phụ thuộc | Tiêu chí hoàn thành | GĐ |
|---|---|---|---|---|---|---|---|
| `F7-FE-01` | Dashboard theo vai trò (thẻ + biểu đồ) | `DashboardPage` | L | Long | F7-BE-03 | Mỗi vai trò thấy đúng thẻ; thẻ có liên kết tới trang liên quan | 5 |
| `F7-FE-02` | Trang thông báo + chuông + huy hiệu số đếm ở menu | `NotificationsPage`, `AppLayout` | M | Long | F7-BE-01 | Đánh dấu đã đọc/xoá; số đếm cập nhật | 4 |
| `F7-FE-03` | Trang báo cáo (biểu đồ recharts, lọc thời gian) | `ReportsPage` | L | Đạt | F7-BE-04 | Biểu đồ đúng dữ liệu, có trạng thái rỗng | 4 |
| `F7-FE-04` | Rà soát giao diện toàn hệ thống (responsive, trạng thái lỗi/rỗng, màu) | toàn bộ `features/*` | M | Đạt | F7-FE-01, F7-FE-03 | Không còn lỗi hiển thị ở 5 vai trò | 5 |

## 6. Task chung cả nhóm
| Mã | Công việc | Người làm | Cỡ | Tiêu chí hoàn thành |
|---|---|---|---|---|
| `TEAM-01` | Thống nhất hợp đồng API (`API_CONTRACT.md`) trước khi bắt đầu mỗi tính năng | Cả nhóm | S | Chủ BE công bố endpoint + DTO; chủ FE xác nhận trước khi code |
| `TEAM-02` | Kiểm thử tích hợp toàn luồng A–H trên database dùng chung cấu hình dev | Cả nhóm | L | Đi hết luồng: khách tạo yêu cầu → duyệt → báo giá → thanh toán → lập chuyến → bàn giao → hoàn tất |
| `TEAM-03` | Cập nhật tài liệu cuối (README, docs, hướng dẫn chạy) và chuẩn bị demo | Cả nhóm | M | Người mới clone về chạy được theo `docs/DEV_SETUP.md` |

## 7. Quy tắc phối hợp FE ↔ BE
1. BE chốt hợp đồng API cho chức năng **trước** khi FE bắt đầu; mọi thay đổi sau đó báo trong nhóm và cập nhật `API_CONTRACT.md` cùng kiểu TypeScript (`types/api.ts`) trong cùng Pull Request.
2. Task FE chỉ coi là xong khi gọi được API thật (hoặc dữ liệu mẫu khớp hợp đồng) và có test; task BE chỉ coi là xong khi có test và Swagger mô tả đúng.
3. Tiền, trạng thái, quyền: backend là nguồn đúng (tổng báo giá do backend tính; trạng thái yêu cầu/chuyến chỉ đổi qua `RequestWorkflow`/`TripStateMachine`; quyền khớp `routes/access.ts`).
4. Task chéo người (FE phụ thuộc BE của người khác) ghi rõ ở cột Phụ thuộc; người bị phụ thuộc ưu tiên xong phần API trước phần test.
5. Pull Request: ít nhất 1 người cùng nhóm duyệt; thay đổi chạm `common/*`, `security/*`, `components/*`, `routes/access.ts` cần cả hai nhóm xem (xem `TEAM_MODULES.md`).
