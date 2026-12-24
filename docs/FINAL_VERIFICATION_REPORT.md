# Báo cáo kiểm định Horse Transportation

Thời điểm kiểm tra: 24/12/2026, múi giờ Asia/Bangkok. Phạm vi: workspace `delivery-repo`, nhánh local `fe/ho-thanh-dat-horse-transport`, HEAD `c798abe`, cùng toàn bộ thay đổi chưa commit. Đây là kiểm định độc lập trong giới hạn môi trường; không phải chứng nhận sẵn sàng production. Không sửa nghiệp vụ trong lượt kiểm định này.

## 1. Executive summary

Chưa thể xác định một tỷ lệ hoàn thành đáng tin cậy vì checklist chưa có trọng số và nhiều luồng chưa được kiểm thử đầu-cuối. Backend test H2 149/149 và frontend production build pass; bốn test frontend được chạy riêng fail. SQL Server, migration mới, browser E2E và giao dịch thật chưa được xác minh. Không được đồng nhất test H2 hoặc build với toàn bộ nghiệp vụ hoạt động.

## 2. Kiến trúc

Monorepo gồm `frontend/` React 18.3.1, TypeScript 5.8.3, Vite 6.3.7; `backend/` Java 21, Spring Boot 3.5.6, JPA, SQL Server JDBC và Flyway; `database/`, `docs/`, `scripts/` và GitHub workflows. Frontend dùng Axios gọi REST với JWT trong localStorage; backend stateless, Spring Security và `@PreAuthorize`, một số service kiểm tra quyền sở hữu. Lưu file dùng filesystem và metadata `stored_file` trong database. SQL Server là cấu hình chính; test dùng H2 và Hibernate tạo schema.

## 3–6. Hoàn thành, từng phần, thất bại và thiếu

- PASS trong phạm vi test: `HorsePhotoIntegrationTest` kiểm tra chủ ngựa upload/đọc ảnh, khách khác bị từ chối; `JourneyCostCalculatorTest` tính hai chặng và từ chối giá thiếu; `routeLegs.test.ts` kiểm tra thứ tự và lượt về bằng phản hồi mock. Không chứng minh browser E2E hoặc SQL Server.
- PARTIAL: frontend ảnh gọi `/api/horses/{id}/photos` → controller kiểm tra quyền → `FileStorageService` → `horse_photo`/`stored_file` → frontend tải blob; nhiều ảnh được hỗ trợ trong code nhưng test chỉ xác minh một ảnh, DB H2. File test là dữ liệu tổng hợp, không chứng minh có ảnh ngựa thật.
- PARTIAL: ngựa có nhận diện/giống/chiều cao/cân nặng, các thay đổi local bổ sung dài/rộng và size chọn thủ công. Không có ngưỡng tự phân loại được xác thực; ảnh chưa kiểm thử trên SQL Server và browser.
- PARTIAL: phương tiện CRUD, sức chứa, trạng thái/schedule; thay đổi local thêm trường kích thước và tải trọng nhưng `TripService.doAssignVehicle` chỉ kiểm số ngựa và trùng giờ. Chưa kiểm tải trọng/kích thước hay tự phân nhiều xe.
- PARTIAL: route CRUD và thêm/sửa/xóa điểm dừng, loại điểm (bao gồm cửa khẩu), tọa độ và bản đồ; chưa chứng minh toàn bộ API/browser thực tế. Chưa có tự đề xuất điểm nghỉ dựa quy tắc được thẩm định.
- PARTIAL: bản đồ Leaflet/OSM, OSRM trả quãng đường và thời gian; routeLegs local tách chặng theo các điểm đã chọn, lượt về gọi riêng theo thứ tự ngược. Chưa xác minh tuyến qua biên giới, lựa chọn điểm trên bản đồ hay E2E.
- PARTIAL: `JourneyEstimateController` nhận các chặng, phí nhập tay và trả tổng nhưng không lưu, không gắn request/quote, không có tiền tệ trong API, không xác nhận tính liên tục, chính sách làm tròn tiền tệ hoặc danh mục giá. Luồng quote chính có tạo/sửa/gửi/chấp nhận riêng; không sử dụng kết quả calculator mới.
- FAIL: test `planning.test.tsx`, hai test `dashboardNotifications.test.tsx`, và `handoverDetail.test.tsx` thất bại; chưa kết luận lỗi nghiệp vụ hay kỳ vọng test cũ nếu chưa phân tích sâu.
- NOT IMPLEMENTED: quản lý tài khoản ngân hàng nhận bồi thường; xác minh chuyển tiền thật; báo giá chính thức liên kết tự động với chặng; tối ưu/tự phân nhiều xe; thuật toán đề xuất điểm nghỉ có cơ sở; cung cấp nguồn phí cửa khẩu thực tế.
- PARTIAL: yêu cầu vận chuyển và trạng thái được lưu qua API/JPA; test H2 bao phủ một số create/read/update/quyền và quote. Chưa chạy xuyên suốt toàn bộ chuỗi UI → SQL Server → thanh toán/đơn hàng.

## 7. Nguồn dữ liệu và API

| Nguồn | Phân loại | Phương thức / kiểm tra |
| --- | --- | --- |
| OSRM demo | REAL/EXTERNAL, không SLA | GET `https://router.project-osrm.org/route/v1/driving/{lon,lat};{lon,lat}`; lúc kiểm tra ngày 24/12/2026, tọa độ công khai tại TP.HCM trả `code=Ok`, 10.8831 km, 768.4 giây. Không chứa key; chưa thử tuyến thật qua cửa khẩu. [Chính sách demo](https://github.com/Project-OSRM/osrm-backend/issues/4773). |
| OpenStreetMap tiles | REAL/EXTERNAL | `https://tile.openstreetmap.org/{z}/{x}/{y}.png`; code tích hợp nhưng không kiểm tra tile trong browser ở lượt này. [Chính sách tile](https://operations.osmfoundation.org/policies/tiles/). |
| Esri imagery | REAL/EXTERNAL | URL tile ArcGIS cấu hình trong RealMap; chưa kiểm tra quyền sử dụng, phản hồi hoặc giới hạn. |
| DistanceEstimator | DEMO/ASSUMPTION | Bảng km theo cặp nước, mặc định 800 km; 500 km/ngày. Không phải dữ liệu routing thực tế. |
| Giá DB | CONFIG | PricingRate do quản lý cấu hình; chưa xác minh là giá thực tế hay nguồn. Giá ước tính có giả định 7 ngày cách ly. |
| VietQR panel | DEMO | Thành phần frontend dùng hằng demo/ảnh QR và gắn nhãn demo; không chứng minh thanh toán thực tế. Không thực hiện giao dịch. |
| `/api/payments/simulate`, claim settlement | DEMO | API nội bộ mô phỏng; settlement ghi trạng thái `PAID` và thông báo, không chứng minh chuyển tiền thực. |
| `/api/quotes/journey-estimate` | CONFIG/input | POST các chặng do người dùng nhập; chưa kiểm thử HTTP/phân quyền trong lượt kiểm định; không lưu báo giá. |

## 8. Thuật toán

`routeLegs` sắp xếp các stop, yêu cầu tọa độ và lấy `distance`/`duration` từ từng OSRM leg; lượt về đảo thứ tự rồi gọi lại. Không tự tìm điểm dừng, không kiểm tra thời gian nghỉ hay tối ưu. `JourneyCostCalculator` tính mỗi chặng `(km × đơn giá/km)` làm tròn 2 chữ số, cộng phí nghỉ và cửa khẩu rồi cộng các chặng; không kiểm tra tiền tệ, nối chặng, trần giá hoặc hợp đồng giá chính thức. Trường hợp đi, về được test bằng dữ liệu mock/nhập tay; không chứng minh thực tế.

## 9. Database

Schema V1–V5 có bảng horse, vehicle, route, route_stop, stored_file, quote, claim và các khóa ngoại. V6–V8 là file local chưa commit bổ sung số đo ngựa, thông số xe, bảng horse_photo. H2 test dùng `ddl-auto=create-drop`, Flyway tắt, vì vậy test pass không chứng minh các migration T-SQL chạy thành công. Không truy cập, thay đổi hoặc backup database SQL Server trong lượt này; trạng thái service và dữ liệu thực tế BLOCKED/chưa xác minh.

## 10. Kết quả test

| ID | Input / kỳ vọng | Kết quả thực tế | Trạng thái |
| --- | --- | --- | --- |
| T01 | `mvn test`, H2, toàn bộ test | 149/149 pass, 0 fail/error, 24/12/2026 | PASS |
| T02 | `npm run build` | TypeScript + Vite build hoàn tất | PASS |
| T03 | `npm test -- --maxWorkers=2` | Runner không hoàn tất; dừng thủ công sau khi chờ, không có tổng kết | BLOCKED |
| T04 | `planning.test.tsx` chọn tài xế | Không tìm thấy combobox theo tên được test | FAIL |
| T05 | Dashboard card và đồng bộ số chưa đọc | Hai test không tìm thấy link kỳ vọng | FAIL |
| T06 | Handover detail sau xác nhận | Không tìm thấy alert kỳ vọng | FAIL |
| T07 | Ảnh: chủ upload/đọc; người khác truy cập | H2 MockMvc: cho phép chủ, cấm người khác | PASS |
| T08 | OSRM A→B public coordinates | `Ok`, một tuyến, 10883.1 m, 768.4 s | PASS cho một truy vấn ngoài, không phải E2E |
| T09 | Lượt đi/về theo OSRM | Test mock `routeLegs` 3/3 pass từ lượt trước | PASS trong phạm vi mock |
| T10 | Giá từng chặng và giá thiếu | 2/2 test unit pass trong backend suite | PASS trong phạm vi unit |
| T11–T20 | Đặt A→B, B→A, khứ hồi, nhiều điểm, cửa khẩu; đổi ngựa/xe/tuyến; thêm/xóa điểm; lỗi mạng/không có giá/đầu vào sai | Chưa chạy E2E hoặc API thực tế tương ứng | BLOCKED |
| T21 | Lint / E2E runner | Không thấy script lint hoặc E2E trong frontend package; chưa chạy | BLOCKED |
| T22 | SQL Server connectivity, migration và API health | Chưa xác minh listener hoặc thông tin kết nối phù hợp; không sửa service hay dữ liệu | BLOCKED |

Các bài kiểm tra MockMvc chạy H2, không chứng minh schema SQL Server. Không có test thanh toán hoặc bồi thường bằng tiền thật.

## 11. Security findings

- JWT trong localStorage có thể lộ khi xảy ra XSS; chưa thực hiện kiểm tra XSS toàn diện.
- Chưa chứng minh rate limiting cho đăng nhập/API công khai. Cần kiểm tra và cấu hình theo môi trường triển khai.
- Settlement mô phỏng ghi `PAID`; cần phân biệt rõ với khoản tiền đã chuyển thực và không kết nối chuyển tiền khi chưa được thiết kế/ủy quyền.
- `JourneyEstimateController` chỉ cho ba role nội bộ, nhưng chưa có test endpoint/role; không giới hạn số chặng hay giá trị tối đa trong calculator mới.
- Upload ảnh kiểm tra magic bytes, quyền và size theo storage; chưa test browser, malware, transaction/file cleanup, hay migration SQL Server. Test upload giả không phải ảnh ngựa thực.
- Chưa có kiểm định SQL injection, CSRF, XSS, quyền API hoặc secrets toàn diện. Không công bố credentials.

## 12. Git và thay đổi

HEAD `c798abe`; trước đó `b000dca`, `7ba8bc6`, `04cb3a2`. File theo dõi sửa gồm backend fleet/horse, frontend API, map, fleet, horse, route và types. File mới chưa track gồm HorsePhoto controller/entity/repository, HorseSize, JourneyEstimateController, JourneyCostCalculator, V6–V8, test ảnh/giá/routeLegs và báo cáo audit. Không phát hiện file tracked bị xóa trong `git status`. Các thay đổi chưa commit này phát sinh trong chuỗi làm việc trước, chưa có PR; tính tương thích DB/API và phạm vi tác động cần review trước khi phát hành.

## 13. Ưu tiên tiếp theo

1. Phân tích bốn test frontend fail và treo runner; sửa theo hợp đồng sản phẩm, chạy lại toàn bộ suite.
2. Thiết kế và kiểm thử bảng giá, lưu chặng đi/về và gắn vào draft quote; tách dữ liệu thật/config/demo, không tự gửi báo giá.
3. Kiểm tra xe theo tải trọng, số đo và điều kiện do chuyên gia phê duyệt; phân nhiều xe và test cạnh biên.
4. Thiết kế dữ liệu ngân hàng có phân quyền, che số tài khoản, audit và quy trình xác nhận; không thực hiện chuyển tiền thật.
5. Chuẩn bị DB SQL Server dùng riêng có backup/rollback, kiểm thử migrations V6–V8, API, browser E2E và recovery; kiểm tra chính sách nhà cung cấp bản đồ trước triển khai.

## Bảng tổng kết

| STT | Chức năng | Trạng thái | Bằng chứng | Vấn đề còn lại |
| --- | --- | --- | --- | --- |
| 1 | Hình ảnh ngựa | PARTIAL | H2 MockMvc upload/quyền | Ảnh thật, browser và SQL Server chưa kiểm |
| 2 | Phương tiện | PARTIAL | TripService kiểm sức chứa | Tải trọng, kích thước và phân bổ chưa áp dụng |
| 3 | Bản đồ | PARTIAL | Leaflet + tiles trong RealMap | Browser/tile chưa xác minh |
| 4 | Routing | PARTIAL | OSRM demo trả một tuyến; test mock | Provider production và tuyến dự án |
| 5 | Phân tách chặng | PARTIAL | OSRM legs theo điểm nhập | Không đề xuất điểm nghỉ |
| 6 | Điểm dừng | PARTIAL | Route stop CRUD | Chưa E2E |
| 7 | Cửa khẩu | PARTIAL | Loại stop; nhập phí thủ công | Không tự xác định và chưa có phí thật |
| 8 | Tính giá | PARTIAL | Unit calculator 2/2 | Không gắn báo giá và thiếu provenance/tiền tệ |
| 9 | Tuyến khứ hồi | PARTIAL | Test mock chiều ngược | Không lưu itinerary/giá từng chiều |
| 10 | Ngân hàng | NOT IMPLEMENTED | Không có thông tin nhận bồi thường | Thiết kế bảo mật và quyền |
| 11 | Bồi thường | PARTIAL | ClaimService + test backend | Settlement mô phỏng, không chuyển tiền thật |
| 12 | Đặt tuyến | PARTIAL | Request/route/trip APIs | Chưa kiểm tra luồng trọn vẹn |
| 13 | Đơn hàng | PARTIAL | Request CRUD test H2 | Chưa kiểm SQL Server/browser |
| 14 | Database | BLOCKED | Flyway files, H2 tests | Kết nối SQL Server, migration và dữ liệu |
| 15 | API Integration | PARTIAL | MockMvc và một OSRM GET | HTTP app thực, network/error và phân quyền mới |
| 16 | Security | PARTIAL | JWT và role/ownership | Audit toàn diện và kiểm tra an toàn còn thiếu |
| 17 | Testing | FAIL | 4 test frontend fail, suite treo | Sửa, chạy lại toàn bộ và E2E |
| 18 | Deployment | BLOCKED | README/scripts | Chưa xác minh triển khai hoặc runtime thật |
