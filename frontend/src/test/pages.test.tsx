import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { AxiosError } from 'axios';
import type { Page, TripSummary } from '../types/api';
import { ToastProvider } from '../app/ToastContext';
import { makeUser, renderAt } from './utils';

import { tripApi } from '../api/endpoints';

let listOutcome: typeof tripApi.list;
vi.mock('../api/endpoints', () => ({ tripApi: { list: (params: Parameters<typeof tripApi.list>[0]) => listOutcome(params), archive: vi.fn() } }));
vi.mock('../app/AuthContext', () => ({
  useAuth: () => ({ user: makeUser('LOGISTICS_MANAGER'), initializing: false }),
  useCurrentUser: () => makeUser('LOGISTICS_MANAGER'),
}));

import { TripListPage } from '../features/trips/TripListPage';

const trip: TripSummary = {
  id: 1, tripNumber: 'TRP-2026-0001', requestId: 1, requestNumber: 'REQ-2026-0001', customerName: 'Nguyễn Văn A', routeId: 1,
  routeName: 'TP.HCM → Singapore', originLocation: 'TP.HCM', destinationLocation: 'Singapore', transportMode: 'AIR',
  plannedDeparture: '2026-11-01T08:00:00', plannedArrival: '2026-11-01T14:00:00', status: 'IN_TRANSIT', operationBlocked: true, staffNames: ['Tài xế A'],
};
const page = (content: TripSummary[]): Page<TripSummary> => ({ content, page: 0, size: 10, totalElements: content.length, totalPages: 1 });

function render() {
  return renderAt(<ToastProvider><Routes><Route path="/trips" element={<TripListPage />} /></Routes></ToastProvider>, '/trips');
}

describe('TripListPage', () => {
  beforeEach(() => { listOutcome = () => Promise.resolve(page([trip])); });

  it('hiển thị chuyến, trạng thái tiếng Việt và cảnh báo tạm dừng', async () => {
    render();
    expect(await screen.findByText('TRP-2026-0001')).toBeInTheDocument();
    expect(screen.getByText('Đang vận chuyển', { selector: 'span' })).toBeInTheDocument();
    expect(screen.getByText('Tạm dừng')).toBeInTheDocument();
    expect(screen.getByText('Nguyễn Văn A')).toBeInTheDocument();
  });

  it('Manager thấy nút xóa chuyến đã bàn giao và nút dọn hàng loạt; chuyến đang chạy không có nút xóa', async () => {
    listOutcome = () => Promise.resolve(page([trip, { ...trip, id: 2, tripNumber: 'TRP-2026-0002', status: 'DELIVERED', operationBlocked: false }]));
    render();
    expect(await screen.findByText('TRP-2026-0002')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Dọn chuyến đã hoàn tất/ })).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: /^Xóa$/ })).toHaveLength(1);
  });

  it('danh sách rỗng → trạng thái rỗng', async () => {
    listOutcome = () => Promise.resolve(page([]));
    render();
    expect(await screen.findByText('Chưa có chuyến đi')).toBeInTheDocument();
  });

  it('lọc chuyến hoàn tất và quay lại trang đầu khi lưu trữ chuyến cuối ở trang sau', async () => {
    const delivered = { ...trip, id: 2, tripNumber: 'TRP-2026-0002', status: 'DELIVERED' as const };
    const cancelled = { ...trip, id: 3, tripNumber: 'TRP-2026-0003', status: 'CANCELLED' as const };
    let archived = false;
    const list = vi.fn<typeof tripApi.list>(async (params) => {
      if (!params?.status?.includes('DELIVERED')) return page([trip]);
      if (params.page === 1) return { ...page([cancelled]), page: 1, totalPages: 2, totalElements: 11 };
      return { ...page([delivered]), totalPages: archived ? 1 : 2, totalElements: archived ? 10 : 11 };
    });
    listOutcome = list;
    vi.mocked(tripApi.archive).mockImplementationOnce(async () => {
      archived = true;
      return { archived: true };
    });

    const user = userEvent.setup();
    render();
    expect(await screen.findByText(trip.tripNumber)).toBeInTheDocument();
    expect(screen.queryByText(delivered.tripNumber)).not.toBeInTheDocument();
    await user.click(screen.getByRole('tab', { name: 'Hoàn tất / hủy' }));
    expect(await screen.findByText(delivered.tripNumber)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Trang sau' }));
    expect(await screen.findByText(cancelled.tripNumber)).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Xóa' }));
    await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Xóa chuyến' }));
    expect(await screen.findByText(delivered.tripNumber)).toBeInTheDocument();
    expect(screen.queryByText(cancelled.tripNumber)).not.toBeInTheDocument();
    expect(tripApi.archive).toHaveBeenCalledWith(cancelled.id);
    expect(list).toHaveBeenLastCalledWith(expect.objectContaining({ page: 0, status: ['DELIVERED', 'CANCELLED'] }));
  });

  it('lỗi mạng → hiển thị thông báo lỗi và nút thử lại, không lộ chi tiết kỹ thuật', async () => {
    listOutcome = () => Promise.reject(new AxiosError('Network Error'));
    render();
    expect(await screen.findByText(/Không kết nối được máy chủ/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /thử lại/i })).toBeInTheDocument();
  });
});
