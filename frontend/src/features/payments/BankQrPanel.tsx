import { useEffect, useState } from 'react';
import QRCode from 'qrcode';
import { buildTransferMemo } from './QrPaymentPanel';
import { DEMO_BANK, DEMO_TRANSFER_VND, buildVietQrPayload, formatVnd, sanitizeMemo } from './vietQr';
import './bankQr.css';

const TTL_SECONDS = 300;

/**
 * Thanh toán DEMO bằng QR ngân hàng thật (VietQR). Số tiền chuyển thật chỉ DEMO_TRANSFER_VND (1–2 nghìn đồng),
 * không bằng số tiền hoá đơn. Hệ thống không tự đối soát với ngân hàng: sau khi chuyển khoản, người dùng bấm xác nhận.
 */
export function BankQrPanel({ invoiceNumber, amount, currency, onExpiredChange, onMemoChange }: {
  invoiceNumber: string; amount?: number; currency: string;
  onExpiredChange?: (expired: boolean) => void; onMemoChange?: (memo: string) => void;
}) {
  const [nonce, setNonce] = useState(() => Date.now());
  const [left, setLeft] = useState(TTL_SECONDS);
  const [img, setImg] = useState('');
  const [showOriginal, setShowOriginal] = useState(false);
  const valid = !!amount && amount > 0;
  const memo = sanitizeMemo(buildTransferMemo(invoiceNumber, nonce));
  const expired = left <= 0;

  useEffect(() => { onExpiredChange?.(expired); }, [expired, onExpiredChange]);
  useEffect(() => { onMemoChange?.(memo); }, [memo, onMemoChange]);

  useEffect(() => {
    if (!valid) { setImg(''); return; }
    let alive = true;
    QRCode.toDataURL(buildVietQrPayload({ amountVnd: DEMO_TRANSFER_VND, memo }), { width: 240, margin: 1, errorCorrectionLevel: 'M' })
      .then((url) => { if (alive) setImg(url); })
      .catch(() => { if (alive) setImg(''); });
    return () => { alive = false; };
  }, [valid, memo]);

  useEffect(() => {
    if (expired) return;
    const t = window.setInterval(() => setLeft((s) => s - 1), 1000);
    return () => window.clearInterval(t);
  }, [expired]);

  const regenerate = () => { setNonce(Date.now()); setLeft(TTL_SECONDS); };
  const mm = String(Math.floor(Math.max(left, 0) / 60)).padStart(2, '0');
  const ss = String(Math.max(left, 0) % 60).padStart(2, '0');

  return (
    <div className="bank-qr" data-testid="bank-qr-panel">
      <div className={`bank-qr-box${expired || !valid ? ' is-off' : ''}`}>
        {showOriginal
          ? <img src="/demo-bank-qr.jpg" alt="Mã QR ngân hàng gốc" width={240} />
          : valid && img ? <img src={img} alt="Mã QR chuyển khoản demo" width={240} height={240} /> : <div className="bank-qr-empty">Nhập số tiền để tạo mã</div>}
        {expired && valid && (
          <div className="bank-qr-expired">
            <strong>Mã đã hết hạn</strong>
            <button type="button" className="bank-qr-btn" onClick={regenerate}>Tạo mã mới</button>
          </div>
        )}
      </div>
      <dl className="bank-qr-info">
        <div><dt>Ngân hàng</dt><dd>{DEMO_BANK.bankName}</dd></div>
        <div><dt>Chủ tài khoản</dt><dd>{DEMO_BANK.accountName}</dd></div>
        <div><dt>Số tài khoản</dt><dd className="ir-mono">{DEMO_BANK.accountNo}</dd></div>
        <div><dt>Số tiền chuyển (demo)</dt><dd><strong>{formatVnd(DEMO_TRANSFER_VND)}</strong></dd></div>
        <div><dt>Nội dung</dt><dd className="ir-mono">{memo}</dd></div>
        <div><dt>Hiệu lực</dt><dd className="ir-mono">{expired ? 'Hết hạn' : `${mm}:${ss}`}</dd></div>
      </dl>
      <p className="bank-qr-warn">
        Chế độ DEMO: bạn chỉ chuyển <strong>{formatVnd(DEMO_TRANSFER_VND)}</strong> thật, không phải số tiền hoá đơn
        {valid ? ` (${(amount as number).toFixed(2)} ${currency})` : ''}. Hệ thống không tự đối soát với ngân hàng,
        sau khi chuyển xong hãy bấm xác nhận để ghi nhận giao dịch.
      </p>
      <p className="bank-qr-note">
        Mã đã điền sẵn số tiền và nội dung. Nếu app ngân hàng không nhận mã này, dùng{' '}
        <button type="button" className="bank-qr-btn is-link" onClick={() => setShowOriginal((v) => !v)}>
          {showOriginal ? 'mã QR đã điền sẵn' : 'mã QR gốc của ngân hàng'}
        </button>{showOriginal ? '.' : ' và tự nhập số tiền và nội dung.'}
      </p>
    </div>
  );
}
