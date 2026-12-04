# TEAM_MODULES — Phân công nhóm FE / BE

Nhóm 5 thành viên, chia theo **tầng** (không còn chia theo từng role/user):

| Nhóm | Thành viên | Phạm vi sở hữu |
|---|---|---|
| **Frontend (2)** | Hàn Thành Long, Hồ Thành Đạt | `frontend/` (React 18 + TypeScript + Vite) |
| **Backend (3)** | Trần Vũ Gia Bảo, Trần Bình Hoàng Đại, Não Quảng Thành Duy | `backend/` (Spring Boot 3.5, Java 21), `database/`, migration Flyway |

Cả 5 người cùng đọc/đóng góp `docs/`. Nhóm tự thống nhất ai làm module nào trong nhóm mình; bảng dưới chỉ liệt kê các module hiện có để dễ chia việc.

## Module hiện có
Mỗi module gồm backend (`com.example.racetransport.<module>`) và frontend (`frontend/src/features/<module>`).

| Cụm | Backend (`com.example.racetransport.*`) | Frontend (`features/*`) |
|---|---|---|
| Khách hàng / Ngựa / Yêu cầu | `auth`, `user`, `horse`, `transportationrequest` | `auth`, `horses`, `transportation-requests` |
| Tài liệu / Tuân thủ / Sức khoẻ | `document`, `compliance`, `health` | `documents`, `compliance`, `health-observations` |
| Đội xe / Tuyến / Lập chuyến | `fleet`, `route`, `trip` | `fleet`, `routes`, `trips` |
| Thực hiện chuyến / Theo dõi / Sự cố / Bàn giao | `tracking`, `incident`, `handover` | `tracking`, `incidents`, `handovers` |
| Báo giá / Thanh toán / Bồi thường / Báo cáo | `quotation`, `payment`, `claim`, `report`, `notification` | `quotations`, `payments`, `claims`, `dashboard`, `reports`, `notifications` |

Dùng chung: `common`, `config`, `security` (backend); `common`, `api`, `components` (frontend).

## Tệp dùng chung — thay đổi cần báo cả nhóm
- Backend: `common/*` (exception, response, audit), `config/*` (security, CORS, clock), `security/*`, migration Flyway.
- Frontend: `api/client.ts`, `auth/*`, `components/*` (design system), `routes/access.ts`, `routes/AppRoutes.tsx`, `styles/*`.
- Docs: `API_CONTRACT.md`, `DATABASE.md`.

## Quy tắc tích hợp
1. **Migration**: không sửa file đã chạy; thay đổi schema = thêm `V<n>__mo_ta.sql` mới, đánh số theo thứ tự merge, báo nhóm BE trước. `out-of-order` được bật để các nhánh merge lệch thứ tự vẫn chạy.
2. **API contract**: đổi endpoint/DTO phải cập nhật `API_CONTRACT.md` và kiểu TypeScript tương ứng (`frontend/src/types/api.ts`) trong cùng đợt; BE báo FE trước khi đổi.
3. **Phân quyền**: thêm/đổi `@PreAuthorize` ở backend phải đồng bộ `routes/access.ts` (một nguồn duy nhất cho vai trò truy cập route ở UI).
4. **Trạng thái**: đổi trạng thái request chỉ qua `RequestWorkflow`; trạng thái chuyến chỉ qua `TripStatusService`.
5. **Test**: BE chạy `mvn test`, FE chạy `npm test` và `npx tsc -b` trước khi tạo PR.
6. **Mã nghiệp vụ**: sinh mã qua bộ sinh mã chung, không tự ghép chuỗi.
7. **Bí mật**: không commit `.env`, `JWT_SECRET`, mật khẩu DB.
8. **Git**: xem `docs/GIT_WORKFLOW.md`.
