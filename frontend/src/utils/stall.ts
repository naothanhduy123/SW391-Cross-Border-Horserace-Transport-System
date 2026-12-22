/** Quy tắc chiều cao/cân nặng ngựa. PHẢI khớp StallRecommender ở backend (horse/service/StallRecommender.java). */
export const HEIGHT_MIN_CM = 100;
export const HEIGHT_MAX_CM = 220;
export const WEIGHT_MIN_KG = 150;
export const WEIGHT_MAX_KG = 1200;
/** Chỉ số cân nặng = kg / (chiều cao mét)^3; ngựa thật nằm trong khoảng này. */
export const WEIGHT_INDEX_MIN = 70;
export const WEIGHT_INDEX_MAX = 190;

export function weightIndex(heightCm: number, weightKg: number): number {
  const m = heightCm / 100;
  return weightKg / (m * m * m);
}

/** Kiểm tra chiều cao, cân nặng và độ hợp lý giữa hai số; trả về thông báo lỗi theo từng trường. */
export function validateBody(heightCm?: number, weightKg?: number): { heightCm?: string; weightKg?: string } {
  const err: { heightCm?: string; weightKg?: string } = {};
  if (heightCm === undefined || Number.isNaN(heightCm)) err.heightCm = 'Vui lòng nhập chiều cao';
  else if (heightCm < HEIGHT_MIN_CM || heightCm > HEIGHT_MAX_CM) err.heightCm = `Chiều cao từ ${HEIGHT_MIN_CM} đến ${HEIGHT_MAX_CM} cm`;
  if (weightKg === undefined || Number.isNaN(weightKg)) err.weightKg = 'Vui lòng nhập cân nặng';
  else if (weightKg < WEIGHT_MIN_KG || weightKg > WEIGHT_MAX_KG) err.weightKg = `Cân nặng từ ${WEIGHT_MIN_KG} đến ${WEIGHT_MAX_KG} kg`;
  if (!err.heightCm && !err.weightKg && heightCm !== undefined && weightKg !== undefined) {
    const idx = weightIndex(heightCm, weightKg);
    if (idx < WEIGHT_INDEX_MIN) err.weightKg = `Cân nặng ${weightKg} kg quá thấp so với chiều cao ${heightCm} cm, vui lòng kiểm tra lại`;
    else if (idx > WEIGHT_INDEX_MAX) err.weightKg = `Cân nặng ${weightKg} kg quá cao so với chiều cao ${heightCm} cm, vui lòng kiểm tra lại`;
  }
  return err;
}
