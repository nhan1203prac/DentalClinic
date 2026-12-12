import { Button, Typography } from 'antd'
import { Link } from 'react-router-dom'
import { CLINIC, hoursSummary } from '../../constants/clinic'

const STEPS = [
  { title: 'Đặt lịch', text: 'Chọn bác sĩ và một khung 30 phút còn trống. Mỗi khung chỉ có một người đặt.' },
  { title: 'Đến khám', text: 'Nhân viên tiếp nhận, cấp số thứ tự. Bác sĩ ghi triệu chứng, chẩn đoán và sơ đồ răng.' },
  { title: 'Theo lộ trình', text: 'Với ca điều trị nhiều lần, bác sĩ lập lộ trình từng bước và bạn xem lại được bất cứ lúc nào.' },
  { title: 'Nhắc tái khám', text: 'Khi gần đến lần hẹn của một bước, hệ thống gửi thông báo để bạn đặt lịch.' },
]

// Trang chủ: nói thẳng việc đặt lịch và cho thấy giờ làm việc, địa chỉ ngay trên trang
export function HomePage() {
  return (
    <div>
      <section style={{ display: 'flex', flexWrap: 'wrap', gap: 48, padding: '40px 0 56px', alignItems: 'flex-start' }}>
        <div style={{ flex: '1 1 380px', maxWidth: 560 }}>
          <Typography.Title style={{ marginTop: 0, fontSize: 34, lineHeight: 1.25 }}>
            Đặt lịch khám răng trên web, đến đúng giờ là được khám
          </Typography.Title>
          <Typography.Paragraph style={{ fontSize: 16, color: '#4a5653' }}>
            Hồ sơ khám, sơ đồ răng và lộ trình điều trị của bạn được lưu ở một nơi. Lần sau quay lại, bác sĩ xem được ngay các lần khám trước.
          </Typography.Paragraph>
          <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', marginTop: 24 }}>
            <Link to="/dang-ky"><Button type="primary" size="large">Tạo tài khoản để đặt lịch</Button></Link>
            <Link to="/bac-si"><Button size="large">Xem bác sĩ</Button></Link>
          </div>
          <Typography.Paragraph style={{ marginTop: 16, color: '#6b7672' }}>
            Đã có tài khoản? <Link to="/dang-nhap">Đăng nhập</Link>. Chưa rõ chi phí: xem <Link to="/dich-vu">bảng giá dịch vụ</Link>.
          </Typography.Paragraph>
        </div>

        <aside style={{ flex: '1 1 300px', maxWidth: 400, borderLeft: '3px solid #0f6b5f', paddingLeft: 20 }}>
          <Typography.Text type="secondary" style={{ fontSize: 12, letterSpacing: '0.06em', textTransform: 'uppercase' }}>
            Giờ làm việc và liên hệ
          </Typography.Text>
          <dl style={{ margin: '12px 0 0', display: 'grid', gap: 12 }}>
            <Info label="Giờ làm việc" value={hoursSummary()} />
            <Info label="Địa chỉ" value={CLINIC.address} />
            <Info label="Điện thoại" value={`${CLINIC.phone} · ${CLINIC.hotline}`} />
          </dl>
          <div style={{ marginTop: 12 }}><Link to="/phong-kham">Xem đầy đủ</Link></div>
        </aside>
      </section>

      <section style={{ borderTop: '1px solid #e4ded1', paddingTop: 32 }}>
        <Typography.Title level={3} style={{ marginTop: 0 }}>Một lượt điều trị diễn ra thế nào</Typography.Title>
        <ol style={{ listStyle: 'none', margin: '24px 0 0', padding: 0, display: 'grid', gap: 24, gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))' }}>
          {STEPS.map((step, index) => (
            <li key={step.title}>
              <div style={{ fontSize: 13, color: '#0f6b5f', fontWeight: 600, marginBottom: 4 }}>Bước {index + 1}</div>
              <div style={{ fontWeight: 600, marginBottom: 4 }}>{step.title}</div>
              <div style={{ color: '#4a5653', lineHeight: 1.6 }}>{step.text}</div>
            </li>
          ))}
        </ol>
      </section>
    </div>
  )
}

function Info({ label, value }) {
  return (
    <div>
      <dt style={{ fontSize: 13, color: '#6b7672' }}>{label}</dt>
      <dd style={{ margin: 0 }}>{value}</dd>
    </div>
  )
}
