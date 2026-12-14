import { expect, it } from 'vitest';
import { vehiclePosition } from '../features/tracking/TrackingPanel';
import type { Tracking } from '../types/api';

it('đặt xe tại sự kiện mới nhất có tọa độ dù API trả sự kiện sai thứ tự', () => {
  const event = { eventType: 'LOCATION_UPDATE', tripStatus: 'IN_TRANSIT', recordedBy: 'Tài xế' } as const;
  const tracking: Tracking = {
    tripId: 1, tripNumber: 'TRP-01', status: 'IN_TRANSIT', progressPercent: 50,
    plannedArrival: '', estimatedArrival: '', totalDelayMinutes: 0, operationBlocked: false, stops: [],
    events: [
      { ...event, id: 2, eventTime: '2026-12-13T10:00:00', location: 'Điểm B', latitude: 11, longitude: 106 },
      { ...event, id: 3, eventTime: '2026-12-13T11:00:00' },
      { ...event, id: 1, eventTime: '2026-12-13T09:00:00', latitude: 10, longitude: 106 },
    ],
  };
  expect(vehiclePosition(tracking)).toMatchObject({ label: 'Điểm B', lat: 11, lng: 106 });
});
