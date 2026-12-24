import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { routeApi } from '../../api/endpoints';
import { useCurrentUser } from '../../app/AuthContext';
import { useAction } from '../../hooks/useAction';
import { useAsync } from '../../hooks/useAsync';
import { AsyncView, Badge, Button, Card, Cell, ConfirmDialog, DataTable, DescriptionList, LinkButton, Modal, NumberField, PageHeader, RouteMap, SelectField, StatusBadge, TextAreaField, TextField, enumOptions } from '../../components';
import { RouteStatusLabels, StopTypeLabels, StopTypeValues, TransportModeLabels, type StopType } from '../../types/enums';
import type { RouteDetail, RouteStop, RouteStopPayload } from '../../types/api';
import { COUNTRY_OPTIONS, countryName, formatNumber, minutesToText } from '../../utils/format';
import { RefLink } from '../common/bits';
import { routeLegs } from './routeLegs';

const COUNTRY_OPTS = COUNTRY_OPTIONS.map((c) => ({ value: c.code, label: c.name }));

function JourneyEstimate({ route }: { route: RouteDetail }) {
  type Leg = { from: string; to: string; distanceKm?: number; pricePerKm?: number; restCost?: number; borderCost?: number };
  const [legs, setLegs] = useState<Leg[]>([{ from: route.originLocation, to: route.destinationLocation }]);
  const [result, setResult] = useState<Awaited<ReturnType<typeof routeApi.estimateJourney>> | null>(null);
  const { run, busy } = useAction();
  const [routing, setRouting] = useState(false);
  const update = (index: number, field: keyof Leg, value: string | number | undefined) => {
    setResult(null);
    setLegs((old) => old.map((leg, i) => i === index ? { ...leg, [field]: value } : leg));
  };
  const complete = legs.every((leg) => leg.from.trim() && leg.to.trim() && [leg.distanceKm, leg.pricePerKm, leg.restCost, leg.borderCost].every((n) => n != null && Number.isFinite(n) && n >= 0));
  return <Card title="Ước tính chi phí theo chặng" icon="bi-calculator" subtitle="Nhập số liệu và đơn giá thực tế cho từng chặng. Thêm chặng lượt về nếu có; kết quả chưa phải báo giá đã duyệt.">
    <div className="ir-stack">
      {route.transportMode === 'ROAD' && <Button variant="outline" loading={routing} onClick={async () => {
        setRouting(true);
        try {
          const calculated = await run(() => routeLegs(route.stops));
          setLegs(calculated.map((leg) => ({ from: leg.from, to: leg.to, distanceKm: Math.round(leg.distanceKm * 100) / 100 })));
          setResult(null);
        } finally { setRouting(false); }
      }}>Lấy quãng đường thực tế theo điểm dừng</Button>}
      {route.transportMode === 'ROAD' && <Button variant="outline" loading={routing} onClick={async () => {
        setRouting(true);
        try {
          const calculated = await run(() => routeLegs(route.stops, undefined, 'return'));
          setLegs((old) => [...old, ...calculated.map((leg) => ({ from: leg.from, to: leg.to, distanceKm: Math.round(leg.distanceKm * 100) / 100 }))]);
          setResult(null);
        } finally { setRouting(false); }
      }}>Thêm lượt về theo tuyến đường thực tế</Button>}
      {legs.map((leg, i) => <div className="app-grid app-grid-3" key={i}>
        <TextField label={`Chặng ${i + 1}: điểm đi`} value={leg.from} onChange={(v) => update(i, 'from', v)} />
        <TextField label="Điểm đến" value={leg.to} onChange={(v) => update(i, 'to', v)} />
        <NumberField label="Quãng đường" suffix="km" value={leg.distanceKm} onChange={(v) => update(i, 'distanceKm', v)} min={0} />
        <NumberField label="Đơn giá/km" value={leg.pricePerKm} onChange={(v) => update(i, 'pricePerKm', v)} min={0} />
        <NumberField label="Phí nghỉ" value={leg.restCost} onChange={(v) => update(i, 'restCost', v)} min={0} />
        <NumberField label="Phí cửa khẩu" value={leg.borderCost} onChange={(v) => update(i, 'borderCost', v)} min={0} />
        {legs.length > 1 && <Button variant="outline" onClick={() => { setLegs((old) => old.filter((_, j) => i !== j)); setResult(null); }}>Xóa chặng</Button>}
      </div>)}
      <div className="app-row"><Button variant="outline" onClick={() => { setLegs((old) => [...old, { from: old[old.length - 1].to, to: '' }]); setResult(null); }}>Thêm chặng</Button>
        <Button loading={busy} disabled={!complete} onClick={async () => { const priced = await run(() => routeApi.estimateJourney(legs as Required<Leg>[])); setResult(priced); }}>Tính ước tính</Button></div>
      {result && <div><strong>Tổng ước tính: {formatNumber(result.total, 2)}</strong>{result.legs.map((leg, i) => <div key={i}>{leg.leg.from} → {leg.leg.to}: {formatNumber(leg.total, 2)}</div>)}<small>Đơn vị tiền tệ theo đơn giá đã nhập; cần xác nhận trước khi lập báo giá.</small></div>}
    </div>
  </Card>;
}

function StopModal({ routeId, stop, onClose, onSaved }: { routeId: number; stop?: RouteStop; onClose: () => void; onSaved: () => void }) {
  const { run, busy, fieldErrors } = useAction();
  const [f, setF] = useState<RouteStopPayload>(stop ? { ...stop } : { stopType: 'CHECKPOINT', name: '' });
  const [errors, setErrors] = useState<Record<string, string | undefined>>({});
  const set = <K extends keyof RouteStopPayload>(k: K, v: RouteStopPayload[K]) => setF((x) => ({ ...x, [k]: v }));
  const submit = async () => {
    const errs = {
      name: !f.name.trim() ? 'Nhập tên điểm dừng' : undefined,
      latitude: f.latitude != null && (f.latitude < -90 || f.latitude > 90) ? 'Vĩ độ −90…90' : undefined,
      longitude: f.longitude != null && (f.longitude < -180 || f.longitude > 180) ? 'Kinh độ −180…180' : undefined,
    };
    setErrors(errs);
    if (Object.values(errs).some(Boolean)) return;
    await run(() => (stop ? routeApi.updateStop(routeId, stop.id, f) : routeApi.addStop(routeId, f)), stop ? 'Đã cập nhật điểm dừng' : 'Đã thêm điểm dừng');
    onSaved(); onClose();
  };
  const e = { ...fieldErrors, ...errors };
  return (
    <Modal open onClose={onClose} onSubmit={submit} busy={busy} size="lg" icon="bi-geo-alt" title={stop ? 'Sửa điểm dừng' : 'Thêm điểm dừng'}
      footer={<><Button variant="outline" onClick={onClose} disabled={busy}>Hủy</Button><Button type="submit" loading={busy}>Lưu</Button></>}>
      <div className="ir-stack">
        <div className="app-grid app-grid-2">
          <TextField label="Tên điểm dừng" value={f.name} onChange={(v) => set('name', v)} error={e.name} required />
          <SelectField label="Loại" value={f.stopType} onChange={(v) => set('stopType', v as StopType)} options={enumOptions(StopTypeValues, StopTypeLabels)} />
          <TextField label="Địa chỉ" value={f.address} onChange={(v) => set('address', v)} optional />
          <SelectField label="Quốc gia" value={f.country} onChange={(v) => set('country', v || undefined)} placeholder="—" options={COUNTRY_OPTS} />
          <NumberField label="Vĩ độ" value={f.latitude} onChange={(v) => set('latitude', v)} error={e.latitude} step="0.0001" />
          <NumberField label="Kinh độ" value={f.longitude} onChange={(v) => set('longitude', v)} error={e.longitude} step="0.0001" />
          <NumberField label="Đến sau (kể từ lúc khởi hành)" suffix="phút" value={f.plannedArrivalOffsetMin} onChange={(v) => set('plannedArrivalOffsetMin', v)} min={0} />
          <NumberField label="Thời gian dừng" suffix="phút" value={f.plannedDurationMin} onChange={(v) => set('plannedDurationMin', v)} min={0} />
          {!stop && <NumberField label="Vị trí trong tuyến" value={f.stopOrder} onChange={(v) => set('stopOrder', v)} min={1} help="Để trống để thêm vào cuối" />}
        </div>
        <TextAreaField label="Hướng dẫn tại điểm dừng" value={f.instructions} onChange={(v) => set('instructions', v)} rows={2} optional />
      </div>
    </Modal>
  );
}

function Detail({ r, reload }: { r: RouteDetail; reload: () => void }) {
  const user = useCurrentUser();
  const canEdit = user.role === 'FLEET_ROUTE_COORDINATOR';
  const { run } = useAction();
  const [stopModal, setStopModal] = useState<RouteStop | 'new' | null>(null);
  const [del, setDel] = useState<RouteStop | null>(null);
  const [delRoute, setDelRoute] = useState(false);
  const navigate = useNavigate();
  const [alt, setAlt] = useState<number | null>(null);
  const altDetail = useAsync(() => routeApi.get(alt as number), [alt], alt !== null);

  return (
    <>
      <PageHeader title={r.name} back={{ to: '/routes', label: 'Tuyến đường' }} subtitle={`${r.routeCode} · ${TransportModeLabels[r.transportMode]}`}
        meta={<StatusBadge status={r.status} labels={RouteStatusLabels} size="md" />}
        actions={canEdit && <><Button variant="danger-outline" icon="bi-trash" onClick={() => setDelRoute(true)}>Xóa tuyến</Button><LinkButton to={`/routes/${r.id}/edit`} variant="outline" icon="bi-pencil">Sửa tuyến</LinkButton></>} />
      <Card title="Sơ đồ tuyến" icon="bi-map" actions={r.alternatives.length > 0 && (
        <div style={{ width: 260 }}><SelectField size="sm" value={alt ?? ''} onChange={(v) => setAlt(v ? Number(v) : null)} placeholder="Hiện tuyến thay thế…" options={r.alternatives.map((a) => ({ value: a.id, label: `${a.routeCode} – ${a.name}` }))} /></div>
      )}>
        <RouteMap stops={r.stops} alternative={alt !== null ? altDetail.data?.stops : undefined} height={380} estimate transportMode={r.transportMode} />
      </Card>
      {['LOGISTICS_MANAGER', 'TRANSPORT_SPECIALIST', 'FLEET_ROUTE_COORDINATOR'].includes(user.role) && <JourneyEstimate route={r} />}
      <div className="app-grid app-grid-main">
        <Card title={`Điểm dừng (${r.stops.length})`} icon="bi-pin-map" flush actions={canEdit && <Button size="sm" icon="bi-plus-lg" onClick={() => setStopModal('new')}>Thêm điểm dừng</Button>}>
          <DataTable<RouteStop> flush dense rows={r.stops} rowKey={(s) => s.id} emptyTitle="Tuyến chưa có điểm dừng" emptyDescription="Thêm ít nhất điểm đón và điểm giao." emptyIcon="bi-pin-map"
            columns={[
              { key: 'o', header: '#', render: (s) => s.stopOrder, width: 50 },
              { key: 'n', header: 'Điểm dừng', render: (s) => <Cell main={s.name} sub={[s.address, s.country && countryName(s.country)].filter(Boolean).join(', ')} /> },
              { key: 't', header: 'Loại', render: (s) => <Badge tone="primary">{StopTypeLabels[s.stopType]}</Badge> },
              { key: 'e', header: 'Dự kiến', render: (s) => <Cell main={s.plannedArrivalOffsetMin != null ? `+${minutesToText(s.plannedArrivalOffsetMin)}` : '—'} sub={s.plannedDurationMin ? `dừng ${minutesToText(s.plannedDurationMin)}` : undefined} /> },
              ...(canEdit ? [{ key: 'a', header: '', align: 'right' as const, render: (s: RouteStop) => (
                <span className="app-row" style={{ justifyContent: 'flex-end', gap: 4 }}>
                  <Button size="sm" variant="ghost" icon="bi-pencil" aria-label={`Sửa ${s.name}`} onClick={() => setStopModal(s)} />
                  <Button size="sm" variant="ghost" icon="bi-trash" aria-label={`Xóa ${s.name}`} onClick={() => setDel(s)} />
                </span>
              ) }] : []),
            ]} />
        </Card>
        <div className="ir-stack">
          <Card title="Thông tin" icon="bi-info-circle">
            <DescriptionList columns={1} items={[
              { label: 'Từ', value: `${r.originLocation}, ${countryName(r.originCountry)}` },
              { label: 'Đến', value: `${r.destinationLocation}, ${countryName(r.destinationCountry)}` },
              { label: 'Khoảng cách', value: r.estimatedDistanceKm ? `${formatNumber(r.estimatedDistanceKm)} km` : undefined },
              { label: 'Thời gian ước tính', value: r.estimatedDurationHours ? `${formatNumber(r.estimatedDurationHours, 1)} giờ` : undefined },
              { label: 'Số chuyến đã dùng', value: r.tripCount },
              { label: 'Tuyến thay thế của', value: r.alternativeOfId ? <RefLink to={`/routes/${r.alternativeOfId}`}>{r.alternativeOfName}</RefLink> : undefined },
              { label: 'Ghi chú', value: r.notes },
            ]} />
          </Card>
          <Card title="Tuyến thay thế" icon="bi-sign-turn-right">
            {r.alternatives.length === 0 ? <span className="ir-muted app-text-sm">Chưa có tuyến thay thế. Tạo tuyến mới và chọn “Là tuyến thay thế của” tuyến này.</span> : (
              <ul style={{ margin: 0, paddingLeft: 18 }}>{r.alternatives.map((a) => <li key={a.id}><RefLink to={`/routes/${a.id}`}>{a.routeCode}</RefLink> {a.name}</li>)}</ul>
            )}
          </Card>
        </div>
      </div>
      {stopModal && <StopModal routeId={r.id} stop={stopModal === 'new' ? undefined : stopModal} onClose={() => setStopModal(null)} onSaved={reload} />}
      <ConfirmDialog open={delRoute} onClose={() => setDelRoute(false)} tone="error" title="Xóa tuyến này?" confirmLabel="Xóa tuyến"
        message="Tuyến chưa từng dùng sẽ bị xóa hẳn cùng các điểm dừng. Tuyến đã dùng cho chuyến (hoặc là tuyến thay thế của tuyến khác) sẽ chuyển sang 'Ngừng dùng' để giữ lịch sử. Không xóa được khi còn chuyến chưa kết thúc."
        onConfirm={async () => { const res = await run(() => routeApi.remove(r.id), (x) => (x.archived ? 'Tuyến đã dùng nên được chuyển sang Ngừng dùng' : 'Đã xóa tuyến')); if (res?.archived) { reload(); } else { navigate('/routes'); } }} />
      <ConfirmDialog open={!!del} onClose={() => setDel(null)} tone="error" title="Xóa điểm dừng?" message={del ? `Điểm dừng “${del.name}” sẽ bị xóa khỏi tuyến.` : undefined} confirmLabel="Xóa"
        onConfirm={async () => { if (del) { await run(() => routeApi.deleteStop(r.id, del.id), 'Đã xóa điểm dừng'); reload(); } }} />
    </>
  );
}

export function RouteDetailPage() {
  const id = Number(useParams().id);
  const state = useAsync(() => routeApi.get(id), [id]);
  return <AsyncView state={state}>{(r) => <Detail r={r} reload={state.reload} />}</AsyncView>;
}
