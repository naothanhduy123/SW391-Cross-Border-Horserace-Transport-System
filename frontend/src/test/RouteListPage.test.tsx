import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { RouteSummary } from '../types/api';
import { makeUser, renderAt } from './utils';

const list = vi.fn();

vi.mock('../api/endpoints', () => ({ routeApi: { list: (...args: unknown[]) => list(...args) } }));
vi.mock('../app/AuthContext', () => ({ useCurrentUser: () => makeUser('FLEET_ROUTE_COORDINATOR') }));

import { RouteListPage } from '../features/routes/RouteListPage';

const route: RouteSummary = {
  id: 1, routeCode: 'RT-001', name: 'Hồ Chí Minh – Bangkok', originCountry: 'VN', originLocation: 'Hồ Chí Minh',
  destinationCountry: 'TH', destinationLocation: 'Bangkok', transportMode: 'ROAD', status: 'ACTIVE', stopCount: 2,
};

describe('RouteListPage', () => {
  beforeEach(() => {
    list.mockReset();
    list.mockResolvedValue([route]);
  });

  it('gửi bộ lọc quốc gia đi và đến tới API', async () => {
    const user = userEvent.setup();
    renderAt(<RouteListPage />, '/routes');
    await screen.findByText('Hồ Chí Minh – Bangkok');

    await user.selectOptions(screen.getByRole('combobox', { name: 'Nước đi' }), 'VN');
    await user.selectOptions(screen.getByRole('combobox', { name: 'Nước đến' }), 'TH');

    await waitFor(() => expect(list).toHaveBeenLastCalledWith(expect.objectContaining({ origin: 'VN', destination: 'TH' })));
  });
});
