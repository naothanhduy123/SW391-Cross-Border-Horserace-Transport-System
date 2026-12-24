# Báo cáo tổng hợp tình trạng IRTMS

Ngày: 24/12/2026. Workspace: `D:/IRTMS-v3new/delivery-repo`. Các thay đổi giữ ở local, chưa commit hoặc push. **Kết luận: PARTIAL — dự án chưa hoàn thiện để xác nhận sẵn sàng vận hành thực tế.**

## 1. Tổng quan và nghiệp vụ

| Hạng mục | Trạng thái | Bằng chứng và giới hạn |
| --- | --- | --- |
| Quản lý ngựa | PARTIAL | Có CRUD, số đo, loại kích thước chọn thủ công và ảnh trong source local. Không có quy chuẩn được xác nhận để tự phân loại kích thước. V6/V8 chưa được thử trên SQL Server. |
| Phương tiện | PARTIAL | Có sức chứa, tải trọng và kích thước thùng xe. Lần này thêm kiểm tra từ chối khi cân nặng đã biết vượt tải hoặc một số đo ngựa vượt kích thước thùng. Thiếu số đo vẫn được phép; không chứng nhận an toàn, chưa tính thiết bị, người, khoảng trống hoặc bố trí chuồng. Chưa có gợi ý/phân bổ nhiều xe và ảnh xe. |
| Tuyến và bản đồ | PARTIAL | Leaflet 1.9.4; tile OpenStreetMap mặc định; OSRM mặc định `router.project-osrm.org`, có thể cấu hình URL. Có tuyến, điểm dừng và tính các chặng đi/về theo thứ tự được chọn. Dịch vụ công khai là dịch vụ bên ngoài/demo, không có bảo đảm SLA đã xác minh; fallback đường thẳng không phải quãng đường thực. Chưa tự chọn điểm nghỉ hợp lý hoặc tối ưu tuyến. |
| Tính giá và báo giá | PARTIAL | Có tính các chặng được nhập, thay các dòng tự động không cộng trùng và giữ dòng khác; mới chặn dữ liệu cũ khi chỉnh chặng trong cùng form. Giá/đơn vị do người dùng nhập là chưa xác minh, không đồng nghĩa giá thực tế. Chưa tự đồng bộ xe, ngựa, tuyến, cấu hình giá hoặc tạo chặng về. |
| Quote versioning | PARTIAL | Có số phiên bản và tạo phiên bản sau khi gửi; chưa lưu snapshot/version các đầu vào để phát hiện và chặn báo giá cũ ở backend. Không được xem kiểm tra phía frontend là kiểm soát toàn hệ thống. |
| Thanh toán và bồi thường | PARTIAL | Có nghiệp vụ claim và settlement mô phỏng; chưa có thông tin tài khoản nhận bồi thường, che dữ liệu và phân quyền theo yêu cầu. Chưa thực hiện giao dịch thật. |
| Ảnh phương tiện | NOT IMPLEMENTED | Chưa có chức năng ảnh xe được xác minh. |
| Tối ưu/phân bổ nhiều xe | NOT IMPLEMENTED | Mô hình chuyến hiện gán một xe; cần thiết kế nghiệp vụ và mô hình phân ngựa/chuyến/xe. |
| SQL Server và migration | BLOCKED | Chưa xác nhận database kiểm thử độc lập; V6–V8 chưa được chạy/rollback trên SQL Server thật. Không tác động database hiện có. |
| Browser → API → SQL Server | BLOCKED | Chưa có môi trường SQL Server test độc lập và bằng chứng E2E thật. Kết quả H2 không thay thế được SQL Server. |
| Bảo mật, phân quyền | PARTIAL | Có JWT, role và ownership checks cùng kiểm thử hiện hữu; chưa audit bảo mật toàn diện, đặc biệt dữ liệu tài khoản ngân hàng chưa được triển khai. |

## 2. Kiến trúc và công thức

Frontend React/TypeScript/Vite gọi API REST Spring Boot/Java; persistence dùng JPA, SQL Server và Flyway. Test backend dùng H2 trong bộ nhớ. `POST /api/quotes/journey-estimate` tính tạm; `PUT /api/quotes/{id}` lưu các dòng nháp, không tự gửi báo giá.

Mỗi chặng: `round(km × đơn giá/km, 2) + phí nghỉ + phí cửa khẩu`, tổng chặng là tổng các dòng này; làm tròn HALF_UP. Chiều về chỉ có giá khi nhập chặng về. Giá cơ bản, xe, số ngựa và phụ phí chưa tự động liên kết vào công thức này. Dòng giá và khoảng cách do nhân viên nhập cần xác nhận; cấu hình không phải bằng chứng giá thị trường. `DistanceEstimator` còn fallback/demo và một số giả định; không dùng như số đo thực đã xác minh.

Nguồn dữ liệu: **REAL/EXTERNAL** là kết quả nhà cung cấp định tuyến khi gọi thành công nhưng chưa được kiểm thử mạng ở lượt này; **DEMO** gồm fallback và dữ liệu demo được seed; **ASSUMPTION** gồm các giả định ước tính có sẵn; **CONFIG** là giá người vận hành cấu hình và cần kiểm chứng, không mặc định là giá chính thức.

## 3. Thay đổi và API/migration

Thay đổi ở lượt tổng hợp này:

- `backend/src/main/java/com/example/racetransport/trip/service/VehicleLoadChecks.java`: phát hiện các mâu thuẫn số đo/tải trọng đã biết, không tự suy ra ngưỡng an toàn.
- `backend/src/main/java/com/example/racetransport/trip/service/TripService.java`: áp dụng kiểm tra khi phân xe cho chuyến.
- `backend/src/test/java/com/example/racetransport/trip/service/VehicleLoadChecksTest.java`: kiểm thử quá tải khi một cân nặng khác thiếu, ngựa rộng hơn thùng xe và dữ liệu thiếu.
- `docs/FINAL_PROJECT_COMPLETION_REPORT.md`: báo cáo này.

Không thêm API hoặc migration trong lượt này. Các thay đổi local có sẵn từ các lượt trước, bao gồm `QuoteBuilder`, `journeyQuoteRows`, `JourneyCostCalculator`, `JourneyEstimateController`, `routeLegs`, ảnh ngựa và migration V6–V8, được giữ nguyên. Danh sách chính xác toàn bộ thay đổi local so với HEAD xem bằng `git status --short`; không đồng nhất các file tồn tại trước với thay đổi ở lượt này.

V6 bổ sung số đo/loại ngựa, V7 số đo/tải trọng xe, V8 bảng liên kết ảnh ngựa. Chúng chưa được áp dụng vào SQL Server bởi lượt này.

## 4. Kiểm thử và bằng chứng

| Kiểm tra | Trạng thái | Kết quả |
| --- | --- | --- |
| Backend `mvn test` | PASS | 154/154, 0 lỗi; bao gồm 3 unit test mới `VehicleLoadChecksTest`. Tích hợp dùng H2; báo cáo tại `backend/target/surefire-reports`. Chưa có integration test riêng chứng minh nhánh phân công xe thực tế từ API tới database. |
| Frontend toàn bộ `npm test -- --maxWorkers=2` | PASS sau chạy lại | Lần đầu 98/99: test `planning.test.tsx` không tìm thấy option `R-04` trong thời gian chờ; chạy riêng 1/1 PASS; chạy lại toàn bộ 99/99 PASS. Chưa xác định nguyên nhân lần đầu; không khẳng định đã sửa được tính không ổn định. JSON: `D:/IRTMS-v3new/final-project-frontend.json` và `D:/IRTMS-v3new/final-project-frontend-rerun.json`. |
| Frontend `npm run build` | PASS | TypeScript và Vite build hoàn tất, 826 modules. |
| `git diff --check` | PASS | Không phát hiện lỗi whitespace; có cảnh báo chuyển LF/CRLF. |
| SQL Server migration/integration | BLOCKED | Chưa có môi trường độc lập đã xác nhận, không thử trên database hiện có. |
| Browser E2E và tích hợp bồi thường | NOT IMPLEMENTED | Chưa có bằng chứng chạy thực tế trong lượt này. |

## 5. Chạy và kiểm thử

Cài JDK 21, Maven 3.9+, Node.js phù hợp và SQL Server. Đọc `docs/DEV_SETUP.md` và `backend/.env.example`; cấu hình thông tin kết nối qua môi trường, không công bố bí mật. Backend chạy từ thư mục `backend` bằng `mvn spring-boot:run`; frontend chạy `npm install` rồi `npm run dev` trong `frontend`. Kiểm thử `mvn test`, `npm test -- --maxWorkers=2` và `npm run build`.

Chỉ dùng database test độc lập đã xác nhận; sao lưu và thử khôi phục trước migration. Không chạy script reset trong tài liệu setup lên database đang chứa dữ liệu cần giữ. Rollback đáng tin cậy cần bản backup đã kiểm tra phục hồi và phương án tương ứng từng migration; chưa được thực hành ở đây.

## 6. Điều kiện để hoàn thành

- Thiết kế, lưu và kiểm tra snapshot/version giá, tuyến, ngựa, xe và cấu hình tại backend khi lưu, gửi và chấp nhận báo giá; quy định cách tái tính và xử lý dữ liệu thiếu.
- Xác nhận bảng giá, tiêu chuẩn phương tiện/chuồng, bố trí nhiều xe, chính sách điểm nghỉ/cửa khẩu, hướng tuyến, quy trình và quyền xem/sửa tài khoản bồi thường.
- Hoàn thiện tính giá tự động, phân xe, ảnh xe và ngân hàng theo nghiệp vụ đã xác nhận; kiểm thử phân quyền và dữ liệu nhạy cảm.
- Chuẩn bị SQL Server test độc lập, backup/khôi phục, kiểm thử V1–V8 và browser E2E bằng dữ liệu hợp lệ; kiểm thử xử lý lỗi routing và tình huống cạnh tranh.

Không kết luận hoàn thiện khi các hạng mục này chưa được triển khai và kiểm thử có bằng chứng.
