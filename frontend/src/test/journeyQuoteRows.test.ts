import { expect, it } from 'vitest';
import { JOURNEY_SOURCE, journeyQuoteRows, replaceJourneyRows } from '../features/quotations/journeyQuoteRows';

it('keeps outbound and return costs separate and marks generated rows unconfirmed', () => {
  const rows = journeyQuoteRows({ total: 635, legs: [
    { leg: { from: 'A', to: 'B', distanceKm: 100, pricePerKm: 2, restCost: 15, borderCost: 30 }, distanceCost: 200, total: 245 },
    { leg: { from: 'B', to: 'A', distanceKm: 120, pricePerKm: 3, restCost: 10, borderCost: 20 }, distanceCost: 360, total: 390 },
  ] });
  expect(rows).toHaveLength(6);
  expect(rows.map((row) => row.unitPrice).reduce((a, b) => a + b, 0)).toBe(635);
  expect(rows.every((row) => !row.confirmed && row.source === JOURNEY_SOURCE)).toBe(true);
  expect(rows[0].description).toContain('A → B');
  expect(rows[3].description).toContain('B → A');
});

it('replaces earlier journey rows without duplicating or removing other charges', () => {
  const other = { category: 'HANDLING' as const, description: 'Phí cơ bản', quantity: 1, unitPrice: 25, source: 'CONFIG:BASE' };
  const old = { category: 'GROUND_TRANSPORT' as const, description: 'Chặng cũ', quantity: 1, unitPrice: 90, source: JOURNEY_SOURCE };
  const next = { category: 'GROUND_TRANSPORT' as const, description: 'Chặng mới', quantity: 1, unitPrice: 100, source: JOURNEY_SOURCE };
  const once = replaceJourneyRows([other, old], [next]);
  expect(replaceJourneyRows(once, [next])).toEqual([other, next]);
});
