import { AxiosError, type AxiosAdapter } from 'axios';
import { afterEach, expect, it, vi } from 'vitest';
import { getToken, http, setToken, toAppError, UNAUTHORIZED_EVENT } from '../api/client';

function rejectWith(status: number, beforeResponse?: () => void): AxiosAdapter {
  return async (config) => {
    beforeResponse?.();
    throw new AxiosError('API error', undefined, config, undefined, {
      config, status, statusText: '', headers: {}, data: {},
    });
  };
}

afterEach(() => {
  setToken(null);
  vi.restoreAllMocks();
});

it('xóa token và báo hết phiên khi API trả 401 cho phiên hiện tại', async () => {
  const dispatch = vi.spyOn(window, 'dispatchEvent');
  setToken('active-session');
  const adapter: AxiosAdapter = (config) => {
    expect(config.headers.get('Authorization')).toBe('Bearer active-session');
    return rejectWith(401)(config);
  };

  await expect(http.get('/auth/me', { adapter })).rejects.toMatchObject({ status: 401 });
  expect(getToken()).toBeNull();
  expect(dispatch).toHaveBeenCalledWith(expect.objectContaining({ type: UNAUTHORIZED_EVENT }));
});

it('giữ phiên mới khi phản hồi 401 thuộc phiên cũ hoặc request chưa đăng nhập', async () => {
  const dispatch = vi.spyOn(window, 'dispatchEvent');
  for (const previousToken of ['old-session', null]) {
    setToken(previousToken);
    const adapter = rejectWith(401, () => setToken('new-session'));

    await expect(http.get('/auth/me', { adapter })).rejects.toMatchObject({ status: 401 });
    expect(getToken()).toBe('new-session');
  }
  expect(dispatch).not.toHaveBeenCalled();
});

it('hiển thị lỗi phân quyền 403 và giữ phiên hiện tại', async () => {
  setToken('active-session');

  await expect(http.get('/auth/me', { adapter: rejectWith(403) }).catch(toAppError)).resolves.toMatchObject({
    status: 403,
    message: 'Bạn không có quyền thực hiện thao tác này',
  });
  expect(getToken()).toBe('active-session');
});
