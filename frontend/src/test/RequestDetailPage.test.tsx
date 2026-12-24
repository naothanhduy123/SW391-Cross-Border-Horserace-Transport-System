import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { expect, it, vi } from 'vitest';
import { requestApi } from '../api/endpoints';
import { ToastProvider } from '../app/ToastContext';
import { RequestDetailPage } from '../features/transportation-requests/RequestDetailPage';
import type { RequestDetail } from '../types/api';
import { makeUser, renderAt } from './utils';

vi.mock('../api/endpoints', () => ({
  requestApi: { get: vi.fn(), approve: vi.fn(), reject: vi.fn(), requestInformation: vi.fn() },
  complianceApi: {},
}));
vi.mock('../app/AuthContext', () => ({
  useCurrentUser: () => makeUser('LOGISTICS_MANAGER'),
}));
vi.mock('../layouts/AppLayout', () => ({ refreshCounts: vi.fn() }));

const request: RequestDetail = {
  id: 1, requestNumber: 'REQ-2026-001', customerId: 2, customerName: 'Khách hàng',
  customerEmail: 'customer@example.test', originCountry: 'VN', originAddress: 'Hà Nội',
  destinationCountry: 'SG', destinationAddress: 'Singapore', requestedDepartureDate: '2026-12-15',
  movementType: 'PERMANENT', purpose: 'COMPETITION', transportMode: 'AIR',
  declaredValueTotal: 0, currency: 'VND', status: 'PENDING_MANAGER_APPROVAL',
  horses: [], history: [], trips: [], allowedActions: [],
  compliance: { total: 0, approved: 0, pending: 0, missing: 0, problems: 0, complete: true },
};

it('phê duyệt không bắt buộc ghi chú', async () => {
  vi.mocked(requestApi.get).mockResolvedValue({ ...request, allowedActions: ['APPROVE'] });
  vi.mocked(requestApi.approve).mockResolvedValue(request);
  const user = userEvent.setup();
  renderAt(<ToastProvider><Routes><Route path="/requests/:id" element={<RequestDetailPage />} /></Routes></ToastProvider>, '/requests/1');
  await user.click(await screen.findByRole('button', { name: 'Phê duyệt' }));
  await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Phê duyệt' }));
  expect(requestApi.approve).toHaveBeenCalledWith(1, undefined);
});

it.each([
  { action: 'REJECT', button: 'Từ chối', confirm: 'Từ chối', field: /Lý do từ chối/, submit: requestApi.reject },
  { action: 'REQUEST_INFORMATION', button: 'Yêu cầu bổ sung', confirm: 'Gửi yêu cầu bổ sung', field: /Nội dung cần bổ sung/, submit: requestApi.requestInformation },
])('$action yêu cầu lý do trước khi gọi API', async ({ action, button, confirm, field, submit }) => {
  vi.mocked(requestApi.get).mockResolvedValue({ ...request, allowedActions: [action] });
  vi.mocked(submit).mockResolvedValue(request);
  const user = userEvent.setup();
  renderAt(
    <ToastProvider><Routes><Route path="/requests/:id" element={<RequestDetailPage />} /></Routes></ToastProvider>,
    '/requests/1',
  );

  await user.click(await screen.findByRole('button', { name: button }));
  const dialog = within(screen.getByRole('dialog'));
  const confirmButton = dialog.getByRole('button', { name: confirm });
  await user.click(confirmButton);
  expect(submit).not.toHaveBeenCalled();

  await user.type(dialog.getByLabelText(field), '  Đã kiểm tra hồ sơ  ');
  await user.click(confirmButton);
  expect(submit).toHaveBeenCalledExactlyOnceWith(1, 'Đã kiểm tra hồ sơ');
});
