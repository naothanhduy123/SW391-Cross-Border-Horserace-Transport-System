import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { expect, it, vi } from 'vitest';
import { quoteApi, routeApi } from '../api/endpoints';
import { ToastProvider } from '../app/ToastContext';
import { QuoteBuilder } from '../features/quotations/QuoteBuilder';
import type { Quote } from '../types/api';
import { renderAt } from './utils';

vi.mock('../api/endpoints', () => ({ quoteApi: { pricingRates: vi.fn(), update: vi.fn() }, routeApi: { estimateJourney: vi.fn() } }));

it('prevents saving previously imported journey costs after changing a leg', async () => {
  vi.mocked(quoteApi.pricingRates).mockResolvedValue([]);
  const quote = { id: 1, currency: 'USD', items: [{ id: 1, category: 'GROUND_TRANSPORT', description: 'Chặng cũ', quantity: 1, unitPrice: 100, amount: 100, confirmed: false, source: 'CONFIG:JOURNEY_LEG' }] } as Quote;
  const user = userEvent.setup();
  renderAt(<ToastProvider><QuoteBuilder quote={quote} onSaved={vi.fn()} onCancel={vi.fn()} /></ToastProvider>);
  await user.type(screen.getByLabelText('Chặng 1: điểm đi'), 'A');
  await user.click(screen.getByRole('button', { name: 'Lưu báo giá' }));
  expect(await screen.findByText(/Dữ liệu chặng đã thay đổi/)).toBeInTheDocument();
  expect(quoteApi.update).not.toHaveBeenCalled();
  expect(routeApi.estimateJourney).not.toHaveBeenCalled();
  await waitFor(() => expect(quoteApi.pricingRates).toHaveBeenCalled());
});
