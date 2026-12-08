import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { renderAt } from './utils';

const forgot = vi.fn();
const reset = vi.fn();
vi.mock('../api/endpoints', async (orig) => {
  const m = await orig<typeof import('../api/endpoints')>();
  return { ...m, authApi: { ...m.authApi, forgotPassword: (e: string) => forgot(e), resetPassword: (t: string, p: string) => reset(t, p) } };
});

import { ForgotPasswordPage } from '../features/auth/ForgotPasswordPage';
import { ResetPasswordPage } from '../features/auth/ResetPasswordPage';

const routes = (
  <Routes>
    <Route path="/forgot-password" element={<ForgotPasswordPage />} />
    <Route path="/reset-password" element={<ResetPasswordPage />} />
    <Route path="/login" element={<div>LOGIN</div>} />
  </Routes>
);

describe('Quên mật khẩu', () => {
  beforeEach(() => {
    forgot.mockReset();
    reset.mockReset();
  });

  it('email rỗng/sai → báo lỗi, không gọi API', async () => {
    renderAt(routes, '/forgot-password');
    await userEvent.click(screen.getByRole('button', { name: /gửi liên kết/i }));
    expect(await screen.findByText('Vui lòng nhập email')).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText(/email/i), 'abc');
    await userEvent.click(screen.getByRole('button', { name: /gửi liên kết/i }));
    expect(await screen.findByText('Email không hợp lệ')).toBeInTheDocument();
    expect(forgot).not.toHaveBeenCalled();
  });

  it('gửi thành công → hiện thông báo chung; dev token hiện liên kết đặt lại', async () => {
    forgot.mockResolvedValue({ message: 'Nếu email tồn tại, đã gửi.', devResetToken: 'tok123' });
    renderAt(routes, '/forgot-password');
    await userEvent.type(screen.getByLabelText(/email/i), 'ha@irtms.vn');
    await userEvent.click(screen.getByRole('button', { name: /gửi liên kết/i }));
    expect(await screen.findByText('Nếu email tồn tại, đã gửi.')).toBeInTheDocument();
    expect(forgot).toHaveBeenCalledWith('ha@irtms.vn');
    expect(screen.getByRole('link', { name: /đặt lại mật khẩu/i })).toHaveAttribute('href', '/reset-password?token=tok123');
  });
});

describe('Đặt lại mật khẩu', () => {
  beforeEach(() => reset.mockReset());

  it('thiếu token → báo liên kết không hợp lệ', () => {
    renderAt(routes, '/reset-password');
    expect(screen.getByText('Liên kết không hợp lệ')).toBeInTheDocument();
  });

  it('mật khẩu yếu / không khớp → báo lỗi, không gọi API', async () => {
    renderAt(routes, '/reset-password?token=abc');
    await userEvent.type(screen.getByLabelText(/^mật khẩu mới/i), 'abc');
    await userEvent.click(screen.getByRole('button', { name: /đặt lại mật khẩu/i }));
    expect(await screen.findByText('Mật khẩu từ 8 đến 72 ký tự')).toBeInTheDocument();
    expect(reset).not.toHaveBeenCalled();
  });

  it('thành công → gọi API với token và hiện xác nhận', async () => {
    reset.mockResolvedValue({ message: 'ok' });
    renderAt(routes, '/reset-password?token=abc');
    await userEvent.type(screen.getByLabelText(/^mật khẩu mới/i), 'MatKhau123');
    await userEvent.type(screen.getByLabelText(/nhập lại mật khẩu/i), 'MatKhau123');
    await userEvent.click(screen.getByRole('button', { name: /đặt lại mật khẩu/i }));
    await waitFor(() => expect(reset).toHaveBeenCalledWith('abc', 'MatKhau123'));
    expect(await screen.findByText('Đã đặt lại mật khẩu')).toBeInTheDocument();
  });
});
