# DEV_SETUP — Cấu hình chung để cả nhóm chạy, đăng nhập và test

Mỗi thành viên có **một database cục bộ giống hệt nhau** trên máy mình (cùng tên `irtms`, cùng tài khoản `irtms_app`, cùng mật khẩu dev). Nhờ vậy file cấu hình giống nhau, ai clone về cũng chạy được và có cùng dữ liệu demo. Cấu trúc bảng đồng bộ qua file migration trong git, không qua việc chép database.

> Mật khẩu `Irtms@Dev2026` dưới đây **chỉ dành cho database cục bộ** trên máy mỗi người. Nếu nhóm đổi mật khẩu, sửa đồng thời ở bước 2 và trong `backend/.env.example`.

## 1. Cài đặt một lần
- JDK 21, Maven 3.9+, Node.js ≥ 20.19.
- SQL Server 2019+ (bản Developer hoặc Express) và `sqlcmd`. Bật đăng nhập **SQL Server and Windows Authentication**, bật TCP/IP port 1433, và bật tài khoản `sa`.
- PowerShell chặn script npm: chạy một lần `Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned`.

## 2. Tạo database (một lần, bằng tài khoản `sa` của máy bạn)
```powershell
sqlcmd -S localhost -U sa -P "<mật-khẩu-sa-của-bạn>" -C -i database/horse-transport-database.sql -v APP_PASSWORD="Irtms@Dev2026"
```
Tạo database `irtms`, login và user `irtms_app` (quyền `db_owner` trong `irtms`). Bảng do Flyway tạo khi backend chạy lần đầu.

## 3. Tạo file cấu hình (không cần sửa gì)
```powershell
Copy-Item backend/.env.example backend/.env
```
- `backend/.env` bị `.gitignore` chặn nên **không bao giờ lên git**; `backend/.env.example` thì có.
- `JWT_SECRET` để trống là đúng: profile `dev` tự dùng khóa tạm (token mất hiệu lực khi khởi động lại backend, đăng nhập lại là được).
- Frontend không cần `.env`, mặc định gọi `http://localhost:8080/api`.

## 4. Chạy
Backend (terminal 1, phải đứng trong thư mục `backend`):
```powershell
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```
Lần đầu Flyway tạo bảng và backend seed dữ liệu demo (chỉ khi bảng `app_user` trống). Swagger: http://localhost:8080/swagger-ui.html

Frontend (terminal 2):
```powershell
cd frontend
npm install
npm run dev
```
Mở http://localhost:5173.

## 5. Tài khoản đăng nhập demo (mật khẩu chung: `12345`)
| Vai trò | Email |
|---|---|
| Khách hàng | `customer1@gmail.com` |
| Quản lý logistics | `logistic1@gmail.com` |
| Chuyên viên vận chuyển | `specialist1@gmail.com` |
| Điều phối viên đội xe & tuyến | `coordinator1@gmail.com` |
| Tài xế | `driver1@gmail.com` |
| Áp tải | `escort1@gmail.com` |

## 6. Test
- Backend: `cd backend && mvn test`. Test tích hợp dùng **H2 trong bộ nhớ** (`application-test.yml`), **không cần SQL Server và không cần `.env`**.
- Frontend: `cd frontend && npm test` và `npx tsc -b`.

## 7. Đẩy code lên git
1. Trước `git add`, chạy `git status`: danh sách **không được có `.env`** (chỉ `.env.example`).
2. Làm việc trên nhánh cá nhân (xem `GIT_WORKFLOW.md`), mở Pull Request vào `develop`.
3. Đổi cấu trúc database = **thêm** file `backend/src/main/resources/db/migration/V<số>__mo_ta.sql`, không sửa file đã chạy, và báo nhóm BE. Ai pull về chỉ cần khởi động lại backend, Flyway tự áp dụng migration mới.
4. Dữ liệu trong database cục bộ không đồng bộ qua git. Muốn dữ liệu demo sạch: chạy `database/reset-database.sql` rồi khởi động lại backend.

## 8. Lỗi thường gặp
| Triệu chứng | Cách xử lý |
|---|---|
| `Login failed for user ... (18456)` | Chưa có `backend/.env`, hoặc chưa chạy bước 2 với đúng mật khẩu, hoặc chưa bật SQL authentication |
| Không kết nối được `localhost:1433` | Bật TCP/IP trong SQL Server Configuration Manager, khởi động lại dịch vụ SQL Server |
| Backend không đọc `.env` | Phải chạy `mvn spring-boot:run` từ **thư mục `backend`** |
| Flyway báo checksum/migration lỗi sau khi pull | Dev local: `database/reset-database.sql`, rồi chạy lại backend |
| `cd frontend` báo không tìm thấy | Đang đứng sai thư mục; vào đúng thư mục dự án (chứa `backend`, `frontend`) |
