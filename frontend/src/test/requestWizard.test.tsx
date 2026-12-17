import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { expect, it, vi } from 'vitest';
import { horseApi, referenceApi, requestApi } from '../api/endpoints';
import { ToastProvider } from '../app/ToastContext';
import { RequestCreatePage } from '../features/transportation-requests/RequestWizard';
import type { RequestDetail } from '../types/api';
import { renderAt } from './utils';

vi.mock('../api/endpoints', () => ({
  horseApi: { list: vi.fn() },
  referenceApi: { stallTypes: vi.fn() },
  requestApi: { create: vi.fn(), update: vi.fn(), submit: vi.fn() },
}));
vi.mock('../layouts/AppLayout', () => ({ refreshCounts: vi.fn() }));

it('kiểm tra từng bước và dùng lại bản nháp khi gửi lại sau lỗi', async () => {
  const draft: RequestDetail = {
    id: 42, requestNumber: 'REQ-42', customerId: 1, customerName: 'Lan',
    customerEmail: 'lan@example.test', originCountry: 'VN', originAddress: 'Hà Nội',
    destinationCountry: 'TH', destinationAddress: 'Bangkok', requestedDepartureDate: '2027-01-15',
    movementType: 'TEMPORARY', purpose: 'RACING', transportMode: 'ROAD', declaredValueTotal: 100,
    status: 'DRAFT', currency: 'USD', horses: [], history: [], trips: [], allowedActions: [],
    compliance: { total: 0, approved: 0, pending: 0, missing: 0, problems: 0, complete: false },
  };
  vi.mocked(horseApi.list).mockResolvedValue({
    content: [{ id: 1, ownerId: 1, ownerName: 'Lan', registeredName: 'Silver', microchipNumber: '123456789', passportNumber: 'PS-1', status: 'ACTIVE' }],
    page: 0, size: 100, totalPages: 1, totalElements: 1,
  });
  vi.mocked(referenceApi.stallTypes).mockResolvedValue([{ id: 2, code: 'STD', name: 'Chuồng chuẩn', widthCm: 120, surcharge: 0, currency: 'USD' }]);
  vi.mocked(requestApi.create).mockResolvedValue(draft);
  vi.mocked(requestApi.update).mockResolvedValue(draft);
  vi.mocked(requestApi.submit).mockRejectedValueOnce(new Error('Tạm thời chưa gửi được')).mockResolvedValueOnce({ ...draft, status: 'SUBMITTED' });

  const user = userEvent.setup();
  renderAt(<ToastProvider><Routes>
    <Route path="/requests/new" element={<RequestCreatePage />} />
    <Route path="/requests/42" element={<h1>Yêu cầu REQ-42</h1>} />
  </Routes></ToastProvider>, '/requests/new?horseId=1');

  await user.click(await screen.findByRole('button', { name: 'Tiếp tục' }));
  expect(screen.getByText('Nhập địa điểm nhận ngựa')).toBeInTheDocument();
  await user.type(screen.getByLabelText(/^Địa điểm nhận ngựa/), 'Hà Nội');
  await user.type(screen.getByLabelText(/^Địa điểm giao ngựa/), 'Bangkok');
  await user.click(screen.getByRole('button', { name: 'Tiếp tục' }));
  await user.type(screen.getByLabelText(/^Giá trị khai báo/), '100');
  await user.click(screen.getByRole('button', { name: 'Tiếp tục' }));
  await user.click(screen.getByRole('button', { name: 'Gửi yêu cầu' }));
  expect(await screen.findByText('Tạm thời chưa gửi được')).toBeInTheDocument();
  await user.click(screen.getByRole('button', { name: 'Gửi yêu cầu' }));

  expect(await screen.findByRole('heading', { name: 'Yêu cầu REQ-42' })).toBeInTheDocument();
  expect(requestApi.create).toHaveBeenCalledOnce();
  expect(requestApi.update).toHaveBeenCalledExactlyOnceWith(42, expect.objectContaining({ originAddress: 'Hà Nội' }));
  expect(vi.mocked(requestApi.submit).mock.calls).toEqual([[42], [42]]);
});
