# GIT_WORKFLOW — Quy trình làm việc với Git

## Nhánh
| Nhánh | Dùng cho | Ai đẩy vào |
|---|---|---|
| `main` | Bản ổn định, chạy được | Chỉ merge từ `develop` khi cả nhóm đồng ý |
| `develop` | Tích hợp FE + BE | Merge từ các nhánh cá nhân qua Pull Request |
| `fe/han-thanh-long` | Nhánh làm việc của Hàn Thành Long | Chính chủ |
| `fe/ho-thanh-dat` | Nhánh làm việc của Hồ Thành Đạt | Chính chủ |
| `be/tran-vu-gia-bao` | Nhánh làm việc của Trần Vũ Gia Bảo | Chính chủ |
| `be/tran-binh-hoang-dai` | Nhánh làm việc của Trần Bình Hoàng Đại | Chính chủ |
| `be/nao-quang-thanh-duy` | Nhánh làm việc của Não Quảng Thành Duy | Chính chủ |

Muốn làm một tính năng riêng, tách từ nhánh cá nhân: `fe/han-thanh-long/ten-tinh-nang`, `be/tran-vu-gia-bao/ten-tinh-nang`.

## Vòng làm việc hằng ngày
```bash
git switch develop && git pull              # lấy bản mới nhất
git switch be/<ten-cua-ban>                 # sang nhánh của mình
git merge develop                           # cập nhật nhánh mình (hoặc rebase)
# ... code, test ...
git add <file> && git commit -m "feat(quotation): thêm ..."
git push                                    # đẩy nhánh của mình
# mở Pull Request: nhánh của bạn -> develop
```

## Quy ước commit
`<loại>(<module>): <mô tả ngắn>` — loại: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, `style`.
Ví dụ: `fix(payment): sửa làm tròn số tiền`, `style(frontend): đổi màu xanh lá`.

## Pull Request
- BE → `develop`: ít nhất 1 thành viên BE khác duyệt; chạy `mvn test` xanh.
- FE → `develop`: ít nhất 1 thành viên FE khác duyệt; chạy `npm test` và `npx tsc -b` xanh.
- Thay đổi API/DTO/phân quyền: cả hai nhóm cùng xem (xem `TEAM_MODULES.md`).
- Không commit `.env`, `node_modules`, `target`, file upload.

## Bắt đầu làm việc
Repo đã có sẵn `main`, `develop` và 5 nhánh cá nhân. Mã nguồn **chưa** được đẩy lên: mỗi thành viên tự đưa phần việc của mình vào nhánh của mình.
```bash
git clone https://github.com/naothanhduy123/SW391-Cross-Border-Horserace-Transport-System.git
cd SW391-Cross-Border-Horserace-Transport-System
git switch <nhánh-của-bạn>        # ví dụ: be/tran-vu-gia-bao
```
