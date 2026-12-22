import { describe, expect, it } from 'vitest';
import { DEMO_BANK, DEMO_TRANSFER_VND, buildVietQrPayload, crc16, sanitizeMemo } from '../features/payments/vietQr';

/** Mã QR tĩnh gốc của tài khoản demo (giải mã từ ảnh QR ngân hàng), dùng để kiểm chứng CRC và cấu trúc. */
const ORIGINAL_STATIC = '00020101021138520010A000000727012201082012607100069704160208QRIBFTTA620053037045802VN63047A8E';

function parseTlv(s: string): Record<string, string> {
  const out: Record<string, string> = {};
  let i = 0;
  while (i < s.length) {
    const tag = s.slice(i, i + 2);
    const len = Number(s.slice(i + 2, i + 4));
    out[tag] = s.slice(i + 4, i + 4 + len);
    i += 4 + len;
  }
  return out;
}

describe('VietQR', () => {
  it('CRC16 khớp mã QR tĩnh gốc của ngân hàng', () => {
    expect(crc16(ORIGINAL_STATIC.slice(0, -4))).toBe(ORIGINAL_STATIC.slice(-4));
  });

  it('mã động có số tiền demo, nội dung, đúng tài khoản và CRC hợp lệ', () => {
    const payload = buildVietQrPayload({ amountVnd: DEMO_TRANSFER_VND, memo: 'INV202600011234' });
    expect(crc16(payload.slice(0, -4))).toBe(payload.slice(-4));
    const top = parseTlv(payload);
    expect(top['01']).toBe('12');
    expect(top['53']).toBe('704');
    expect(top['54']).toBe(String(DEMO_TRANSFER_VND));
    expect(top['58']).toBe('VN');
    expect(parseTlv(top['62'])['08']).toBe('INV202600011234');
    const merchant = parseTlv(top['38']);
    expect(merchant['00']).toBe('A000000727');
    expect(merchant['02']).toBe('QRIBFTTA');
    const acct = parseTlv(merchant['01']);
    expect(acct['01']).toBe(DEMO_BANK.accountNo);
    expect(acct['00']).toBe(DEMO_BANK.bin);
  });

  it('số tiền demo chỉ 1.000–2.000 VND', () => {
    expect([1000, 2000]).toContain(DEMO_TRANSFER_VND);
  });

  it('từ chối số tiền không hợp lệ và làm sạch nội dung', () => {
    expect(() => buildVietQrPayload({ amountVnd: 0, memo: 'X' })).toThrow();
    expect(() => buildVietQrPayload({ amountVnd: 10.5, memo: 'X' })).toThrow();
    expect(sanitizeMemo('Thanh toán đơn #12-ab')).toBe('THANH TOAN DON 12AB');
    expect(sanitizeMemo('A'.repeat(40))).toHaveLength(25);
  });
});
