import { Tag, Typography } from 'antd'

// Dịch vụ đăng ký và lý do khám của một lượt
export function VisitContent({ services, reason }) {
  if (!reason && services.length === 0) {
    return '—'
  }
  return (
    <>
      {/* cùng một dịch vụ có thể xuất hiện nhiều lần trong một lượt nên key kèm số thứ tự */}
      {services.map((name, index) => <Tag key={`${name}-${index}`}>{name}</Tag>)}
      {reason && <div><Typography.Text type="secondary">{reason}</Typography.Text></div>}
    </>
  )
}
