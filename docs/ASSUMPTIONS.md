# ASSUMPTIONS — Giả định và phạm vi

Những điều dưới đây là quyết định của dự án khi đề bài chưa nêu rõ. Đây là **dữ liệu/ cơ chế demo**, không dùng cho vận hành thật.

## Phạm vi và vai trò
1. Đúng 5 vai trò: CUSTOMER, MANAGER, SPECIALIST, COORDINATOR, DRIVER. Không có VETERINARIAN; tư vấn thú y là bản ghi "tư vấn thú y bên ngoài" do nhân viên nhập.
2. Đăng ký công khai chỉ tạo CUSTOMER. Tài khoản nhân viên do seed (dev) hoặc quản trị tạo trực tiếp.
3. Vai trò Driver gồm cả người hộ tống (escort); trong dữ liệu demo có tài khoản `driver@`, `driver2@`, `escort@`…

## Tiền và thanh toán
4. **Thanh toán chỉ là mô phỏng**; không có cổng thanh toán thật, không lưu số thẻ đầy đủ. Thẻ kết thúc `0002` luôn bị từ chối để demo; các thẻ khác thành công.
5. Tiền cọc 50%; báo giá hiệu lực 14 ngày; hoá đơn đến hạn sau 7 ngày. Đây là tham số demo.
6. Bảng giá (`pricing_rates`, 11 dòng) và loại chuồng (3 loại) là **số liệu minh hoạ**, không phải giá thị trường.
7. Đơn vị tiền tệ mặc định VND; số tiền dùng `DECIMAL`, tính ở backend. Không có thuế/ngoại tệ quy đổi.
8. Declared Horse Value chỉ là tham chiếu bảo hiểm/bồi thường; không quyết định giá vận chuyển và không tự điền số tiền claim. Claim mất toàn bộ bị giới hạn ≤ giá trị khai báo.

## Tuân thủ và hồ sơ
9. 30 yêu cầu tuân thủ (`compliance_requirements`) là **dữ liệu minh hoạ** theo tuyến/quốc gia, không thay thế quy định pháp lý hay tư vấn của cơ quan thú y/hải quan.
10. Việc "duyệt tài liệu" là kiểm tra thủ công của Specialist; hệ thống không xác thực chữ ký/giấy tờ với cơ quan ngoài.

## Vận hành chuyến
11. Không có GPS/telematics: vị trí do tài xế nhập thủ công tại checkpoint. Bản đồ là sơ đồ SVG minh hoạ, không phải bản đồ thật.
12. Không gửi email/SMS/push; thông báo chỉ hiển thị trong ứng dụng.
13. Sự cố HIGH/CRITICAL chặn chuyến cho đến khi Manager quyết định. Sự cố không tự tạo claim.
14. Mức nghiêm trọng của quan sát sức khoẻ do backend tính theo ngưỡng cấu hình trong mã (ngưỡng demo).
15. Mỗi ngựa trong chuyến có một biên bản bàn giao; chuyến DELIVERED khi tất cả được xác nhận.

## Kỹ thuật
16. Múi giờ mặc định `Asia/Ho_Chi_Minh` (`APP_TIME_ZONE`). Thời điểm là `LocalDateTime` theo múi giờ này và hiển thị nguyên giá trị.
17. Tệp tải lên lưu ở thư mục cục bộ `UPLOAD_DIR` (không dùng object storage); tối đa 10 MB; chỉ PDF/JPEG/PNG/WebP; kiểm tra magic bytes.
18. JWT lưu ở phía client (hết hạn mặc định 480 phút), không có refresh token/đăng xuất phía server.
19. CORS chỉ cho origin dev (`CORS_ALLOWED_ORIGINS`, mặc định `http://localhost:5173`).
20. Flyway là nguồn duy nhất tạo schema (`ddl-auto: none`). Dữ liệu seed demo chỉ chạy ở profile `dev`, mật khẩu `12345` (chỉ để demo; mật khẩu do người dùng tự đặt vẫn phải ≥ 8 ký tự, có chữ và số).
21. Ngôn ngữ giao diện: tiếng Việt; mã định danh/enum/API giữ tiếng Anh.
22. Phân trang 0-based; danh sách lớn dùng phân trang phía server.

## Ngoài phạm vi (không triển khai)
Cổng thanh toán thật, GPS thời gian thực, email/SMS, ký số, đa ngôn ngữ, đa tiền tệ, tích hợp hải quan/thú y, ứng dụng di động.
Các nút liên quan, nếu có, hiển thị rõ là ngoài phạm vi.

## Dữ liệu demo bổ sung: tuyến đường & nhân sự (profile dev)
- `DemoDataExtender` (chạy sau `DemoDataSeeder`, idempotent, không xóa dữ liệu cũ) thêm tuyến **đi và về** cho cả 15 quốc gia ngoài Việt Nam trong `Countries`:
  đường bộ cho Thái Lan, Campuchia, Malaysia, Lào (chiều về = đảo ngược tuyến đi); đường hàng không (bộ + bay) cho Singapore, Hồng Kông, Nhật Bản, Hàn Quốc, Trung Quốc, Úc, UAE, Anh, Pháp, Ireland, Hoa Kỳ. Mã tuyến dạng `RT-HCM-<mã>` (đi) và `RT-<mã>-HCM` (về).
- Thêm 22 nhân sự `DRIVER_ESCORT`: 10 tài xế, 9–10 người áp tải, 3 trưởng đoàn; email `driverN@` / `escortN@` / `leaderN@gmail.com`, mật khẩu demo giống tài khoản khác.
- Khoảng cách/thời gian là **ước tính** (haversine, bộ ×1,25) và điểm dừng/cơ sở kiểm dịch chỉ minh họa — không phải lịch bay hay quy định kiểm dịch thật.
- Với DB đã có dữ liệu: chỉ cần chạy lại backend profile `dev`; bước bổ sung tự bỏ qua mã tuyến/email đã tồn tại.


## Gợi ý kích thước chuồng & thanh toán QR demo
* **Công thức gợi ý chuồng (ước lượng, không phải chuẩn ngành):** bề ngang thân = 0,20 × chiều cao (cm) + 0,035 × cân nặng (kg); chiều rộng chuồng tối thiểu = làm tròn lên (bề ngang thân × 1,35); chọn chuồng hẹp nhất còn hoạt động có chiều rộng ≥ mức tối thiểu. Ngựa cái kèm con luôn được gợi ý chuồng rộng nhất. Thiếu cân nặng thì ước lượng 115 × (cao/100)³ kg.
* **Validate:** chiều cao 100–220 cm, cân nặng 150–1200 kg, chỉ số cân nặng/(cao/100)³ phải trong 70–190 (loại các cặp số vô lý). Khi gửi yêu cầu, hệ thống từ chối chuồng quá hẹp so với ngựa (chỉ áp dụng khi ngựa có đủ chiều cao và cân nặng; ngựa cũ chưa có cân nặng được bỏ qua).
* **QR thanh toán demo:** dùng mã VietQR động của tài khoản demo (ACB, số tài khoản nằm trong `frontend/src/features/payments/vietQr.ts` và ảnh `public/demo-bank-qr.jpg`). Số tiền chuyển thật cố định `DEMO_TRANSFER_VND` = 2.000 VND (đổi thành 1.000 nếu muốn); hoá đơn vẫn tính bằng USD. Hệ thống không đối soát tự động với ngân hàng, khách bấm "Tôi đã quét & chuyển khoản" để xác nhận.
