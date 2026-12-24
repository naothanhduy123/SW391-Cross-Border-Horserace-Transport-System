import type { RouteStop } from '../../types/api';

export interface RoutedLeg { from: string; to: string; distanceKm: number; durationMinutes: number }

/** OSRM returns road distances for the supplied, explicitly ordered stops. */
export async function routeLegs(stops: RouteStop[], signal?: AbortSignal, direction: 'outbound' | 'return' = 'outbound'): Promise<RoutedLeg[]> {
  const ordered = [...stops].sort((a, b) => a.stopOrder - b.stopOrder);
  if (direction === 'return') ordered.reverse();
  if (ordered.length < 2 || ordered.some((s) => s.latitude == null || s.longitude == null)) {
    throw new Error('Cần ít nhất hai điểm dừng và tọa độ đầy đủ cho mọi điểm.');
  }
  const coordinates = ordered.map((s) => `${s.longitude},${s.latitude}`).join(';');
  const base = (import.meta.env.VITE_OSRM_URL as string | undefined) ?? 'https://router.project-osrm.org';
  const response = await fetch(`${base}/route/v1/driving/${coordinates}?overview=false&steps=false`, { signal });
  if (!response.ok) throw new Error('Dịch vụ định tuyến không phản hồi; vui lòng thử lại.');
  const data = await response.json() as { code?: string; routes?: { legs?: { distance: number; duration: number }[] }[] };
  const legs = data.routes?.[0]?.legs;
  if (data.code !== 'Ok' || !legs || legs.length !== ordered.length - 1 || legs.some((leg) => !Number.isFinite(leg.distance) || leg.distance < 0 || !Number.isFinite(leg.duration) || leg.duration < 0)) {
    throw new Error('Không tìm được tuyến đường hợp lệ cho các điểm đã chọn.');
  }
  return legs.map((leg, i) => ({ from: ordered[i].name, to: ordered[i + 1].name, distanceKm: leg.distance / 1000, durationMinutes: leg.duration / 60 }));
}
