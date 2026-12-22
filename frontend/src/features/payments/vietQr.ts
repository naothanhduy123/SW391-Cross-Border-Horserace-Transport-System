/**
 * VietQR (chuẩn EMVCo/NAPAS 247) cho thanh toán DEMO bằng tài khoản ngân hàng của nhóm.
 * Số tiền demo cố định nhỏ (1.000–2.000 VND) để thử chuyển khoản thật mà không tốn kém.
 * Đổi tài khoản nhận/số tiền demo tại DEMO_BANK và DEMO_TRANSFER_VND bên dưới.
 */
export const DEMO_BANK = {
  bin: '970416', // ACB
  bankName: 'ACB',
  accountNo: '20126071',
  accountName: 'NAO QUANG THANH DUY',
} as const;

/** Số tiền chuyển khoản thật khi demo (VND). Chỉ nên đặt 1.000 hoặc 2.000. */
export const DEMO_TRANSFER_VND = 2000;

function tlv(tag: string, value: string): string {
  return `${tag}${String(value.length).padStart(2, '0')}${value}`;
}

/** CRC-16/CCITT-FALSE (poly 0x1021, init 0xFFFF) như quy định của EMVCo. */
export function crc16(input: string): string {
  let crc = 0xffff;
  for (let i = 0; i < input.length; i += 1) {
    crc ^= input.charCodeAt(i) << 8;
    for (let b = 0; b < 8; b += 1) {
      crc = crc & 0x8000 ? ((crc << 1) ^ 0x1021) & 0xffff : (crc << 1) & 0xffff;
    }
  }
  return crc.toString(16).toUpperCase().padStart(4, '0');
}

/** Nội dung chuyển khoản: chữ không dấu, số, khoảng trắng; tối đa 25 ký tự. */
export function sanitizeMemo(memo: string): string {
  return memo.replace(/đ/g, 'd').replace(/Đ/g, 'D').normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/[^A-Za-z0-9 ]/g, '').toUpperCase().slice(0, 25);
}

/**
 * Tạo chuỗi VietQR "động": cùng tài khoản với mã QR tĩnh của ngân hàng nhưng đã điền sẵn số tiền và nội dung,
 * nên người chuyển chỉ cần quét và xác nhận.
 */
export function buildVietQrPayload(p: { bin?: string; accountNo?: string; amountVnd: number; memo: string }): string {
  const bin = p.bin ?? DEMO_BANK.bin;
  const accountNo = p.accountNo ?? DEMO_BANK.accountNo;
  if (!Number.isInteger(p.amountVnd) || p.amountVnd <= 0) throw new Error('Số tiền VND phải là số nguyên dương');
  const memo = sanitizeMemo(p.memo);
  const body =
    tlv('00', '01') +
    tlv('01', '12') + // 12 = mã động (có số tiền)
    tlv('38', tlv('00', 'A000000727') + tlv('01', tlv('01', accountNo) + tlv('00', bin)) + tlv('02', 'QRIBFTTA')) +
    tlv('53', '704') + // VND
    tlv('54', String(p.amountVnd)) +
    tlv('58', 'VN') +
    (memo ? tlv('62', tlv('08', memo)) : '') +
    '6304';
  return body + crc16(body);
}

export function formatVnd(n: number): string {
  return `${new Intl.NumberFormat('vi-VN').format(n)} VND`;
}
