import { Link } from 'react-router-dom';
import { referenceApi } from '../../api/endpoints';
import { useAsync } from '../../hooks/useAsync';
import { HorseLogo, Icon } from '../../components';
import { CostCategoryLabels, PricingUnitLabels } from '../../types/enums';
import { formatMoney } from '../../utils/format';

const SERVICES = [
  { icon: 'bi-postcard-heart', title: 'Hồ sơ ngựa & yêu cầu', text: 'Khai báo ngựa, chọn tuyến và loại chuồng phù hợp, gửi yêu cầu vận chuyển trong vài bước.' },
  { icon: 'bi-folder-check', title: 'Danh sách tài liệu', text: 'Biết ngay giấy tờ cần có theo tuyến và loại di chuyển, còn thiếu gì thì nhắc ngay.' },
  { icon: 'bi-receipt', title: 'Báo giá minh bạch', text: 'Chi phí tính từ bảng giá, hiển thị rõ từng hạng mục trước khi bạn chấp nhận.' },
  { icon: 'bi-airplane', title: 'Vận chuyển đường bộ & hàng không', text: 'Điều phối xe, tài xế, người hộ tống và các chặng bay theo tuyến đã duyệt.' },
  { icon: 'bi-geo-alt', title: 'Theo dõi hành trình', text: 'Cập nhật điểm dừng, biên giới, hải quan, kiểm dịch và tình trạng ngựa trong suốt chuyến.' },
  { icon: 'bi-shield-check', title: 'Bàn giao & bồi thường', text: 'Biên bản bàn giao rõ ràng cho từng ngựa và quy trình xử lý sự cố, bồi thường minh bạch.' },
];
const STEPS = ['Gửi yêu cầu', 'Thẩm định hồ sơ', 'Nhận báo giá', 'Thanh toán cọc', 'Vận chuyển & bàn giao'];
const CRITERIA = [
  { icon: 'bi-rulers', text: 'Chiều cao ngựa từ 100 đến 220 cm, cân nặng từ 150 đến 1200 kg.' },
  { icon: 'bi-box-seam', text: 'Loại chuồng gợi ý theo chiều cao và cân nặng của từng ngựa.' },
  { icon: 'bi-file-earmark-check', text: 'Hồ sơ đầy đủ: hộ chiếu, tiêm chủng, xét nghiệm, giấy tờ hải quan theo tuyến.' },
  { icon: 'bi-cash-coin', text: 'Đặt cọc 50% sau khi chấp nhận báo giá để lập chuyến.' },
];

/** Liên kết Google Maps tới văn phòng công ty. */
const OFFICE_MAP_URL = 'https://maps.app.goo.gl/5CNESaxFKgTmdfc89';

export function LandingPage() {
  const rates = useAsync(() => referenceApi.pricingRates(), []);
  const active = (rates.data ?? []).filter((r) => r.active);
  return (
    <div className="lp">
      <header className="lp-nav">
        <a href="#top" className="lp-brand"><HorseLogo size={38} /><span><b>IRTMS</b><small>Vận chuyển ngựa đua quốc tế</small></span></a>
        <nav>
          <a href="#about">Giới thiệu</a><a href="#services">Dịch vụ</a><a href="#process">Quy trình</a><a href="#criteria">Tiêu chí</a><a href="#pricing">Bảng giá</a>
          <Link to="/login" className="lp-btn lp-btn-outline">Đăng nhập</Link>
        </nav>
      </header>

      <section id="top" className="lp-hero">
        <div className="lp-hero-inner">
          <span className="lp-eyebrow">International Racehorse Transportation</span>
          <h1>Đưa ngựa đua của bạn đi xa,<br />an toàn từ chuồng đến chuồng</h1>
          <p>Một nền tảng cho toàn bộ hành trình: hồ sơ, báo giá, thanh toán, vận chuyển, theo dõi và bàn giao.</p>
          <div className="lp-cta">
            <Link to="/register" className="lp-btn lp-btn-lg">Gửi yêu cầu vận chuyển</Link>
            <Link to="/login" className="lp-btn lp-btn-lg lp-btn-outline">Đăng nhập</Link>
          </div>
        </div>
      </section>

      <section className="lp-stats">
        <div><b>5</b><span>Vai trò phối hợp</span></div>
        <div><b>3</b><span>Loại chuồng vận chuyển</span></div>
        <div><b>{active.length || '–'}</b><span>Hạng mục giá minh bạch</span></div>
        <div><b>24/7</b><span>Theo dõi hành trình</span></div>
      </section>

      <section id="about" className="lp-section lp-about">
        <img src="/images/horse-hero.jpg" alt="Ngựa đua phi nước kiệu trên đồng cỏ" />
        <div>
          <span className="lp-eyebrow lp-eyebrow-dark">Về IRTMS</span>
          <h2>Quản lý vận chuyển ngựa đua quốc tế trên một nền tảng</h2>
          <p>IRTMS giúp chủ ngựa, điều phối viên, chuyên viên hồ sơ và đội vận chuyển phối hợp trên cùng một hệ thống, giảm sai sót giấy tờ và luôn biết ngựa đang ở đâu trong suốt hành trình.</p>
          <ul className="lp-checks">
            <li><Icon name="bi-check-circle-fill" /> Quy trình rõ ràng từ yêu cầu đến bàn giao</li>
            <li><Icon name="bi-check-circle-fill" /> Báo giá và thanh toán minh bạch</li>
            <li><Icon name="bi-check-circle-fill" /> Hồ sơ sức khoẻ và sự cố được ghi nhận đầy đủ</li>
          </ul>
        </div>
      </section>

      <section id="services" className="lp-section lp-soft">
        <div className="lp-head"><span className="lp-eyebrow lp-eyebrow-dark">Dịch vụ</span><h2>Những gì chúng tôi hỗ trợ</h2></div>
        <div className="lp-grid">
          {SERVICES.map((s) => (
            <article key={s.title} className="lp-card"><span className="lp-icon"><Icon name={s.icon} size={24} /></span><h3>{s.title}</h3><p>{s.text}</p></article>
          ))}
        </div>
      </section>

      <section id="process" className="lp-section">
        <div className="lp-head"><span className="lp-eyebrow lp-eyebrow-dark">Quy trình</span><h2>Năm bước từ yêu cầu đến bàn giao</h2></div>
        <ol className="lp-steps">
          {STEPS.map((s, i) => <li key={s}><span>{i + 1}</span><b>{s}</b></li>)}
        </ol>
      </section>

      <section id="criteria" className="lp-section lp-dark">
        <div className="lp-head"><span className="lp-eyebrow">Tiêu chí</span><h2>Điều kiện vận chuyển</h2></div>
        <div className="lp-grid lp-grid-4">
          {CRITERIA.map((c) => (
            <article key={c.text} className="lp-card lp-card-dark"><Icon name={c.icon} size={26} /><p>{c.text}</p></article>
          ))}
        </div>
      </section>

      <section id="pricing" className="lp-section">
        <div className="lp-head"><span className="lp-eyebrow lp-eyebrow-dark">Bảng giá tham khảo</span><h2>Đơn giá các hạng mục</h2><p>Đơn giá lấy trực tiếp từ hệ thống; chi phí thực tế được chốt trong báo giá cho từng yêu cầu.</p></div>
        <div className="lp-table-wrap">
          <table className="lp-table">
            <thead><tr><th>Hạng mục</th><th>Nhóm</th><th>Đơn vị</th><th className="r">Đơn giá</th></tr></thead>
            <tbody>
              {rates.loading && <tr><td colSpan={4}>Đang tải…</td></tr>}
              {rates.error && !rates.loading && <tr><td colSpan={4}>Chưa tải được bảng giá.</td></tr>}
              {active.map((r) => (
                <tr key={r.id}>
                  <td>{r.description}</td><td>{CostCategoryLabels[r.category]}</td><td>{PricingUnitLabels[r.unit]}</td>
                  <td className="r">{r.unit === 'PERCENT_OF_DECLARED_VALUE' ? `${r.unitPrice}%` : formatMoney(r.unitPrice, r.currency)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section id="login" className="lp-login">
        <h2>Sẵn sàng bắt đầu?</h2>
        <p>Đăng nhập để quản lý yêu cầu vận chuyển, hoặc đăng ký tài khoản khách hàng miễn phí.</p>
        <div className="lp-cta">
          <Link to="/login" className="lp-btn lp-btn-lg lp-btn-light">Đến trang đăng nhập</Link>
          <Link to="/register" className="lp-btn lp-btn-lg lp-btn-outline">Đăng ký tài khoản</Link>
        </div>
      </section>

      <footer className="lp-footer">
        <div><b>IRTMS</b><p>International Racehorse Transportation Management System</p></div>
        <div className="lp-foot-contact">
          <b>Liên hệ</b>
          <p>Công ty TNHH IRTMS Logistics</p>
          <p>Số 12, Đường Nguyễn Văn Linh, Quận 7, TP. Hồ Chí Minh, Việt Nam</p>
          <p>Điện thoại: 0798 940 019</p>
          <p>Email: contact@irtms.example</p>
          <p>Giờ làm việc: Thứ Hai – Thứ Bảy, 8:00 – 17:30</p>
          <a href={OFFICE_MAP_URL} target="_blank" rel="noopener noreferrer"><i className="bi bi-geo-alt-fill" aria-hidden="true" /> Xem vị trí trên Google Maps</a>
        </div>
        <div><b>Khám phá</b><a href="#about">Giới thiệu</a><a href="#services">Dịch vụ</a><a href="#pricing">Bảng giá</a></div>
        <div><b>Tài khoản</b><Link to="/login">Đăng nhập</Link><Link to="/register">Đăng ký</Link></div>
      </footer>
    </div>
  );
}
