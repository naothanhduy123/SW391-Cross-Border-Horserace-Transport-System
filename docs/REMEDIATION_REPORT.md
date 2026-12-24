# Remediation report — Horse Transportation

Ngày 24/12/2026. Phạm vi: workspace local `delivery-repo`, nhánh `fe/ho-thanh-dat-horse-transport`. Các thay đổi trước đó chưa commit được giữ nguyên. Không deploy, không thực hiện giao dịch tài chính hoặc migration SQL Server trong lượt này.

## Phase 1 — Frontend: hoàn thành trong phạm vi unit/component tests

**Trước:** bốn test ở planning, dashboard/thông báo và bàn giao thất bại; full suite bị treo. Sau khi khắc phục treo, một test form ngựa lộ ra lỗi/giả định cũ.

**Nguyên nhân và sửa:**

- `AvailableStaffPicker.tsx`, `components/Form.tsx`: select phân công thiếu accessible name; thêm `ariaLabel`.
- `PlanningPage.tsx`: khi API tạo chuyến trả 409, danh sách xe/nhân sự không tải lại; nay reload cả hai và không điều hướng khi lỗi.
- `DashboardPage.tsx`: thẻ tài xế `assigned` không có liên kết nếu backend không trả `link`; bổ sung fallback `/trips`.
- `AppLayout.tsx`: badge menu thông báo không lấy unread count; nay gọi API và cập nhật khi có sự kiện refresh.
- `HandoverDetailPage.tsx`: sau confirm/dispute bỏ qua phản hồi và reload có thể hiển thị dữ liệu cũ; nay dùng response để cập nhật state và refresh counters.
- `useAction.ts`, `HorseForm.tsx`: object lỗi rỗng mới ở mỗi render gây vòng lặp state trong form ngựa và treo runner. Dùng object ổn định, xóa lỗi trường khi sửa và bắt lỗi lưu để giữ form. `HorseForm.test.tsx` được cập nhật để nhập chiều cao/cân nặng bắt buộc và kiểm tra đích điều hướng hiện tại.

**Sau:** 4/4 test ban đầu pass; `npm test -- --maxWorkers=2` hoàn tất, 96/96 pass; `npm run build` pass. Các test dùng jsdom/mock; chưa xác minh browser thật và API/SQL Server.

## Phase 2 — Pricing: chưa hoàn thành

Đã truy vết: `JourneyCostCalculator` và API ước tính chưa liên kết `QuoteService.update`/draft quote; thay đổi điểm dừng chưa tự đồng bộ chi phí đã lưu, thiếu tiền tệ và nguồn giá rõ ràng. Chưa sửa/tích hợp trong lượt này; cần thiết kế mô hình chặng/báo giá và kiểm thử đồng thời tránh ghi đè các dòng hiện có.

## Phase 3 — Vehicle: chưa hoàn thành

`TripService.doAssignVehicle` chỉ kiểm tra số ngựa và lịch trùng; các trường tải trọng/kích thước mới chưa tham gia validation. Chưa thiết kế phân xe và chưa xác minh tiêu chuẩn an toàn. Không coi việc có số đo là chứng nhận an toàn.

## Phase 4 — Banking: chưa hoàn thành

Claim settlement đang mô phỏng, chưa có tài khoản nhận bồi thường và kiểm soát dữ liệu nhạy cảm. Chưa thay đổi hoặc thực hiện giao dịch.

## Phase 5 — SQL Server: BLOCKED/chưa thực hiện

V6–V8 chưa được chạy trên SQL Server. Chưa xác minh một database kiểm thử riêng, backup hoặc khả năng rollback; không tác động database đang có. H2 không chứng minh migration T-SQL.

## Phase 6 — E2E: chưa thực hiện

Chưa chạy browser → frontend → backend → SQL Server hoặc xác nhận tuyến/giá/xe/bàn giao với dữ liệu thực. Các bước này còn phụ thuộc môi trường SQL Server kiểm thử riêng và các phase nghiệp vụ chưa hoàn thành.
