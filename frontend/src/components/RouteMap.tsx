import { useEffect, useRef, useState, type PointerEvent as ReactPointerEvent } from 'react';
import type { RouteStop } from '../types/api';
import { StopTypeLabels, type TransportMode } from '../types/enums';
import { estimateRoute, formatMinutes } from '../utils/routeEstimate';
import { Icon } from './Icon';
import { RealMap, type VehiclePosition } from './RealMap';

/**
 * Bản đồ sơ đồ tuyến (không dùng dịch vụ bản đồ bên ngoài): chiếu tọa độ lat/lng của các điểm dừng
 * vào khung SVG. Đủ để thể hiện thứ tự điểm dừng, đoạn đã đi và vị trí hiện tại trong demo.
 */
const STOP_ICON: Record<string, { icon: string; cls: string }> = {
  PICKUP: { icon: 'bi-geo-alt-fill', cls: 'm-origin' },
  DESTINATION: { icon: 'bi-flag-fill', cls: 'm-dest' },
  BORDER: { icon: 'bi-signpost-split', cls: 'm-border' },
  CUSTOMS: { icon: 'bi-file-earmark-check', cls: 'm-border' },
  QUARANTINE: { icon: 'bi-shield-plus', cls: 'm-border' },
  REST_STOP: { icon: 'bi-cup-hot', cls: 'm-rest' },
  STABLE: { icon: 'bi-house-door', cls: 'm-rest' },
  AIRPORT: { icon: 'bi-airplane', cls: 'm-check' },
  CHECKPOINT: { icon: 'bi-check2-square', cls: 'm-check' },
};

interface RouteMapProps {
  stops: RouteStop[];
  /** Id điểm dừng hiện tại (đoạn trước đó được tô "đã đi"). */
  currentStopId?: number | null;
  /** Các điểm dừng đã hoàn thành. */
  doneStopIds?: number[];
  /** Hiển thị biểu tượng phương tiện tại điểm hiện tại. */
  showVehicle?: boolean;
  blocked?: boolean;
  height?: number;
  alternative?: RouteStop[];
  incidentStopIds?: number[];
  /** Hiện bảng tính tuyến: quãng đường + thời gian dự kiến từng đoạn. */
  estimate?: boolean;
  transportMode?: TransportMode;
  /** Giờ khởi hành (datetime-local) để hiện giờ đến dự kiến tại từng điểm dừng. */
  departure?: string;
  /** Vị trí xe (GPS/checkpoint mới nhất) – hiển thị trên bản đồ thật. */
  vehicle?: VehiclePosition | null;
  /** Mặc định mở chế độ 'real' (bản đồ thật); 'diagram' = sơ đồ minh họa. */
  defaultView?: 'real' | 'diagram';
}

const MIN_ZOOM = 1;
const MAX_ZOOM = 5;

/** Bản đồ tuyến: mặc định là bản đồ thật (OSM, kéo/phóng như Google Maps), có thể chuyển sang sơ đồ minh họa. */
export function RouteMap(props: RouteMapProps) {
  const { stops, currentStopId, doneStopIds, blocked, height = 320, alternative, incidentStopIds, estimate, transportMode = 'ROAD', departure, vehicle, defaultView = 'real' } = props;
  const [view, setView] = useState<'real' | 'diagram'>(defaultView);
  const located = stops.filter((s) => s.latitude != null && s.longitude != null);
  if (located.length < 2) return <SchematicMap {...props} />;
  const est = estimate ? estimateRoute(stops, transportMode) : null;
  return (
    <>
      <div className="ir-map-switch" role="tablist" aria-label="Kiểu bản đồ">
        <button type="button" role="tab" aria-selected={view === 'real'} className={view === 'real' ? 'is-on' : ''} onClick={() => setView('real')}><Icon name="bi-globe-asia-australia" size={14} /> Bản đồ thật</button>
        <button type="button" role="tab" aria-selected={view === 'diagram'} className={view === 'diagram' ? 'is-on' : ''} onClick={() => setView('diagram')}><Icon name="bi-diagram-3" size={14} /> Sơ đồ</button>
      </div>
      {view === 'real'
        ? <RealMap stops={stops} alternative={alternative} currentStopId={currentStopId} doneStopIds={doneStopIds} vehicle={vehicle} blocked={blocked} height={height} transportMode={transportMode} incidentStopIds={incidentStopIds} />
        : <SchematicMap {...props} estimate={false} />}
      {est && <RouteEstimatePanel est={est} departure={departure} />}
    </>
  );
}

function SchematicMap({ stops, currentStopId, doneStopIds = [], showVehicle, blocked, height = 320, alternative, incidentStopIds = [], estimate, transportMode = 'ROAD', departure }: RouteMapProps) {
  const [zoom, setZoom] = useState(1);
  const [pan, setPan] = useState({ x: 0, y: 0 });
  const frame = useRef<HTMLDivElement>(null);
  const drag = useRef<{ x: number; y: number; px: number; py: number } | null>(null);

  const clampPan = (x: number, y: number, z: number) => {
    const w = frame.current?.clientWidth ?? 0;
    const h = frame.current?.clientHeight ?? 0;
    return { x: Math.min(0, Math.max(w * (1 - z), x)), y: Math.min(0, Math.max(h * (1 - z), y)) };
  };
  /** Phóng/thu quanh một điểm (toạ độ trong khung), giữ nguyên điểm đó dưới con trỏ. */
  const zoomTo = (next: number, cx?: number, cy?: number) => {
    const z = Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, next));
    const w = frame.current?.clientWidth ?? 0;
    const h = frame.current?.clientHeight ?? 0;
    const ox = cx ?? w / 2;
    const oy = cy ?? h / 2;
    const k = z / zoom;
    setPan(clampPan(ox - (ox - pan.x) * k, oy - (oy - pan.y) * k, z));
    setZoom(z);
  };
  const reset = () => { setZoom(1); setPan({ x: 0, y: 0 }); };

  // Ctrl/⌘ + cuộn chuột để phóng to/thu nhỏ (cuộn thường vẫn cuộn trang).
  const zoomRef = useRef(zoomTo);
  zoomRef.current = zoomTo;
  useEffect(() => {
    const el = frame.current;
    if (!el) return undefined;
    const onWheel = (e: WheelEvent) => {
      if (!e.ctrlKey && !e.metaKey) return;
      e.preventDefault();
      const r = el.getBoundingClientRect();
      zoomRef.current(zoom * (e.deltaY < 0 ? 1.2 : 1 / 1.2), e.clientX - r.left, e.clientY - r.top);
    };
    el.addEventListener('wheel', onWheel, { passive: false });
    return () => el.removeEventListener('wheel', onWheel);
  });
  const onPointerDown = (e: ReactPointerEvent<HTMLDivElement>) => {
    if (zoom <= 1 || (e.target as HTMLElement).closest('.ir-map-controls')) return;
    drag.current = { x: e.clientX, y: e.clientY, px: pan.x, py: pan.y };
    e.currentTarget.setPointerCapture(e.pointerId);
  };
  const onPointerMove = (e: ReactPointerEvent<HTMLDivElement>) => {
    if (!drag.current) return;
    setPan(clampPan(drag.current.px + e.clientX - drag.current.x, drag.current.py + e.clientY - drag.current.y, zoom));
  };
  const onPointerUp = () => { drag.current = null; };

  const est = estimate ? estimateRoute(stops, transportMode) : null;
  const located = stops.filter((s) => s.latitude !== undefined && s.latitude !== null && s.longitude !== undefined && s.longitude !== null);
  const altLocated = (alternative ?? []).filter((s) => s.latitude != null && s.longitude != null);
  if (located.length < 2) {
    return (
      <div className="ir-map d-flex align-items-center justify-content-center text-center p-4" style={{ height: 160 }}>
        <span className="ir-muted app-text-sm">
          <Icon name="bi-map" /> Chưa đủ tọa độ điểm dừng để vẽ sơ đồ tuyến.
        </span>
      </div>
    );
  }
  const all = [...located, ...altLocated];
  const lats = all.map((s) => s.latitude as number);
  const lngs = all.map((s) => s.longitude as number);
  const minLat = Math.min(...lats);
  const maxLat = Math.max(...lats);
  const minLng = Math.min(...lngs);
  const maxLng = Math.max(...lngs);
  const W = 1000;
  const H = 600;
  const pad = 80;
  const spanLng = Math.max(maxLng - minLng, 0.5);
  const spanLat = Math.max(maxLat - minLat, 0.5);
  const scale = Math.min((W - pad * 2) / spanLng, (H - pad * 2) / spanLat);
  const offX = (W - spanLng * scale) / 2;
  const offY = (H - spanLat * scale) / 2;
  const project = (s: RouteStop) => ({
    x: offX + ((s.longitude as number) - minLng) * scale,
    y: H - (offY + ((s.latitude as number) - minLat) * scale),
  });
  const pts = located.map(project);
  const path = (p: { x: number; y: number }[]) => p.map((q, i) => `${i ? 'L' : 'M'}${q.x.toFixed(1)},${q.y.toFixed(1)}`).join(' ');

  const currentIdx = currentStopId ? located.findIndex((s) => s.id === currentStopId) : -1;
  const doneUntil = Math.max(currentIdx, ...located.map((s, i) => (doneStopIds.includes(s.id) ? i : -1)));

  return (
    <>
    <div className={`ir-map${zoom > 1 ? ' is-zoomed' : ''}`} style={{ height, ['--inv' as string]: String(1 / zoom) }} ref={frame}
      onPointerDown={onPointerDown} onPointerMove={onPointerMove} onPointerUp={onPointerUp} onPointerCancel={onPointerUp} onDoubleClick={(e) => { const r = e.currentTarget.getBoundingClientRect(); zoomTo(zoom * 1.6, e.clientX - r.left, e.clientY - r.top); }}>
      <div className="ir-map-inner" style={{ transform: `translate(${pan.x}px, ${pan.y}px) scale(${zoom})` }}>
      <svg className="ir-map-svg" viewBox={`0 0 ${W} ${H}`} preserveAspectRatio="xMidYMid meet" role="img" aria-label="Sơ đồ tuyến vận chuyển">
        <rect className="ir-map-land" x="0" y="0" width={W} height={H} />
        <path className="ir-map-water" d={`M0,${H - 40} C${W * 0.3},${H - 90} ${W * 0.6},${H - 10} ${W},${H - 70} L${W},${H} L0,${H} Z`} />
        {altLocated.length > 1 && (
          <g className="ir-route-alt">
            <path className="ir-route-casing" d={path(altLocated.map(project))} />
            <path className="ir-route-line" d={path(altLocated.map(project))} />
          </g>
        )}
        <g>
          <path className="ir-route-casing" d={path(pts)} />
          <path className="ir-route-line" d={path(pts)} style={{ strokeDasharray: doneUntil >= 0 ? '10 6' : undefined }} />
        </g>
        {doneUntil > 0 && (
          <g>
            <path className="ir-route-line" d={path(pts.slice(0, doneUntil + 1))} style={blocked ? { stroke: 'var(--route-emergency)' } : undefined} />
          </g>
        )}
      </svg>
      {located.map((s, i) => {
        const p = pts[i];
        const meta = STOP_ICON[s.stopType] ?? { icon: 'bi-circle-fill', cls: 'm-way' };
        const isCurrent = i === currentIdx;
        const incident = incidentStopIds.includes(s.id);
        const left = (p.x / W) * 100;
        const labelLeft = left > 70;
        return (
          <div
            key={s.id}
            className={`ir-marker ${incident ? 'm-incident' : meta.cls}${isCurrent ? ' is-live' : ''}`}
            style={{ left: `${left}%`, top: `${(p.y / H) * 100}%` }}
            title={`${s.stopOrder}. ${s.name} – ${StopTypeLabels[s.stopType]}`}
          >
            <span className="ir-marker-pin">
              <Icon name={incident ? 'bi-exclamation-triangle-fill' : meta.icon} size={13} />
            </span>
            <span className={`ir-marker-label${labelLeft ? ' is-left' : ''}`} style={{ position: 'absolute', left: labelLeft ? 'auto' : 'calc(100% + 6px)', top: '50%', transform: 'translateY(-50%)', whiteSpace: 'nowrap' }}>
              <span className="ir-marker-name">{s.name}</span>
              <span className="ir-marker-sub">{StopTypeLabels[s.stopType]}</span>
            </span>
          </div>
        );
      })}
      {showVehicle && currentIdx >= 0 && (
        <div className={`ir-marker ${blocked ? 'm-delayed' : 'm-vehicle'}`} style={{ left: `${(pts[currentIdx].x / W) * 100}%`, top: `${(pts[currentIdx].y / H) * 100 - 9}%` }} title="Vị trí hiện tại">
          <span className="ir-marker-pin">
            <Icon name="bi-truck" size={15} />
          </span>
        </div>
      )}
      </div>
      <div className="ir-map-controls" role="group" aria-label="Phóng to / thu nhỏ bản đồ">
        <button type="button" className="ir-map-btn" onClick={() => zoomTo(zoom * 1.5)} disabled={zoom >= MAX_ZOOM} aria-label="Phóng to" title="Phóng to"><Icon name="bi-plus-lg" size={16} /></button>
        <button type="button" className="ir-map-btn" onClick={() => zoomTo(zoom / 1.5)} disabled={zoom <= MIN_ZOOM} aria-label="Thu nhỏ" title="Thu nhỏ"><Icon name="bi-dash-lg" size={16} /></button>
        <button type="button" className="ir-map-btn" onClick={reset} disabled={zoom === 1 && pan.x === 0 && pan.y === 0} aria-label="Đặt lại bản đồ" title="Đặt lại"><Icon name="bi-arrows-fullscreen" size={14} /></button>
      </div>
      <span className="ir-map-zoomtag app-text-xs">{Math.round(zoom * 100)}%</span>
      <ul className="ir-map-legend app-text-xs">
        <li><span className="ir-legend-line" /> Tuyến kế hoạch</li>
        {alternative && alternative.length > 1 && <li><span className="ir-legend-line is-alt" /> Tuyến thay thế</li>}
        {doneUntil > 0 && <li><span className="ir-legend-line" style={blocked ? { borderTopColor: 'var(--route-emergency)' } : undefined} /> Đã đi qua</li>}
      </ul>
      <span className="ir-map-attrib">Sơ đồ minh họa – Ctrl + cuộn để phóng to, kéo để di chuyển</span>
    </div>
    {est && <RouteEstimatePanel est={est} departure={departure} />}
    </>
  );
}

function clock(departure: string | undefined, addMin: number): string | undefined {
  if (!departure) return undefined;
  const d = new Date(departure);
  if (Number.isNaN(d.getTime())) return undefined;
  d.setMinutes(d.getMinutes() + addMin);
  return d.toLocaleString('vi-VN', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' });
}

function RouteEstimatePanel({ est, departure }: { est: NonNullable<ReturnType<typeof estimateRoute>>; departure?: string }) {
  const eta = clock(departure, est.totalMin);
  return (
    <div className="ir-route-est">
      <div className="ir-route-est-sum">
        <div><span className="ir-overline">Quãng đường</span><b>{Math.round(est.totalKm).toLocaleString('vi-VN')} km</b></div>
        <div><span className="ir-overline">Thời gian di chuyển</span><b>{formatMinutes(est.driveMin)}</b></div>
        <div><span className="ir-overline">Thời gian dừng</span><b>{formatMinutes(est.dwellMin)}</b></div>
        <div className="is-total"><span className="ir-overline">Tổng thời gian dự kiến</span><b>{formatMinutes(est.totalMin)}</b>{eta && <small>đến khoảng {eta}</small>}</div>
      </div>
      <table className="ir-route-est-table">
        <thead><tr><th>Đoạn</th><th className="app-num">Khoảng cách</th><th className="app-num">Di chuyển</th><th className="app-num">Dừng tại điểm đến</th><th>Đến dự kiến</th></tr></thead>
        <tbody>
          {est.legs.map((l) => (
            <tr key={l.to.id}>
              <td>{l.from.name} → <b>{l.to.name}</b>{l.byAir && <span className="ir-muted"> (bay)</span>}</td>
              <td className="app-num">{Math.round(l.km).toLocaleString('vi-VN')} km</td>
              <td className="app-num">{formatMinutes(l.driveMin)}</td>
              <td className="app-num">{l.dwellMin ? formatMinutes(l.dwellMin) : '—'}</td>
              <td>{clock(departure, l.arriveAtMin) ?? `+${formatMinutes(l.arriveAtMin)}`}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="ir-muted app-text-xs" style={{ margin: 0 }}>
        Ước tính theo đường chim bay × 1,25, tốc độ trung bình 55 km/h (đường bộ chở ngựa) + thời gian dừng đã khai báo ở từng điểm. {est.skipped > 0 && `${est.skipped} điểm chưa có tọa độ nên chưa được tính. `}Không thay cho dẫn đường thực tế.
      </p>
    </div>
  );
}

