import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { expect, it, vi } from 'vitest';
import { notificationApi, reportApi } from '../api/endpoints';
import { ToastProvider } from '../app/ToastContext';
import { DashboardPage } from '../features/dashboard/DashboardPage';
import { NotificationsPage } from '../features/notifications/NotificationsPage';
import { AppLayout } from '../layouts/AppLayout';
import { makeUser, renderAt } from './utils';

vi.mock('../app/AuthContext', () => ({
  useCurrentUser: () => makeUser('DRIVER_ESCORT'),
  useAuth: () => ({ logout: vi.fn() }),
}));
vi.mock('../api/endpoints', () => ({
  reportApi: { dashboard: vi.fn() },
  notificationApi: { list: vi.fn(), unreadCount: vi.fn(), readAll: vi.fn() },
}));

const dashboard = {
  role: 'DRIVER_ESCORT', greeting: 'Xin chào tài xế', chart: [], sections: [],
} as const;

it('hiển thị thẻ của tài xế và liên kết đến danh sách chuyến', async () => {
  vi.mocked(reportApi.dashboard).mockResolvedValue({
    ...dashboard, chart: [], sections: [],
    cards: [{ key: 'assigned', label: 'Chuyến được giao', value: '2', tone: 'primary' }],
  });
  renderAt(<DashboardPage />, '/dashboard');
  expect(await screen.findByRole('link', { name: /Chuyến được giao/ })).toHaveAttribute('href', '/trips');
});

it('đồng bộ số chưa đọc trên chuông và menu sau khi đánh dấu tất cả', async () => {
  let count = 2;
  vi.mocked(reportApi.dashboard).mockResolvedValue({ ...dashboard, cards: [], chart: [], sections: [] });
  vi.mocked(notificationApi.unreadCount).mockImplementation(async () => ({ count }));
  vi.mocked(notificationApi.list).mockResolvedValue({ content: [], page: 0, size: 15, totalPages: 0, totalElements: 0 });
  vi.mocked(notificationApi.readAll).mockImplementation(async () => {
    count = 0;
    return { updated: 2 };
  });
  const user = userEvent.setup();
  renderAt(
    <ToastProvider><Routes><Route element={<AppLayout />}>
      <Route path="/notifications" element={<NotificationsPage />} />
    </Route></Routes></ToastProvider>,
    '/notifications',
  );
  expect(await screen.findByRole('button', { name: 'Thông báo (2 chưa đọc)' })).toBeInTheDocument();
  expect(within(screen.getByRole('link', { name: /Thông báo.*2/ })).getByText('2')).toBeInTheDocument();

  await user.click(screen.getByRole('button', { name: 'Đánh dấu đã đọc tất cả' }));
  expect(await screen.findByRole('button', { name: 'Thông báo' })).toBeInTheDocument();
  expect(within(screen.getByRole('link', { name: 'Thông báo' })).queryByText('2')).not.toBeInTheDocument();
});
