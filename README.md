# IRTMS — Hệ thống quản lý vận chuyển ngựa đua quốc tế

Monorepo: `backend/` (Java 21, Spring Boot 3.5), `frontend/` (React + TypeScript + Vite), `database/` (script SQL Server), `docs/`.

## Nhóm phát triển

| Nhóm | Thành viên | Phạm vi |
|---|---|---|
| Frontend | Hàn Thành Long, Hồ Thành Đạt | `frontend/` |
| Backend | Trần Vũ Gia Bảo, Trần Bình Hoàng Đại, Não Quảng Thành Duy | `backend/`, `database/` |

Quy trình nhánh và Pull Request: `docs/GIT_WORKFLOW.md`. Phân công chi tiết: `docs/TEAM_MODULES.md`.

## Yêu cầu môi trường
- JDK 21, Maven 3.9+
- Node.js ≥ 20.19, npm
- SQL Server 2019+ (có `sqlcmd`)

## 1. Cấu hình

Cả nhóm dùng chung một bộ cấu hình dev cho database cục bộ. Xem hướng dẫn từng bước ở `docs/DEV_SETUP.md`.
```powershell
Copy-Item backend/.env.example backend/.env   # không cần sửa gì; .env không bao giờ được commit
```

## 2. Tạo cơ sở dữ liệu
```bash
sqlcmd -S localhost -U sa -P '<sa-password>' -C -v APP_PASSWORD='Irtms@Dev2026' -i database/horse-transport-database.sql
```
Tạo DB, collation `Vietnamese_100_CI_AS` và login `irtms_app`. Bảng được tạo bởi **Flyway** khi backend khởi động (`backend/src/main/resources/db/migration`). Xoá sạch dữ liệu dev: `database/reset-database.sql`.

## 3. Chạy backend
```bash
cd backend
export JWT_SECRET=...  DB_PASSWORD=...        # hoặc nạp từ .env
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```
- API: http://localhost:8080 · Swagger UI: http://localhost:8080/swagger-ui.html
- Profile `dev` nạp dữ liệu demo (`DemoDataSeeder`).

## 4. Chạy frontend
```bash
cd frontend
npm install
npm run dev        # http://localhost:5173
```
`VITE_API_BASE_URL` (mặc định trỏ backend local) cấu hình trong `frontend/.env`.

## 5. Tài khoản demo (mật khẩu `12345`, chỉ profile dev)
| Vai trò | Email |
|---|---|
| Khách hàng | customer1@gmail.com, customer2@gmail.com |
| Quản lý Logistics | logistic1@gmail.com |
| Chuyên viên hồ sơ | specialist1@gmail.com |
| Điều phối viên | coordinator1@gmail.com |
| Tài xế | driver1@gmail.com … driver10@gmail.com |
| Người áp tải | escort1@gmail.com … escort15@gmail.com |
| Trưởng đoàn | leader2@gmail.com … leader4@gmail.com |


Kịch bản demo đầy đủ: `docs/TEST_PLAN.md` §5. Thẻ mô phỏng kết thúc `0002` luôn bị từ chối.

## 6. Kiểm thử
```bash
cd backend && mvn test
cd frontend && npm test && npm run build
```

## 7. Quy tắc cần nhớ
- Thanh toán chỉ mô phỏng. Tổng tiền tính ở backend. Giá trị ngựa khai báo không phải giá vận chuyển.
- Múi giờ mặc định `Asia/Ho_Chi_Minh` (`APP_TIME_ZONE`).
- Tệp tải lên: ≤ 10 MB, PDF/JPEG/PNG/WebP, lưu tại `UPLOAD_DIR`.

## 8. Xử lý sự cố
- *Backend báo thiếu JWT_SECRET*: đặt biến môi trường `JWT_SECRET`.
- *Không kết nối được SQL Server*: kiểm tra TCP/IP đã bật, cổng 1433, `DB_URL` có `encrypt=true;trustServerCertificate=true` khi dev.
- *Flyway lỗi checksum*: không sửa V1/V2; dùng `reset-database.sql` ở môi trường dev.
- *Trình duyệt lỗi CORS*: đặt `CORS_ALLOWED_ORIGINS` đúng origin frontend.

## 9. Tài liệu
`docs/ARCHITECTURE.md`, `API_CONTRACT.md`, `DATABASE.md`, `BUSINESS_WORKFLOWS.md`, `ASSUMPTIONS.md`, `TEST_PLAN.md`, `TEAM_MODULES.md`, `GIT_WORKFLOW.md`, `DEV_SETUP.md`.

## 10. Trạng thái kiểm chứng (trung thực)
Frontend đã build và chạy 48 test thật. Backend **chưa** được `mvn test`/khởi động trên SQL Server thật trong môi trường tạo mã (không có Maven); xem `docs/TEST_PLAN.md`. Hãy chạy §3 và §6 trên máy của bạn và báo lỗi nếu có.
