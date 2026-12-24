import { afterEach, expect, it, vi } from 'vitest';
import { routeLegs } from '../features/routes/routeLegs';
import type { RouteStop } from '../types/api';

const stop = (id: number, name: string, lat?: number, lng?: number): RouteStop => ({
  id, stopOrder: id, stopType: 'CHECKPOINT', name, latitude: lat, longitude: lng,
});
afterEach(() => vi.unstubAllGlobals());

it('uses OSRM road legs in stop order', async () => {
  const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ code: 'Ok', routes: [{ legs: [{ distance: 12500, duration: 1200 }] }] }) });
  vi.stubGlobal('fetch', fetchMock);
  await expect(routeLegs([stop(2, 'B', 11, 106), stop(1, 'A', 10, 105)])).resolves.toEqual([
    { from: 'A', to: 'B', distanceKm: 12.5, durationMinutes: 20 },
  ]);
  expect(fetchMock.mock.calls[0][0]).toContain('105,10;106,11');
});

it('does not invent distances when coordinates or routes are missing', async () => {
  await expect(routeLegs([stop(1, 'A'), stop(2, 'B', 11, 106)])).rejects.toThrow('tọa độ');
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true, json: async () => ({ code: 'NoRoute', routes: [] }) }));
  await expect(routeLegs([stop(1, 'A', 10, 105), stop(2, 'B', 11, 106)])).rejects.toThrow('Không tìm được tuyến');
});

it('requests the return direction separately instead of reusing outbound distance', async () => {
  const fetchMock = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ code: 'Ok', routes: [{ legs: [{ distance: 15000, duration: 1500 }] }] }) });
  vi.stubGlobal('fetch', fetchMock);
  await expect(routeLegs([stop(1, 'A', 10, 105), stop(2, 'B', 11, 106)], undefined, 'return')).resolves.toEqual([
    { from: 'B', to: 'A', distanceKm: 15, durationMinutes: 25 },
  ]);
  expect(fetchMock.mock.calls[0][0]).toContain('106,11;105,10');
});
