import { render, screen, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { QrPaymentPanel, buildQrPayload, buildTransferMemo } from '../features/payments/QrPaymentPanel';

describe('QrPaymentPanel', () => {
  it('builds a deterministic payload with amount and memo', () => {
    const memo = buildTransferMemo('INV-2026-0001', 123456789);
    expect(memo).toBe('INV20260001' + '6789');
    expect(buildQrPayload({ invoiceNumber: 'INV-2026-0001', amount: 12.5, currency: 'USD', memo })).toContain('amt=12.50');
  });
  it('renders the QR image for a valid amount', async () => {
    render(<QrPaymentPanel invoiceNumber="INV-2026-0001" amount={100} currency="USD" />);
    await waitFor(() => expect(screen.getByAltText(/Mã QR/)).toBeInTheDocument());
    expect(screen.getByText('05:00')).toBeInTheDocument();
  });
  it('asks for an amount when empty', () => {
    render(<QrPaymentPanel invoiceNumber="INV-1" currency="USD" />);
    expect(screen.getByText(/Nhập số tiền/)).toBeInTheDocument();
  });
});

