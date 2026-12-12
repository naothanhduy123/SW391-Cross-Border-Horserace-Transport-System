import { useEffect, useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { employeeApi, requestApi, routeApi, tripApi, vehicleApi } from '../../api/endpoints';
import { toAppError } from '../../api/client';
import { useAction } from '../../hooks/useAction';
import { useAsync } from '../../hooks/useAsync';
import { Alert, AsyncView, Badge, Button, Card, Cell, ChoiceCard, DataTable, DescriptionList, EmptyState, PageHeader, RouteMap, SelectField, StatusBadge, TextAreaField, TextField } from '../../components';
import { refreshCounts } from '../../layouts/AppLayout';
import { TransportModeLabels, VehicleTypeLabels, type StaffRole } from '../../types/enums';
import type { RequestSummary } from '../../types/api';
import { countryName, formatDate, isoDateTimePlus } from '../../utils/format';
import { estimateRoute } from '../../utils/routeEstimate';
import { AvailableStaffPicker } from './AvailableStaffPicker';
import { RouteText } from '../common/bits';

/** Trip Planning: chọn yêu cầu READY_FOR_PLANNING → chọn tuyến → xe → nhân sự → tạo chuyến. */
function PlanForm({ req }: { req: RequestSummary }) {
  const navigate = useNavigate();
  const { run, busy } = useAction();
  const detail = useAsync(() => requestApi.get(req.id), [req.id]);
  const routes = useAsync(() => routeApi.list({ status: ['ACTIVE'] }), []);
  const [routeId, setRouteId] = useState<number | ''>('');
  const [dep, setDep] = useState(`${req.requestedDepartureDate}T08:00`);
  const [arr, setArr] = useState('');
  const [vehicleId, setVehicleId] = useState<number | ''>('');
  const [assign, setAssign] = useState<Record<number, StaffRole | ''>>({});
  const [instructions, setInstructions] = useState('');
  const [notes, setNotes] = useState('');
  const [errors, setErrors] = useState<Record<string, string | undefined>>({});

  useEffect(() => {
    if (dep < isoDateTimePlus(0)) setDep(isoDateTimePlus(24));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const matching = useMemo(() => (routes.data ?? []).filter((r) => r.originCountry === req.originCountry && r.destinationCountry === req.destinationCountry), [routes.data, req]);
  const route = matching.find((r) => r.id === routeId);
  const routeDetail = useAsync(() => routeApi.get(routeId as number), [routeId], routeId !== '');
  const horseCount = detail.data?.horses.length ?? req.horseCount;

  // Giờ đến dự kiến: ưu tiên tính từ các điểm dừng (quãng đường + thời gian dừng), nếu chưa đủ tọa độ thì dùng ước tính của tuyến.
  const selectedRoute = routeDetail.data?.id === routeId ? routeDetail.data : undefined;
  const computed = useMemo(() => selectedRoute ? estimateRoute(selectedRoute.stops, selectedRoute.transportMode) : null, [selectedRoute]);
  const totalMin = computed ? computed.totalMin : route?.estimatedDurationHours ? Math.round(route.estimatedDurationHours * 60) : 0;
  useEffect(() => {
    if (totalMin && dep) {
      const d = new Date(dep);
      d.setMinutes(d.getMinutes() + totalMin);
      const pad = (n: number) => String(n).padStart(2, '0');
      setArr(`${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`);
    }
  }, [route?.id, totalMin, dep]);

  const windowOk = !!dep && !!arr && arr > dep;
  // Chỉ nhân sự hợp lệ và RẢNH trong khung giờ này (không bị khóa, GPLX còn hạn, không trùng chuyến khác).
  const slot = `${dep}/${arr}`;
  const vehicleQuery = `${slot}/${horseCount}`;
  const staff = useAsync(async () => ({ slot, rows: await employeeApi.available(dep, arr) }), [slot], windowOk);
  const vehicles = useAsync(async () => ({ query: vehicleQuery, rows: await vehicleApi.available(dep, arr, Math.max(1, horseCount)) }), [vehicleQuery], windowOk);
  const staffRows = windowOk && staff.data?.slot === slot ? staff.data.rows : undefined;
  const vehicleRows = windowOk && vehicles.data?.query === vehicleQuery ? vehicles.data.rows : undefined;
  const availableIds = useMemo(() => new Set(staffRows?.map((e) => e.userId)), [staffRows]);
  // Bỏ chọn những người không còn rảnh sau khi đổi khung giờ.
  useEffect(() => {
    if (!staffRows) return;
    setAssign((x) => {
      const kept = Object.fromEntries(Object.entries(x).filter(([id]) => availableIds.has(Number(id))));
      return Object.keys(kept).length === Object.keys(x).length ? x : kept;
    });
  }, [availableIds, staffRows]);
  useEffect(() => {
    if (vehicleRows) setVehicleId((id) => id !== '' && !vehicleRows.some((v) => v.id === id) ? '' : id);
  }, [vehicleRows]);
  const chosen = Object.entries(assign).filter(([id, r]) => r && availableIds.has(Number(id))).map(([id, role]) => ({ staffId: Number(id), role: role as StaffRole }));
  const availabilityPending = windowOk && (
    staff.loading || !staffRows || !!staff.error ||
    (vehicleId !== '' && (vehicles.loading || !!vehicles.error || !vehicleRows?.some((v) => v.id === vehicleId)))
  );

  const submit = async () => {
    const errs = {
      route: !route ? 'Chọn tuyến phù hợp với lộ trình' : undefined,
      dep: !dep ? 'Chọn giờ khởi hành' : dep < isoDateTimePlus(0) ? 'Giờ khởi hành phải ở tương lai' : undefined,
      arr: !arr ? 'Chọn giờ đến dự kiến' : arr <= dep ? 'Giờ đến phải sau giờ khởi hành' : undefined,
      staff: !chosen.some((c) => c.role === 'DRIVER') ? 'Cần ít nhất một tài xế' : chosen.filter((c) => c.role === 'TEAM_LEADER').length > 1 ? 'Mỗi chuyến chỉ có một trưởng nhóm' : undefined,
    };
    setErrors(errs);
    if (Object.values(errs).some(Boolean) || availabilityPending) return;
    try {
      const t = await run(() => tripApi.create({
        requestId: req.id, routeId: routeId as number, plannedDeparture: dep, plannedArrival: arr, vehicleId: vehicleId || null,
        transportInstructions: instructions || undefined, notes: notes || undefined, staff: chosen,
      }), 'Đã tạo chuyến. Hệ thống đã kiểm tra trùng lịch và giấy phép.');
      refreshCounts();
      navigate(`/trips/${t.id}`);
    } catch (err) {
      if (toAppError(err).status === 409) {
        staff.reload();
        vehicles.reload();
      }
    }
  };
  return (
    <div className="ir-stack">
      <Card title={`Yêu cầu ${req.requestNumber}`} icon="bi-clipboard-check">
        <DescriptionList items={[
          { label: 'Khách hàng', value: req.customerName },
          { label: 'Lộ trình', value: <RouteText {...req} /> },
          { label: 'Ngày khởi hành mong muốn', value: formatDate(req.requestedDepartureDate) },
          { label: 'Ngựa', value: `${req.horseCount} con – ${req.horseNames.join(', ')}` },
          { label: 'Phương thức', value: TransportModeLabels[req.transportMode] },
        ]} />
      </Card>
      <Card title="1. Tuyến đường" icon="bi-signpost-2">
        <div className="ir-stack">
          {routes.data && matching.length === 0 && <Alert tone="warning" title="Chưa có tuyến đang dùng cho lộ trình này">Hãy tạo hoặc kích hoạt tuyến {countryName(req.originCountry)} → {countryName(req.destinationCountry)} ở mục Tuyến đường.</Alert>}
          <SelectField label="Tuyến" value={routeId} onChange={(v) => setRouteId(v ? Number(v) : '')} placeholder="Chọn tuyến…" error={errors.route} required
            options={matching.map((r) => ({ value: r.id, label: `${r.routeCode} – ${r.name}${r.alternativeOfId ? ' (thay thế)' : ''}` }))} />
          {selectedRoute && <RouteMap stops={selectedRoute.stops} height={300} estimate transportMode={selectedRoute.transportMode} departure={dep} />}
        </div>
      </Card>
      <Card title="2. Thời gian" icon="bi-clock">
        <div className="app-grid app-grid-2">
          <TextField label="Khởi hành dự kiến" type="datetime-local" value={dep} onChange={setDep} error={errors.dep} required />
          <TextField label="Đến nơi dự kiến" type="datetime-local" value={arr} onChange={setArr} error={errors.arr} required help="Tự tính theo thời gian ước tính của tuyến, có thể chỉnh." />
        </div>
      </Card>
      <Card title="3. Phương tiện" icon="bi-truck-front" subtitle={`Chỉ hiện xe sẵn sàng, đủ sức chứa (${horseCount} ngựa) và không trùng lịch.`}>
        {!windowOk ? <span className="ir-muted app-text-sm">Chọn thời gian hợp lệ để xem xe khả dụng.</span> : (
          <div className="ir-stack">
            <ChoiceCard name="vehicle" checked={vehicleId === ''} onChange={() => setVehicleId('')} title="Gán xe sau" description="Chuyến sẽ ở trạng thái chờ gán xe" />
            <AsyncView state={{ ...vehicles, data: vehicleRows }} isEmpty={(v) => v.length === 0} empty={<Alert tone="warning">Không có xe phù hợp trong khoảng thời gian này. Có thể lưu chuyến trước và gán xe sau.</Alert>}>
              {(vs) => (
                <div className="app-grid app-grid-2">
                  {vs.map((v) => (
                    <ChoiceCard key={v.id} name="vehicle" checked={vehicleId === v.id} onChange={() => setVehicleId(v.id)} title={`${v.vehicleCode} · ${v.plateNumber}`}
                      description={`${VehicleTypeLabels[v.vehicleType]} – ${v.capacityHorses} ngựa${v.climateControlled ? ' – điều hòa' : ''}`} extra={v.maintenanceDue ? <Badge tone="warning">Sắp bảo dưỡng</Badge> : undefined} />
                  ))}
                </div>
              )}
            </AsyncView>
          </div>
        )}
      </Card>
      <Card title="4. Tài xế & áp tải" icon="bi-people" subtitle="Chỉ hiện nhân sự hợp lệ và đang rảnh trong khung giờ đã chọn (người bị khóa, hết hạn giấy phép hoặc bận chuyến khác không có trong danh sách)." flush>
        {errors.staff && <div style={{ padding: '12px 16px' }}><Alert tone="error">{errors.staff}</Alert></div>}
        {!windowOk ? <div style={{ padding: '12px 16px' }}><span className="ir-muted app-text-sm">Chọn thời gian hợp lệ để xem nhân sự rảnh.</span></div> :
        <AsyncView state={{ ...staff, data: staffRows }} isEmpty={(d) => d.length === 0} empty={<EmptyState compact title="Không có nhân sự rảnh trong khung giờ này" />}>
          {(d) => <AvailableStaffPicker staff={d} assign={assign} setAssign={setAssign} />}
        </AsyncView>}
      </Card>
      <Card title="5. Hướng dẫn vận chuyển" icon="bi-chat-left-text">
        <div className="app-grid app-grid-2">
          <TextAreaField label="Hướng dẫn cho đội vận hành" value={instructions} onChange={setInstructions} rows={3} maxLength={2000} optional />
          <TextAreaField label="Ghi chú nội bộ" value={notes} onChange={setNotes} rows={3} maxLength={1000} optional />
        </div>
      </Card>
      <div className="app-row" style={{ justifyContent: 'flex-end' }}>
        <Button icon="bi-calendar2-check" onClick={submit} loading={busy} disabled={availabilityPending}>Tạo chuyến</Button>
      </div>
    </div>
  );
}

export function PlanningPage() {
  const [params, setParams] = useSearchParams();
  const selected = Number(params.get('requestId')) || undefined;
  const state = useAsync(() => requestApi.list({ status: ['READY_FOR_PLANNING', 'TRIP_PLANNED'], size: 50 }), []);
  const req = state.data?.content.find((r) => r.id === selected);
  return (
    <>
      <PageHeader title="Lập chuyến" subtitle="Chọn yêu cầu đã thanh toán cọc, rồi gán tuyến, xe và nhân sự." back={selected ? { to: '/planning', label: 'Danh sách yêu cầu' } : undefined} />
      <AsyncView state={state}>
        {(p) => req ? <PlanForm key={req.id} req={req} /> : (
          <DataTable<RequestSummary> rows={p.content} rowKey={(r) => r.id} onRowClick={(r) => setParams({ requestId: String(r.id) })}
            emptyTitle="Không có yêu cầu nào chờ lập chuyến" emptyDescription="Yêu cầu xuất hiện ở đây sau khi khách hàng chấp nhận báo giá và thanh toán cọc." emptyIcon="bi-calendar-check"
            columns={[
              { key: 'n', header: 'Yêu cầu', render: (r) => <Cell mono main={r.requestNumber} sub={r.customerName} /> },
              { key: 'r', header: 'Lộ trình', render: (r) => <RouteText compact {...r} /> },
              { key: 'h', header: 'Ngựa', render: (r) => `${r.horseCount} – ${r.horseNames.join(', ')}` },
              { key: 'd', header: 'Khởi hành', sortValue: (r) => r.requestedDepartureDate, render: (r) => formatDate(r.requestedDepartureDate) },
              { key: 's', header: 'Trạng thái', render: (r) => <StatusBadge status={r.status} /> },
            ]} />
        )}
      </AsyncView>
      {selected && !req && !state.loading && <EmptyState title="Yêu cầu này chưa sẵn sàng lập chuyến" />}
    </>
  );
}
