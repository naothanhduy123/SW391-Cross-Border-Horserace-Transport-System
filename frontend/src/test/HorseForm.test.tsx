import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AxiosError, type AxiosResponse } from 'axios';
import { Route, Routes } from 'react-router-dom';
import { expect, it, vi } from 'vitest';
import { horseApi } from '../api/endpoints';
import { ToastProvider } from '../app/ToastContext';
import { HorseCreatePage } from '../features/horses/HorseForm';
import { renderAt } from './utils';

vi.mock('../api/endpoints', () => ({ horseApi: { create: vi.fn() }, referenceApi: { stallRecommendation: vi.fn().mockRejectedValue(new Error('Không có dữ liệu')) } }));

it('giữ dữ liệu khi lưu lỗi, cho sửa và quay lại danh sách sau khi lưu thành công', async () => {
  const create = vi.mocked(horseApi.create);
  create.mockRejectedValueOnce(new AxiosError('Invalid data', undefined, undefined, undefined, {
    status: 400,
    data: { fieldErrors: [{ field: 'microchipNumber', message: 'Microchip đã tồn tại' }] },
  } as AxiosResponse)).mockResolvedValueOnce({
    id: 1, ownerId: 1, ownerName: 'Khách hàng', registeredName: 'Silver Arrow',
    microchipNumber: '1234567890', passportNumber: 'PAS-01', status: 'ACTIVE',
  });

  const user = userEvent.setup();
  renderAt(
    <ToastProvider>
      <Routes>
        <Route path="/horses/new" element={<HorseCreatePage />} />
        <Route path="/horses/:id" element={<h1>Hồ sơ ngựa</h1>} />
      </Routes>
    </ToastProvider>,
    '/horses/new',
  );

  const name = screen.getByLabelText(/Tên đăng ký/);
  const microchip = screen.getByLabelText(/Số microchip/);
  const submit = screen.getByRole('button', { name: 'Thêm ngựa' });
  await user.click(submit);
  expect(screen.getByText('Vui lòng nhập tên đăng ký')).toBeInTheDocument();
  expect(create).not.toHaveBeenCalled();

  await user.type(name, 'Silver Arrow');
  await user.type(microchip, '123456789');
  await user.type(screen.getByLabelText(/Số hộ chiếu ngựa/), 'PAS-01');
  await user.type(screen.getByLabelText(/Chiều cao/), '160');
  await user.type(screen.getByLabelText(/Cân nặng/), '500');
  await user.click(submit);
  expect(await screen.findByText('Microchip đã tồn tại', { exact: true })).toBeInTheDocument();
  expect(name).toHaveValue('Silver Arrow');

  await user.type(microchip, '0');
  expect(screen.queryByText('Microchip đã tồn tại', { exact: true })).not.toBeInTheDocument();
  await user.click(submit);
  expect(await screen.findByRole('heading', { name: 'Hồ sơ ngựa' })).toBeInTheDocument();
  expect(create).toHaveBeenLastCalledWith(expect.objectContaining({ microchipNumber: '1234567890' }));
});
