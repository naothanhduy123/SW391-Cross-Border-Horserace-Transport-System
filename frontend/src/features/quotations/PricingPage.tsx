import { useState } from 'react';
import { quoteApi } from '../../api/endpoints';
import { useAction } from '../../hooks/useAction';
import { useAsync } from '../../hooks/useAsync';
import { Button, Cell, DataTable, Modal, NumberField, PageHeader, SelectField, StatusBadge, TextField, enumOptions } from '../../components';
import {
  CostCategoryLabels, CostCategoryValues, PricingUnitLabels, PricingUnitValues, TransportModeLabels, TransportModeValues,
  type CostCategory, type PricingUnit, type TransportMode,
} from '../../types/enums';
import type { PricingRate, PricingRatePayload } from '../../types/api';
import { countryName, formatMoney } from '../../utils/format';

const blank = (): PricingRatePayload => ({ code: '', category: 'GROUND_TRANSPORT', description: '', unit: 'PER_TRIP', unitPrice: 0, currency: 'USD', transportMode: null, destinationCountry: null, active: true });

/** Thêm/sửa một dòng bảng giá (Manager). */
function RateForm({ id, initial, onClose, onSaved }: { id?: number; initial: PricingRatePayload; onClose: () => void; onSaved: () => void }) {
  const { run, busy, fieldErrors } = useAction();
  const [f, setF] = useState(initial);
  const [errors, setErrors] = useState<Record<string, string | undefined>>({});
  const set = <K extends keyof PricingRatePayload>(k: K, v: PricingRatePayload[K]) => setF((x) => ({ ...x, [k]: v }));
  const submit = async () => {
    const errs = {
      code: !f.code.trim() ? 'Nhập mã đơn giá' : undefined,
      description: !f.description.trim() ? 'Nhập tên hạng mục' : undefined,
      unitPrice: f.unitPrice == null || f.unitPrice < 0 ? 'Đơn giá phải từ 0 trở lên' : undefined,
      currency: f.currency.trim().length !== 3 ? 'Mã tiền tệ gồm 3 ký tự (USD, VND…)' : undefined,
      destinationCountry: f.destinationCountry && f.destinationCountry.trim().length !== 2 ? 'Mã quốc gia gồm 2 ký tự (SG, HK…)' : undefined,
    };
    setErrors(errs);
    if (Object.values(errs).some(Boolean)) return;
    const body = { ...f, transportMode: f.transportMode || null, destinationCountry: f.destinationCountry?.trim() || null };
    await run(() => (id ? quoteApi.updatePricingRate(id, body) : quoteApi.createPricingRate(body)), id ? 'Đã cập nhật đơn giá' : 'Đã thêm đơn giá');
    onSaved(); onClose();
  };
  const e = { ...fieldErrors, ...errors };
  return (
    <Modal open onClose={onClose} onSubmit={submit} busy={busy} size="lg" icon="bi-cash-coin" title={id ? 'Sửa đơn giá' : 'Thêm đơn giá'}
      footer={<><Button variant="outline" onClick={onClose} disabled={busy}>Hủy</Button><Button type="submit" loading={busy}>Lưu</Button></>}>
      <div className="app-grid app-grid-2">
        <TextField label="Mã đơn giá" value={f.code} onChange={(v) => set('code', v)} error={e.code} required placeholder="GROUND-PER-KM" />
        <SelectField label="Nhóm" value={f.category} onChange={(v) => set('category', v as CostCategory)} options={enumOptions(CostCategoryValues, CostCategoryLabels)} />
        <TextField label="Tên hạng mục" value={f.description} onChange={(v) => set('description', v)} error={e.description} required />
        <SelectField label="Đơn vị tính" value={f.unit} onChange={(v) => set('unit', v as PricingUnit)} options={enumOptions(PricingUnitValues, PricingUnitLabels)} />
        <NumberField label="Đơn giá" value={f.unitPrice} onChange={(v) => set('unitPrice', v ?? 0)} error={e.unitPrice} min={0} required />
        <TextField label="Tiền tệ" value={f.currency} onChange={(v) => set('currency', v.toUpperCase())} error={e.currency} required />
        <SelectField label="Phương thức áp dụng" value={f.transportMode ?? ''} onChange={(v) => set('transportMode', (v || null) as TransportMode | null)}
          options={[{ value: '', label: 'Chung (mọi phương thức)' }, ...enumOptions(TransportModeValues, TransportModeLabels)]} />
        <TextField label="Nước đến áp dụng" value={f.destinationCountry ?? ''} onChange={(v) => set('destinationCountry', v.toUpperCase() || null)} error={e.destinationCountry} optional placeholder="Để trống = mọi nước" />
      </div>
    </Modal>
  );
}

export function PricingPage() {
  const state = useAsync(() => quoteApi.pricingRates(), []);
  const { run } = useAction();
  const [edit, setEdit] = useState<{ id?: number; initial: PricingRatePayload } | null>(null);
  const toggle = async (r: PricingRate) => {
    await run(() => quoteApi.setPricingRateActive(r.id, !r.active), r.active ? 'Đã ngừng đơn giá' : 'Đã bật đơn giá');
    state.reload();
  };
  const toPayload = (r: PricingRate): PricingRatePayload => ({ code: r.code, category: r.category, description: r.description, unit: r.unit, unitPrice: r.unitPrice, currency: r.currency, transportMode: r.transportMode ?? null, destinationCountry: r.destinationCountry ?? null, active: r.active });
  return (
    <>
      <PageHeader title="Bảng giá" subtitle="Đơn giá dùng để tính chi phí ước tính và gợi ý khi lập báo giá cuối."
        actions={<Button icon="bi-plus-lg" onClick={() => setEdit({ initial: blank() })}>Thêm đơn giá</Button>} />
      <DataTable<PricingRate> rows={state.data} loading={state.loading} error={state.error} onRetry={state.reload} rowKey={(r) => r.id} emptyTitle="Chưa có đơn giá"
        columns={[
          { key: 'c', header: 'Hạng mục', sortValue: (r) => r.code, render: (r) => <Cell main={r.description} sub={r.code} /> },
          { key: 'cat', header: 'Nhóm', render: (r) => CostCategoryLabels[r.category] },
          { key: 'u', header: 'Đơn vị', render: (r) => PricingUnitLabels[r.unit] },
          { key: 'p', header: 'Đơn giá', align: 'right', render: (r) => (r.unit === 'PERCENT_OF_DECLARED_VALUE' ? `${r.unitPrice}%` : formatMoney(r.unitPrice, r.currency)) },
          { key: 'a', header: 'Áp dụng', render: (r) => [r.transportMode && TransportModeLabels[r.transportMode], r.destinationCountry && countryName(r.destinationCountry)].filter(Boolean).join(' · ') || 'Chung' },
          { key: 's', header: 'Trạng thái', render: (r) => <StatusBadge status={r.active ? 'ACTIVE' : 'INACTIVE'} labels={{ ACTIVE: 'Đang dùng', INACTIVE: 'Ngừng' }} /> },
          { key: 'act', header: '', align: 'right', render: (r) => (
            <span className="app-row" style={{ justifyContent: 'flex-end' }}>
              <Button size="sm" variant="ghost" icon="bi-pencil" onClick={() => setEdit({ id: r.id, initial: toPayload(r) })}>Sửa</Button>
              <Button size="sm" variant="ghost" onClick={() => toggle(r)}>{r.active ? 'Ngừng' : 'Bật'}</Button>
            </span>
          ) },
        ]} />
      {edit && <RateForm id={edit.id} initial={edit.initial} onClose={() => setEdit(null)} onSaved={state.reload} />}
    </>
  );
}
