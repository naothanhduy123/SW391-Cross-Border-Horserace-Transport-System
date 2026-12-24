# Phase 2 — Pricing integration (work in progress)

Ngày kiểm tra: 24/12/2026. Các thay đổi ở workspace local, chưa deploy, chưa chạy migration lên SQL Server.

## Kiến trúc và luồng

- Báo giá đang tồn tại: manager tạo FINAL/DRAFT qua `POST /api/quotes`; chỉnh danh sách dòng qua `PUT /api/quotes/{id}`; `QuoteService.update` tính lại tiền trên backend. Chỉ manager có quyền sửa và việc gửi yêu cầu mọi dòng đã xác nhận.
- Bộ tính chặng `JourneyCostCalculator` được tái sử dụng qua `POST /api/quotes/journey-estimate`; manager, specialist, coordinator được gọi; customer bị từ chối. Đây là phép tính tạm, không lưu vào DB.
- Form `QuoteBuilder` cho nhập từng chặng và gọi API trên. Nút nhập kết quả thay thế các dòng có source `CONFIG:JOURNEY_LEG` trong state của bản nháp, giữ các dòng khác. Mỗi dòng mới chưa được xác nhận; chỉ khi nhấn Lưu mới gọi API cập nhật nháp. Không tự gửi hoặc xác nhận giá.
- Giá nhập trong form theo currency của quote. Source CONFIG chỉ phản ánh người vận hành nhập/cấu hình; không chứng minh là giá thực tế. Khoảng cách và giá nhập ở màn hình này không được xác minh độc lập.
- Bảng giá cũ là CONFIG nếu do quản trị viên cấu hình; `DistanceEstimator` còn km DEMO/fallback và `EstimateService` còn giả định, không phải giá thị trường xác nhận. Phí cơ bản, ngựa, phương tiện và phụ phí vẫn được nhập bằng các dòng khác của quote, không tự động tính từ dữ liệu booking.

## Công thức

Mỗi chặng: `round(km × đơn giá/km, 2) + phí nghỉ + phí cửa khẩu`; tổng là tổng các chặng. Lượt về chỉ tính nếu người dùng nhập riêng các chặng về; không suy diễn từ loại di chuyển. Dòng khoảng cách, nghỉ và cửa khẩu được tách thành các dòng quote, sau đó backend tính lại tổng qua `QuoteCalculator`. Giới hạn mới: 1–20 chặng, khoảng cách >0 đến 100000 km, số liệu không âm, tối đa 2 chữ số thập phân. Nguồn dữ liệu thực tế và tiền tệ phải được nhân viên xác nhận trước khi gửi.

## File phase 2

- `frontend/src/features/quotations/QuoteBuilder.tsx`, `journeyQuoteRows.ts`, `frontend/src/api/endpoints.ts`.
- `backend/src/main/java/com/example/racetransport/quotation/service/JourneyCostCalculator.java`.
- `frontend/src/test/journeyQuoteRows.test.ts`, backend `JourneyCostCalculatorTest.java` và `JourneyEstimateIntegrationTest.java`.
- Tái sử dụng `JourneyEstimateController`, `QuoteController`, `QuoteService`, `QuoteCalculator` và luồng routing có sẵn. Không thêm migration phase này.

## Kết quả kiểm thử thực tế

| Kiểm tra | Kết quả |
| --- | --- |
| Frontend toàn bộ `npm test -- --maxWorkers=2` | PASS 98/98; bao gồm test mapping lượt đi/về và thay lại dòng chặng không cộng trùng. |
| Frontend `npm run build` | PASS. |
| Backend full suite trên H2 | PASS 150/150 trước khi thêm integration test mới. |
| Backend `JourneyEstimateIntegrationTest,JourneyCostCalculatorTest` | PASS 4/4 trên H2/MockMvc: hai chiều tổng 635, role customer bị 403, km âm bị 400, đầu vào thiếu/không hợp lệ. |
| SQL Server, migration và E2E browser → DB | NOT RUN. |

Ví dụ test: A→B 100 km × 2 + 15 nghỉ + 30 cửa khẩu = 245; B→A 120 km × 3 + 10 nghỉ + 20 cửa khẩu = 390; tổng 635. Các số này là dữ liệu test, không phải bảng giá thực.

## Giới hạn chưa hoàn thành

Chưa có liên kết route/vehicle/horse và version điểm dừng trong quote, nên thay đổi điểm nhận, điểm dừng, số ngựa, xe hoặc chiều chưa tự động làm mới hay vô hiệu hóa draft. Chưa hỗ trợ tự tính giá theo xe/số ngựa, chi phí cơ bản hoặc phí dịch vụ từ dữ liệu đã duyệt; cần nhập các dòng hiện có bằng tay. Chưa có API lưu cấu trúc chặng, kiểm tra nối tiếp/tiền tệ theo chặng hoặc đồng bộ OSRM vào form nháp. Chưa có test UI → API → lưu quote và chưa thử SQL Server. Không coi phase 2 hoàn tất; cần thiết kế dữ liệu/phân quyền và test các kịch bản này trước khi dùng báo giá thật.
