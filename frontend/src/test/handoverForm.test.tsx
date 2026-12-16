import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { expect, it, vi } from 'vitest';
import { handoverApi } from '../api/endpoints';
import { ToastProvider } from '../app/ToastContext';
import { HandoverFormModal } from '../features/handovers/HandoverFormModal';
import { renderAt } from './utils';

vi.mock('../api/endpoints', () => ({ handoverApi: { create: vi.fn() } }));

it('yêu cầu tên người nhận và cho lưu khi bỏ trống số liên hệ', async () => {
  const user = userEvent.setup();
  const onDone = vi.fn();
  renderAt(
    <ToastProvider>
      <HandoverFormModal open onClose={() => undefined} onDone={onDone} trip={{
        id: 4, destinationAddress: 'Điểm giao',
        horses: [{ horseId: 7, name: 'Silver', microchipNumber: '123456789', stallTypeName: 'Chuồng', stallWidthCm: 120, preCheckDone: true, arrivalCheckDone: true }],
      }} />
    </ToastProvider>,
  );

  const submit = screen.getByRole('button', { name: 'Lập biên bản' });
  await user.click(submit);
  expect(screen.getByText('Nhập tên người nhận')).toBeInTheDocument();
  expect(handoverApi.create).not.toHaveBeenCalled();
  await user.type(screen.getByLabelText(/^Người nhận/), 'Lan');
  await user.click(submit);
  expect(handoverApi.create).toHaveBeenCalledWith(expect.objectContaining({ horseId: 7, receiverName: 'Lan', receiverContact: undefined }));
  expect(onDone).toHaveBeenCalledOnce();
});
