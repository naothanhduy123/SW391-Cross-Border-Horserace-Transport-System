# Theme xanh lá + đen (thay cho navy/vàng)

Đổi màu chủ đạo của giao diện: **navy → xanh lá**, **vàng (gold) → đen làm điểm nhấn**. Chỉ đổi giá trị màu, không đổi cấu trúc.

| Token | Cũ (navy/vàng) | Mới |
|---|---|---|
| `--primary` | `#102D4F` | `#208549` |
| `--primary-hover` | `#34465A` | `#2A9D5F` |
| `--primary-pressed` | `#0B2038` | `#186B3A` |
| `--primary-soft` / `-hover` | `#E8ECF2` / `#D9DFE8` | `#E4F4EA` / `#CFEBDA` |
| `--text-primary` | `#102D4F` | `#0F1A14` |
| `--text-secondary`, `--secondary` | `#34465A` | `#3C4A42` |
| `--sidebar-bg` | `#102D4F` | `#0F1A14` (đen) |
| `--sidebar-active` | `#C9A45C` | `#3DBB78` |
| `--focus-ring` | `#C9A45C` | `#2E9E64` |
| `--gold` / `-soft` / `-strong` / `--on-gold` | `#C9A45C` / `#F6EEDC` / `#A8842F` / `#102D4F` | `#14201A` / `#E4EAE6` / `#0A120D` / `#FFFFFF` |
| `--background`, `--border`… | tông ấm/xanh xám | tông xám xanh lá nhạt |

Các màu trạng thái (success, warning, error, info, transit) giữ nguyên.

File đã chỉnh: `frontend/src/styles/design-system.css`, `app.css`, `components/HorseLogo.tsx`, `RealMap.tsx`, `DashboardPage.tsx`, `ReportsPage.tsx`, `layouts/AuthLayout.tsx`, `public/favicon.svg`.
Muốn quay lại navy: dùng git để hoàn tác các file trên, hoặc đổi ngược theo bảng này.
