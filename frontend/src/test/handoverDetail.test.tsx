import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { expect, it, vi } from 'vitest';
import { handoverApi } from '../api/endpoints';
import { ToastProvider } from '../app/ToastContext';
import { HandoverDetailPage } from '../features/handovers/HandoverDetailPage';
import { refreshCounts } from '../layouts/AppLayout';
import type { Handover } from '../types/api';
import { makeUser, renderAt } from './utils';

vi.mock('../api/endpoints', () => ({ handoverApi: { get: vi.fn(), confirm: vi.fn() } }));
vi.mock('../app/AuthContext', () => ({ useAuth: () => ({ user: makeUser('CUSTOMER') }) }));
vi.mock('../layouts/AppLayout', () => ({ refreshCounts: vi.fn() }));

it('cập nhật biên bản và trạng thái chuyến theo phản hồi xác nhận', async () => {
  const handover: Handover = {
    id: 7, handoverNumber: 'BG-07', tripId: 4, tripNumber: 'TRP-04', tripStatus: 'HANDOVER_PENDING',
    requestId: 2, requestNumber: 'REQ-02', horseId: 1, horseName: 'Silver',
    microchipNumber: '123456789', destination: 'Điểm giao', handoverTime: '2026-12-15T10:00:00',
    receiverName: 'Lan', condition: 'GOOD', documentsHandedOver: true, status: 'PENDING_CONFIRMATION',
    createdBy: 'Tài xế', evidence: [], allowedActions: ['CONFIRM', 'DISPUTE'],
  };
  vi.mocked(handoverApi.get).mockResolvedValue(handover);
  vi.mocked(handoverApi.confirm).mockResolvedValue({
    ...handover, status: 'CONFIRMED', tripStatus: 'DELIVERED', confirmedBy: 'Lan',
    confirmedAt: '2026-12-15T10:05:00', allowedActions: [],
  });

  const user = userEvent.setup();
  renderAt(
    <ToastProvider><Routes><Route path="/handovers/:id" element={<HandoverDetailPage />} /></Routes></ToastProvider>,
    '/handovers/7',
  );
  await user.click(await screen.findByRole('button', { name: 'Xác nhận đã nhận ngựa' }));
  await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Xác nhận' }));

  expect(await screen.findByText('Đã xác nhận bàn giao', { selector: '.ir-alert-title' })).toBeInTheDocument();
  expect(screen.getByText('Đã giao', { exact: true })).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Xác nhận đã nhận ngựa' })).not.toBeInTheDocument();
  expect(handoverApi.confirm).toHaveBeenCalledWith(7, true, undefined);
  expect(refreshCounts).toHaveBeenCalledOnce();
});
