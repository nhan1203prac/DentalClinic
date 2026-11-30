import { Tag } from 'antd'
import { APPOINTMENT_STATUSES } from '../utils/appointmentStatus'

export function AppointmentStatusTag({ status }) {
  const item = APPOINTMENT_STATUSES[status]
  return <Tag color={item?.color}>{item?.label ?? status}</Tag>
}
