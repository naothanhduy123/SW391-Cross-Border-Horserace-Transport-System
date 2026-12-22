import { useEffect, useState } from 'react';
import { referenceApi } from '../../api/endpoints';
import { useAsync } from '../../hooks/useAsync';
import { Alert, Button, Checkbox } from '../../components';
import { formatMoney } from '../../utils/format';
import { validateBody } from '../../utils/stall';

function useDebounced<T>(value: T, ms: number): T {
  const [v, setV] = useState(value);
  useEffect(() => {
    const t = window.setTimeout(() => setV(value), ms);
    return () => window.clearTimeout(t);
  }, [value, ms]);
  return v;
}

/**
 * Gợi ý loại chuồng theo chiều cao và cân nặng của ngựa (gọi API /reference/stall-recommendation).
 * - compact: dùng trong bước chọn chuồng của yêu cầu (ẩn khi ngựa chưa có chiều cao; có nút chọn nhanh).
 * - mặc định: dùng trong form hồ sơ ngựa (có tuỳ chọn ngựa cái kèm con).
 */
export function StallRecommendationBox({ heightCm, weightKg, compact, selectedStallId, selectedWidthCm, onPick }: {
  heightCm?: number; weightKg?: number; compact?: boolean;
  selectedStallId?: number; selectedWidthCm?: number; onPick?: (stallTypeId: number) => void;
}) {
  const [withFoal, setWithFoal] = useState(false);
  const bodyErrors = validateBody(heightCm, weightKg);
  // Hồ sơ cũ chưa có cân nặng: vẫn gợi ý theo chiều cao (backend ước lượng cân nặng).
  const heightOk = heightCm !== undefined && !bodyErrors.heightCm;
  const weightOk = weightKg !== undefined && !bodyErrors.weightKg;
  const canAsk = heightOk && (weightOk || weightKg === undefined);
  const h = useDebounced(canAsk ? heightCm : undefined, 400);
  const w = useDebounced(canAsk && weightOk ? weightKg : undefined, 400);
  const state = useAsync(() => referenceApi.stallRecommendation({ heightCm: h as number, weightKg: w, withFoal }), [h, w, withFoal], h !== undefined);

  if (compact && heightCm === undefined) return null;
  const rec = state.data;
  const tooNarrow = rec && selectedWidthCm !== undefined && selectedWidthCm < rec.requiredWidthCm && !withFoal;

  return (
    <div className="ir-stack" style={{ gap: 8 }} data-testid="stall-recommendation">
      {!canAsk && <Alert tone="neutral">Nhập chiều cao và cân nặng hợp lệ để xem chuồng khuyến nghị.</Alert>}
      {canAsk && state.error && <Alert tone="warning">Không lấy được gợi ý chuồng: {state.error}</Alert>}
      {canAsk && rec && (
        <Alert tone="success" icon="bi-lightbulb" title={`Khuyến nghị: ${rec.name} (${rec.widthCm} cm)`}
          actions={compact && onPick && selectedStallId !== rec.stallTypeId ? <Button size="sm" variant="outline" onClick={() => onPick(rec.stallTypeId)}>Chọn chuồng này</Button> : undefined}>
          <ul style={{ margin: 0, paddingLeft: 18 }}>
            {rec.reasons.map((r) => <li key={r}>{r}</li>)}
            <li>{rec.surcharge > 0 ? `Phụ phí chuồng: +${formatMoney(rec.surcharge, rec.currency)}` : 'Không phụ phí chuồng.'}</li>
          </ul>
          {rec.warnings.map((m) => <div key={m} className="ir-muted" style={{ fontSize: 13, marginTop: 4 }}>{m}</div>)}
        </Alert>
      )}
      {tooNarrow && rec && (
        <Alert tone="warning" title="Chuồng đang chọn có thể quá chật">
          Chuồng đang chọn rộng {selectedWidthCm} cm, ngựa cần tối thiểu khoảng {rec.requiredWidthCm} cm. Hệ thống sẽ từ chối khi gửi nếu hồ sơ ngựa đã có đủ chiều cao và cân nặng.
        </Alert>
      )}
      {!compact && <Checkbox label="Ngựa cái kèm con (cần chuồng rộng nhất)" checked={withFoal} onChange={setWithFoal} />}
    </div>
  );
}
