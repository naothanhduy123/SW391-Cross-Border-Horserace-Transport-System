import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';

/** Trang đích của mã QR: màn hình thanh toán giả, không gọi API và không chứa thông tin người/tài sản thật. */
export function QrPayPage() {
  const [sp] = useSearchParams();
  const [done, setDone] = useState(false);
  const inv = sp.get('inv') ?? '—';
  const amt = Number(sp.get('amt'));
  const cur = sp.get('cur') ?? '';
  const ref = sp.get('ref') ?? '—';
  const valid = Number.isFinite(amt) && amt > 0;
  return (
    <div style={{ maxWidth: 380, margin: '10vh auto', padding: 24, border: '1px solid #e2e8f0', borderRadius: 12, textAlign: 'center', fontFamily: 'inherit' }}>
      <h1 style={{ fontSize: 20, marginBottom: 4 }}>Thanh toán hoá đơn</h1>
      {!valid ? <p>Liên kết thanh toán không hợp lệ.</p> : done ? (
        <>
          <p style={{ fontSize: 40, margin: '16px 0' }} aria-hidden>✓</p>
          <p><strong>Đã ghi nhận thanh toán</strong></p>
          <p>Bạn có thể đóng trang này và quay lại hệ thống để xác nhận.</p>
        </>
      ) : (
        <>
          <p>Hoá đơn <strong>{inv}</strong></p>
          <p style={{ fontSize: 28, margin: '12px 0' }}><strong>{amt.toFixed(2)} {cur}</strong></p>
          <p>Mã giao dịch: <code>{ref}</code></p>
          <button type="button" className="app-qr-btn" onClick={() => setDone(true)}>Xác nhận thanh toán</button>
        </>
      )}
    </div>
  );
}

