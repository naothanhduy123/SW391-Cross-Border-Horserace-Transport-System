import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { expect, it, vi } from 'vitest';
import { employeeApi, vehicleApi } from '../api/endpoints';
import { ToastProvider } from '../app/ToastContext';
import { FleetPage } from '../features/fleet/FleetPage';
import { StaffPage } from '../features/fleet/StaffPage';
import type { Employee, Vehicle } from '../types/api';
import { makeUser, renderAt } from './utils';

vi.mock('../api/endpoints', () => ({
  employeeApi: { list: vi.fn(), setEnabled: vi.fn() },
  vehicleApi: { list: vi.fn() },
}));
vi.mock('../app/AuthContext', () => ({ useCurrentUser: () => makeUser('LOGISTICS_MANAGER') }));

it('lọc theo vai trò trên chuyến và làm mới trạng thái sau khi khóa nhân viên', async () => {
  const driver: Employee = {
    userId: 2, fullName: 'Nguyễn Văn Lái', email: 'driver@example.test', role: 'DRIVER_ESCORT',
    staffRole: 'DRIVER', enabled: true, activeAssignments: 0, airEscortCertified: false,
  };
  const escort: Employee = { ...driver, userId: 3, fullName: 'Trần Văn Áp Tải', staffRole: 'ESCORT' };
  let employees = [driver, escort];
  vi.mocked(employeeApi.list).mockImplementation(async () => employees);
  vi.mocked(employeeApi.setEnabled).mockImplementation(async () => {
    const locked = { ...driver, enabled: false };
    employees = [locked, escort];
    return locked;
  });

  const user = userEvent.setup();
  renderAt(<ToastProvider><StaffPage /></ToastProvider>);
  expect(await screen.findByText(escort.fullName)).toBeInTheDocument();
  await user.selectOptions(screen.getByRole('combobox', { name: 'Vai trò trên chuyến' }), 'DRIVER');
  expect(screen.queryByText(escort.fullName)).not.toBeInTheDocument();
  const row = within(screen.getByRole('row', { name: /Nguyễn Văn Lái/ }));
  await user.click(row.getByRole('button', { name: 'Khóa' }));
  expect(employeeApi.setEnabled).toHaveBeenCalledWith(2, false);
  expect(await row.findByRole('button', { name: 'Mở khóa' })).toBeInTheDocument();
});

it('hiện cảnh báo bảo dưỡng và giới hạn thao tác sửa đội xe theo vai trò', async () => {
  const vehicle: Vehicle = {
    id: 1, vehicleCode: 'HT-01', plateNumber: '51A-12345', vehicleType: 'HORSE_TRUCK',
    capacityHorses: 2, status: 'AVAILABLE', climateControlled: true,
    cameraMonitoring: false, archived: false, maintenanceDue: true, upcomingTrips: [],
  };
  vi.mocked(vehicleApi.list).mockResolvedValue([vehicle]);
  const user = userEvent.setup();
  renderAt(<ToastProvider><FleetPage /></ToastProvider>);

  expect(await screen.findByText('Đến hạn')).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Thêm phương tiện' })).not.toBeInTheDocument();
  await user.click(screen.getByRole('row', { name: /HT-01/ }));
  const detail = within(screen.getByRole('dialog'));
  expect(detail.getByText('Đến hạn bảo dưỡng')).toBeInTheDocument();
  expect(detail.queryByRole('button', { name: 'Sửa' })).not.toBeInTheDocument();
});
