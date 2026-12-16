import type { Role } from '../types/enums';

export interface MenuItem {
  to: string;
  label: string;
  icon: string;
  countKey?: string;
}

export interface MenuGroup {
  label: string;
  items: MenuItem[];
}

const item = (to: string, label: string, icon: string, countKey?: string): MenuItem => ({
  to, label, icon, ...(countKey ? { countKey } : {}),
});

/** Menu chỉ hiển thị các màn đã có trong nhánh frontend này. */
export const MENUS: Record<Role, MenuGroup[]> = {
  CUSTOMER: [
    { label: 'Tổng quan', items: [item('/dashboard', 'Tổng quan', 'bi-grid-1x2')] },
    { label: 'Vận chuyển', items: [
      item('/horses', 'Ngựa của tôi', 'bi-postcard-heart'),
      item('/requests', 'Yêu cầu vận chuyển', 'bi-clipboard-check', 'activeRequests'),
      item('/trips', 'Chuyến đi của tôi', 'bi-truck', 'activeTrips'),
      item('/handovers', 'Bàn giao', 'bi-box-arrow-in-down', 'pendingHandovers'),
    ] },
    { label: 'Tài khoản', items: [
      item('/notifications', 'Thông báo', 'bi-bell'),
      item('/profile', 'Hồ sơ & cài đặt', 'bi-person-circle'),
    ] },
  ],
  LOGISTICS_MANAGER: [
    { label: 'Điều hành', items: [
      item('/dashboard', 'Tổng quan', 'bi-grid-1x2'),
      item('/requests', 'Yêu cầu vận chuyển', 'bi-clipboard-check', 'awaitingApproval'),
      item('/fleet', 'Đội xe', 'bi-truck-front'),
      item('/staff', 'Nhân sự vận hành', 'bi-people'),
      item('/planning', 'Lập chuyến', 'bi-calendar2-plus', 'readyForPlanning'),
      item('/trips', 'Chuyến đi', 'bi-truck'),
      item('/handovers', 'Bàn giao', 'bi-box-arrow-in-down'),
    ] },
    { label: 'Tài khoản', items: [
      item('/notifications', 'Thông báo', 'bi-bell'),
      item('/profile', 'Hồ sơ & cài đặt', 'bi-person-circle'),
    ] },
  ],
  TRANSPORT_SPECIALIST: [
    { label: 'Điều hành', items: [
      item('/dashboard', 'Tổng quan', 'bi-grid-1x2'),
      item('/requests', 'Yêu cầu vận chuyển', 'bi-clipboard-check', 'inReview'),
      item('/trips', 'Chuyến đi', 'bi-truck'),
    ] },
    { label: 'Tài khoản', items: [
      item('/notifications', 'Thông báo', 'bi-bell'),
      item('/profile', 'Hồ sơ & cài đặt', 'bi-person-circle'),
    ] },
  ],
  FLEET_ROUTE_COORDINATOR: [
    { label: 'Điều hành', items: [
      item('/dashboard', 'Tổng quan', 'bi-grid-1x2'),
      item('/planning', 'Lập chuyến', 'bi-calendar2-plus', 'readyForPlanning'),
      item('/requests', 'Yêu cầu vận chuyển', 'bi-clipboard-check'),
      item('/trips', 'Chuyến đi & phân công', 'bi-truck'),
      item('/fleet', 'Đội xe', 'bi-truck-front'),
      item('/staff', 'Tài xế & áp tải', 'bi-people'),
      item('/handovers', 'Bàn giao', 'bi-box-arrow-in-down'),
    ] },
    { label: 'Tài khoản', items: [
      item('/notifications', 'Thông báo', 'bi-bell'),
      item('/profile', 'Hồ sơ & cài đặt', 'bi-person-circle'),
    ] },
  ],
  DRIVER_ESCORT: [
    { label: 'Chuyến đi', items: [
      item('/dashboard', 'Tổng quan', 'bi-grid-1x2'),
      item('/trips', 'Chuyến của tôi', 'bi-truck', 'assigned'),
      item('/handovers', 'Bàn giao', 'bi-box-arrow-in-down'),
    ] },
    { label: 'Tài khoản', items: [
      item('/notifications', 'Thông báo', 'bi-bell'),
      item('/profile', 'Hồ sơ & cài đặt', 'bi-person-circle'),
    ] },
  ],
};

export const PAGE_TITLES: { pattern: RegExp; title: string; parent?: { label: string; to: string } }[] = [
  { pattern: /^\/dashboard/, title: 'Tổng quan' },
  { pattern: /^\/notifications/, title: 'Thông báo' },
  { pattern: /^\/profile/, title: 'Hồ sơ & cài đặt' },
  { pattern: /^\/horses\/new/, title: 'Thêm ngựa', parent: { label: 'Ngựa', to: '/horses' } },
  { pattern: /^\/horses\/\d+/, title: 'Hồ sơ ngựa', parent: { label: 'Ngựa', to: '/horses' } },
  { pattern: /^\/horses/, title: 'Ngựa' },
  { pattern: /^\/requests\/new/, title: 'Tạo yêu cầu', parent: { label: 'Yêu cầu vận chuyển', to: '/requests' } },
  { pattern: /^\/requests\/\d+\/edit/, title: 'Chỉnh sửa yêu cầu', parent: { label: 'Yêu cầu vận chuyển', to: '/requests' } },
  { pattern: /^\/requests\/\d+/, title: 'Chi tiết yêu cầu', parent: { label: 'Yêu cầu vận chuyển', to: '/requests' } },
  { pattern: /^\/requests/, title: 'Yêu cầu vận chuyển' },
  { pattern: /^\/fleet/, title: 'Đội xe' },
  { pattern: /^\/staff/, title: 'Nhân sự vận hành' },
  { pattern: /^\/planning/, title: 'Lập chuyến' },
  { pattern: /^\/trips\/\d+/, title: 'Chi tiết chuyến', parent: { label: 'Chuyến đi', to: '/trips' } },
  { pattern: /^\/trips/, title: 'Chuyến đi' },
  { pattern: /^\/handovers\/\d+/, title: 'Biên bản bàn giao', parent: { label: 'Bàn giao', to: '/handovers' } },
  { pattern: /^\/handovers/, title: 'Bàn giao' },
];

export function notificationLink(refType?: string, refId?: number): string | undefined {
  if (!refType || !refId) return undefined;
  const targets: Record<string, string> = {
    TRANSPORTATION_REQUEST: '/requests/',
    DOCUMENT: '/documents/',
    QUOTE: '/quotes/',
    INVOICE: '/invoices/',
    TRIP: '/trips/',
    INCIDENT: '/incidents/',
    HANDOVER: '/handovers/',
    CLAIM: '/claims/',
  };
  return targets[refType] ? `${targets[refType]}${refId}` : undefined;
}
