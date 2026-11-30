import { Tag, Typography } from 'antd'

// Dịch vụ đăng ký và lý do khám của một lượt
export function VisitContent({ services, reason }) {
  if (!reason && services.length === 0) {
    return '—'
  }
  return (
    <>
      {services.map((name) => <Tag key={name}>{name}</Tag>)}
      {reason && <div><Typography.Text type="secondary">{reason}</Typography.Text></div>}
    </>
  )
}
