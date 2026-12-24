# Phase 2.2 — Pricing automation verification

Ngày kiểm tra: 2026-12-24. Trạng thái: **CHƯA HOÀN THÀNH**.

## Phạm vi và kết quả

- Tái sử dụng `JourneyCostCalculator` và API tính chặng hiện có. Khi chỉnh, thêm hoặc xóa chặng trong Quote Builder, kết quả tính đang hiển thị bị xóa; phản hồi tính giá bất đồng bộ của dữ liệu cũ bị bỏ qua. Nếu đã nhập các dòng tính chặng vào báo giá, giao diện chặn lưu sau khi chỉnh chặng cho đến khi tính lại và thay các dòng đó.
- Cơ chế Phase 2 thay các dòng có nguồn `CONFIG:JOURNEY_LEG`, giữ các dòng khác và tạo dòng mới chưa xác nhận. Việc tính hoặc nhập dòng không tự gửi báo giá hay xác nhận đơn hàng.
- Kiểm tra mới ở frontend xác nhận việc sửa chặng ngăn lưu dòng tính chặng cũ. Bảo vệ mới chỉ hoạt động trong phiên chỉnh sửa trên trình duyệt; đây không phải kiểm soát toàn vẹn ở backend.
- Chưa có tự động cập nhật khi điểm nhận/đi, điểm dừng, số ngựa, phương tiện, chiều đi, khoảng cách hoặc cấu hình giá thay đổi ngoài form tính chặng. Backend chưa lưu snapshot hoặc phiên bản các đầu vào bên cạnh báo giá để phát hiện dữ liệu hết hiệu lực, kể cả khi mở lại hoặc gửi báo giá qua API. Không được xem báo giá cũ là đã được xác thực tự động.
- Chưa tích hợp tự động chi phí cơ bản, phương tiện và số ngựa theo cấu hình hiện hành vào phép tính chặng. Đi và về cần được nhập thành các chặng riêng; chưa tự sinh và đồng bộ chặng về. Chi phí điểm dừng và phát sinh chỉ được phản ánh nếu người dùng nhập các khoản phù hợp, không tự truy xuất biểu phí chính thức.
- Chưa có xác nhận chất lượng nguồn giá chính thức hoặc cơ chế lịch sử phiên bản giá đầy đủ. Không thêm bảng giá thị trường hay dữ liệu giá giả trong lần sửa này.

## Công thức và nguồn dữ liệu

`distanceCost = round(distanceKm × pricePerKm, 2)`; `legTotal = round(distanceCost + restCost + borderCost, 2)`; `journeyTotal = sum(legTotal)`. Làm tròn HALF_UP, dùng BigDecimal ở backend. Khoảng cách, đơn giá/km, phí nghỉ và cửa khẩu là dữ liệu do người vận hành nhập trong form; nhãn nguồn dòng báo giá là CONFIG, không phải bằng chứng rằng dữ liệu là giá thị trường hoặc đã được xác nhận. Khoảng cách và chi phí cần được kiểm chứng độc lập. Các dòng thủ công khác nằm ngoài tổng tính chặng và được tính theo cơ chế báo giá hiện có.

API liên quan: `POST /api/quotes/journey-estimate` tính các chặng được cung cấp; `PUT /api/quotes/{id}` lưu báo giá. Kết quả tính không được tự lưu vào database; người dùng phải chọn thay dòng rồi lưu. Công thức không tự xác định chi phí chiều về hay số lượng xe.

## Thay đổi trong lần thực hiện này

- `frontend/src/features/quotations/QuoteBuilder.tsx`: vô hiệu kết quả cục bộ khi sửa chặng, bỏ qua phản hồi cũ và chặn lưu dòng chặng cũ trong phiên chỉnh sửa.
- `frontend/src/test/QuoteJourneyStale.test.tsx`: kiểm tra sửa chặng chặn lưu dòng được nhập trước đó.
- `docs/PHASE_2_2_PRICING_REPORT.md`: báo cáo này.

Các file và thay đổi khác trong working tree đã tồn tại từ các công việc trước; không coi toàn bộ diff của `QuoteBuilder.tsx` so với Git HEAD là thay đổi mới của Phase 2.2.

## Bằng chứng kiểm thử

| Kiểm tra | Kết quả |
| --- | --- |
| Frontend toàn bộ: `npm test -- --maxWorkers=2 --reporter=json` | PASS: 99/99, 0 fail; kết quả máy `D:/IRTMS-v3new/phase22-frontend.json` |
| Backend toàn bộ: Maven `test`, dùng Maven và cache local | PASS: 151 tests, 0 failures, 0 errors, 0 skipped; Surefire tại `backend/target/surefire-reports` |
| Frontend production build | PASS |
| Sửa chặng sau khi đã nhập dòng tự động trong cùng form | PASS, `QuoteJourneyStale.test.tsx` |
| Unit calculator và API integration hiện có | PASS trong toàn bộ backend suite; integration chạy môi trường test của dự án, không phải bằng chứng SQL Server thật |
| Đổi số ngựa, xe, chiều đi, cấu hình giá hoặc dữ liệu tuyến ngoài form; gửi qua API | Chưa có cơ chế vô hiệu toàn hệ thống; chưa đạt yêu cầu |
| Trình duyệt → backend → pricing → SQL Server → báo giá nháp | **BLOCKED / chưa thực hiện**: chưa xác nhận được database SQL Server kiểm thử độc lập và an toàn. Dịch vụ SQL Server và cổng 1433 có phản hồi không chứng minh được môi trường test, dữ liệu hay migration an toàn. Không thay đổi production database. |

Chưa có bằng chứng kiểm thử riêng đầy đủ cho toàn bộ 10 tình huống yêu cầu, đặc biệt là thay đổi cấu hình, thay đổi phương tiện/số ngựa và chạy lại qua SQL Server thực. Suite PASS không chứng minh các kịch bản đó đã được triển khai.

## Công việc còn lại

1. Thiết kế và lưu snapshot/version hoặc fingerprint các đầu vào giá, bảng giá và dữ liệu tuyến liên quan vào báo giá nháp; kiểm tra lại ở backend khi lưu, xác nhận và gửi, có migration được kiểm thử trên database riêng.
2. Kết nối dữ liệu yêu cầu, ngựa, phương tiện, tuyến và cấu hình giá có nguồn xác nhận; quy định cách xử lý thiếu giá và tính lại một chiều/khứ hồi. Tránh gắn nhãn CONFIG cho dữ liệu chỉ mới nhập tay nếu chưa xác nhận nguồn.
3. Bổ sung kiểm thử từng kịch bản thay đổi đầu vào, lỗi routing/API, lỗi khoảng cách, tính lặp không cộng trùng và bảo vệ các dòng thủ công qua API trực tiếp.
4. Chuẩn bị SQL Server test riêng với backup và migration phù hợp, rồi kiểm thử browser → API → database → báo giá; ghi bằng chứng thực tế trước khi kết luận hoàn thành.
