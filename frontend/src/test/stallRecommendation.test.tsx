import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import { renderAt as renderWithProviders } from './utils';
import { StallRecommendationBox } from '../features/horses/StallRecommendationBox';

const rec = {
  stallTypeId: 2, code: 'WIDE', name: 'Chuồng rộng', widthCm: 105, surcharge: 650, currency: 'USD', bodyWidthCm: 62,
  requiredWidthCm: 85, weightKg: 750, weightEstimated: false, withFoal: false,
  reasons: ['Chiều cao 180 cm, cân nặng 750 kg → bề ngang thân khoảng 62 cm.'], warnings: ['Gợi ý chỉ mang tính tham khảo.'],
};
vi.mock('../api/endpoints', async (orig) => {
  const mod = await orig<typeof import('../api/endpoints')>();
  return { ...mod, referenceApi: { ...mod.referenceApi, stallRecommendation: vi.fn(async () => rec) } };
});

describe('StallRecommendationBox', () => {
  it('chưa đủ số liệu hợp lệ thì chỉ nhắc nhập', () => {
    renderWithProviders(<StallRecommendationBox heightCm={undefined} weightKg={undefined} />);
    expect(screen.getByText(/Nhập chiều cao và cân nặng hợp lệ/)).toBeInTheDocument();
  });

  it('hiển thị chuồng khuyến nghị và cảnh báo khi chuồng đang chọn quá chật', async () => {
    renderWithProviders(<StallRecommendationBox compact heightCm={180} weightKg={750} selectedStallId={1} selectedWidthCm={75} onPick={() => undefined} />);
    expect(await screen.findByText(/Khuyến nghị: Chuồng rộng \(105 cm\)/)).toBeInTheDocument();
    await waitFor(() => expect(screen.getByText(/quá chật/)).toBeInTheDocument());
    expect(screen.getByRole('button', { name: /Chọn chuồng này/ })).toBeInTheDocument();
  });

  it('chế độ compact ẩn hoàn toàn khi ngựa chưa có chiều cao', () => {
    const { container } = renderWithProviders(<StallRecommendationBox compact />);
    expect(container.querySelector('[data-testid="stall-recommendation"]')).toBeNull();
  });
});
