import type { QuoteItemInput } from '../../types/api';

export const JOURNEY_SOURCE = 'CONFIG:JOURNEY_LEG';
export type JourneyLeg = { from: string; to: string; distanceKm: number; pricePerKm: number; restCost: number; borderCost: number };
export type JourneyResult = { legs: { leg: JourneyLeg; distanceCost: number; total: number }[]; total: number };

/** New rows stay unconfirmed: an operator must review them before sending the quote. */
export function journeyQuoteRows(result: JourneyResult): QuoteItemInput[] {
  return result.legs.flatMap(({ leg, distanceCost }) => {
    const route = `${leg.from} → ${leg.to}`;
    const lines: QuoteItemInput[] = [{ category: 'GROUND_TRANSPORT', description: `Vận chuyển ${route} (${leg.distanceKm} km)`.slice(0, 255), quantity: 1, unitPrice: distanceCost, confirmed: false, source: JOURNEY_SOURCE }];
    if (leg.restCost > 0) lines.push({ category: 'SURCHARGE', description: `Nghỉ tại ${leg.to}`.slice(0, 255), quantity: 1, unitPrice: leg.restCost, confirmed: false, source: JOURNEY_SOURCE });
    if (leg.borderCost > 0) lines.push({ category: 'CUSTOMS', description: `Cửa khẩu: ${route}`.slice(0, 255), quantity: 1, unitPrice: leg.borderCost, confirmed: false, source: JOURNEY_SOURCE });
    return lines;
  });
}

export function replaceJourneyRows<T extends QuoteItemInput>(existing: T[], imported: T[]): T[] {
  return [...existing.filter((row) => row.source !== JOURNEY_SOURCE), ...imported];
}
