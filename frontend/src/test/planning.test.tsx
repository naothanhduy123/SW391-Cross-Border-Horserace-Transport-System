import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AxiosError, type AxiosResponse } from 'axios';
import { expect, it, vi } from 'vitest';
import { employeeApi, requestApi, routeApi, tripApi, vehicleApi } from '../api/endpoints';
import { ToastProvider } from '../app/ToastContext';
import { PlanningPage } from '../features/trips/PlanningPage';
import { isoDatePlus } from '../utils/format';
import { renderAt } from './utils';

vi.mock('../api/endpoints', () => ({
  requestApi: { list: vi.fn(), get: vi.fn() },
  routeApi: { list: vi.fn(), get: vi.fn() },
  employeeApi: { available: vi.fn() },
  vehicleApi: { available: vi.fn() },
  tripApi: { create: vi.fn() },
}));
vi.mock('../layouts/AppLayout', () => ({ refreshCounts: vi.fn() }));

it('yêu cầu tài xế và tải lại khả dụng khi API báo trùng lịch', async () => {
  vi.mocked(requestApi.list).mockResolvedValue({
    page: 0, size: 50, totalElements: 1, totalPages: 1,
    content: [{
      id: 2, requestNumber: 'REQ-02', customerId: 1, customerName: 'Lan',
      originCountry: 'VN', originAddress: 'Hà Nội', destinationCountry: 'SG', destinationAddress: 'Singapore',
      requestedDepartureDate: isoDatePlus(7), movementType: 'PERMANENT', purpose: 'COMPETITION',
      transportMode: 'AIR', status: 'READY_FOR_PLANNING', horseCount: 1, horseNames: ['Silver'],
      declaredValueTotal: 0, currency: 'VND',
    }],
  });
  vi.mocked(requestApi.get).mockRejectedValue(new Error('Dùng số ngựa từ danh sách'));
  vi.mocked(routeApi.list).mockResolvedValue([{
    id: 4, routeCode: 'R-04', name: 'Hà Nội – Singapore', originCountry: 'VN', originLocation: 'Hà Nội',
    destinationCountry: 'SG', destinationLocation: 'Singapore', transportMode: 'AIR',
    estimatedDurationHours: 3, status: 'ACTIVE', stopCount: 0,
  }]);
  vi.mocked(routeApi.get).mockRejectedValue(new Error('Dùng thời lượng từ danh sách tuyến'));
  vi.mocked(vehicleApi.available).mockResolvedValue([]);
  vi.mocked(employeeApi.available).mockResolvedValueOnce([{
    userId: 9, email: 'driver@example.test', fullName: 'Tài xế Minh', role: 'DRIVER_ESCORT',
    staffRole: 'DRIVER', enabled: true, activeAssignments: 0, airEscortCertified: false,
  }]).mockResolvedValue([]);
  vi.mocked(tripApi.create).mockRejectedValueOnce(new AxiosError('Conflict', undefined, undefined, undefined, {
    status: 409, data: { message: 'Tài xế đã có chuyến trùng lịch' },
  } as AxiosResponse));

  const user = userEvent.setup();
  renderAt(<ToastProvider><PlanningPage /></ToastProvider>, '/planning?requestId=2');
  await screen.findByRole('option', { name: /R-04/ });
  await user.selectOptions(screen.getByLabelText(/^Tuyến/), '4');
  const driver = await screen.findByRole('combobox', { name: 'Phân công Tài xế Minh' });
  const create = screen.getByRole('button', { name: 'Tạo chuyến' });

  await user.click(create);
  expect(screen.getByText('Cần ít nhất một tài xế')).toBeInTheDocument();
  expect(tripApi.create).not.toHaveBeenCalled();
  await user.selectOptions(driver, 'DRIVER');
  await user.click(create);
  expect(await screen.findByText('Tài xế đã có chuyến trùng lịch')).toBeInTheDocument();
  expect(await screen.findByText('Không có nhân sự rảnh trong khung giờ này')).toBeInTheDocument();
  expect(tripApi.create).toHaveBeenCalledExactlyOnceWith(expect.objectContaining({
    requestId: 2, routeId: 4, staff: [{ staffId: 9, role: 'DRIVER' }],
  }));
  expect(employeeApi.available).toHaveBeenCalledTimes(2);
});
