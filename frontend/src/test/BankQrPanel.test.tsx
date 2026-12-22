import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import { BankQrPanel } from '../features/payments/BankQrPanel';
import { DEMO_BANK } from '../features/payments/vietQr';

describe('BankQrPanel', () => {
  it('hiển thị QR ngân hàng demo với số tiền 1–2 nghìn đồng và nội dung chuyển khoản', async () => {
    const onMemo = vi.fn();
    render(<BankQrPanel invoiceNumber="INV-2026-0001" amount={1500} currency="USD" onMemoChange={onMemo} />);
    await waitFor(() => expect(screen.getByAltText('Mã QR chuyển khoản demo')).toBeInTheDocument());
    expect(screen.getByText(DEMO_BANK.accountNo)).toBeInTheDocument();
    expect(screen.getAllByText(/2\.000 VND/).length).toBeGreaterThanOrEqual(2);
    expect(onMemo).toHaveBeenCalledWith(expect.stringMatching(/^INV20260001\d{4}$/));
    expect(screen.getByText(/Chế độ DEMO/)).toBeInTheDocument();
  });

  it('chưa có số tiền thì không tạo mã', () => {
    render(<BankQrPanel invoiceNumber="INV-2026-0001" amount={undefined} currency="USD" />);
    expect(screen.getByText('Nhập số tiền để tạo mã')).toBeInTheDocument();
  });
});
