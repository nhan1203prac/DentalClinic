import { Button, Col, Descriptions, Row, Typography } from 'antd'
import { Link } from 'react-router-dom'
import { CLINIC } from '../../constants/clinic'

function Section({ title, children }) {
  return (
    <section style={{ marginTop: 40 }}>
      <Typography.Title level={3} style={{ marginTop: 0 }}>{title}</Typography.Title>
      {children}
    </section>
  )
}

// Khách xem thông tin phòng khám: giới thiệu, liên hệ, giờ làm việc, dịch vụ, cách đặt lịch (số liệu ở constants/clinic.js)
export function ClinicPage() {
  return (
    <div style={{ maxWidth: 960, margin: '0 auto' }}>
      <Typography.Title style={{ marginTop: 0 }}>{CLINIC.name}</Typography.Title>
      <Typography.Paragraph style={{ fontSize: 16, color: '#4a5653', maxWidth: 720 }}>{CLINIC.introduction}</Typography.Paragraph>

      <Row gutter={[32, 32]} style={{ marginTop: 24 }}>
        <Col xs={24} md={12}>
          <Typography.Title level={4} style={{ marginTop: 0 }}>Liên hệ</Typography.Title>
          <Descriptions column={1} size="small" colon={false} styles={{ label: { width: 110, color: '#6b7672' } }}>
            <Descriptions.Item label="Địa chỉ">{CLINIC.address}</Descriptions.Item>
            <Descriptions.Item label="Chỉ đường">{CLINIC.directions}</Descriptions.Item>
            <Descriptions.Item label="Điện thoại">{CLINIC.phone}</Descriptions.Item>
            <Descriptions.Item label="Hotline">{CLINIC.hotline}</Descriptions.Item>
            <Descriptions.Item label="Email">{CLINIC.email}</Descriptions.Item>
            {CLINIC.mapUrl && (
              <Descriptions.Item label="Bản đồ">
                <a href={CLINIC.mapUrl} target="_blank" rel="noreferrer">Xem trên bản đồ</a>
              </Descriptions.Item>
            )}
          </Descriptions>
        </Col>
        <Col xs={24} md={12}>
          <Typography.Title level={4} style={{ marginTop: 0 }}>Giờ làm việc</Typography.Title>
          <Descriptions column={1} size="small" colon={false} styles={{ label: { width: 170, color: '#6b7672' } }}>
            {CLINIC.hours.map((h) => (
              <Descriptions.Item key={h.days} label={h.days}>{h.time}</Descriptions.Item>
            ))}
            <Descriptions.Item label="Nghỉ trưa">{CLINIC.lunchBreak}</Descriptions.Item>
          </Descriptions>
          <Typography.Paragraph type="secondary" style={{ marginTop: 8, marginBottom: 0 }}>{CLINIC.hoursNote}</Typography.Paragraph>
        </Col>
      </Row>

      <Section title="Dịch vụ chính">
        <Row gutter={[24, 20]}>
          {CLINIC.services.map((s) => (
            <Col key={s.title} xs={24} sm={12} md={8}>
              <div style={{ fontWeight: 600, marginBottom: 2 }}>{s.title}</div>
              <div style={{ color: '#4a5653', lineHeight: 1.6 }}>{s.text}</div>
            </Col>
          ))}
        </Row>
        <Typography.Paragraph style={{ marginTop: 16 }}>
          Giá từng dịch vụ xem ở <Link to="/dich-vu">bảng giá</Link>.
        </Typography.Paragraph>
      </Section>

      <Section title="Cơ sở vật chất">
        <ul style={{ margin: 0, paddingLeft: 20, lineHeight: 1.9 }}>
          {CLINIC.facilities.map((f) => <li key={f}>{f}</li>)}
        </ul>
      </Section>

      <Section title="Đặt lịch thế nào">
        <ol style={{ margin: 0, paddingLeft: 20, lineHeight: 1.9 }}>
          {CLINIC.booking.map((b) => <li key={b}>{b}</li>)}
        </ol>
      </Section>

      <Section title="Lưu ý">
        <ul style={{ margin: 0, paddingLeft: 20, lineHeight: 1.9 }}>
          {CLINIC.policies.map((p) => <li key={p}>{p}</li>)}
        </ul>
      </Section>

      <div style={{ marginTop: 40, display: 'flex', gap: 12, flexWrap: 'wrap' }}>
        <Link to="/dang-ky"><Button type="primary" size="large">Tạo tài khoản để đặt lịch</Button></Link>
        <Link to="/bac-si"><Button size="large">Xem bác sĩ</Button></Link>
      </div>
    </div>
  )
}
