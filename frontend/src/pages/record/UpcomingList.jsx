import { Button, Empty, List, Space, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import { AppointmentStatusTag } from '../../components/AppointmentStatusTag'
import { shortTime } from '../../utils/week'

const TYPES = { kham_moi: 'Khám mới', tai_kham: 'Tái khám' }

// Lịch hẹn chưa khám của người khám. onCancel(appointment) chỉ có với nhân viên: hủy giúp khi bệnh nhân gọi điện nhờ
export function UpcomingList({ appointments, onCancel }) {
  if (appointments.length === 0) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Không có lịch hẹn sắp tới" />
  }
  return (
    <List
      dataSource={appointments}
      rowKey="appointmentId"
      renderItem={(a) => (
        <List.Item
          style={{ flexWrap: 'wrap', gap: 8 }}
          actions={onCancel ? [<Button key="cancel" danger size="small" onClick={() => onCancel(a)}>Hủy giúp</Button>] : []}
        >
          <div>
            <Space wrap size={4}>
              <Typography.Text strong>{shortTime(a.appointmentTime)} {dayjs(a.appointmentDate).format('DD/MM/YYYY')}</Typography.Text>
              <Tag color={a.appointmentType === 'tai_kham' ? 'purple' : 'blue'}>{TYPES[a.appointmentType] ?? a.appointmentType}</Tag>
              <AppointmentStatusTag status={a.status} />
            </Space>
            <div>
              <Typography.Text type="secondary">
                {a.doctorName}
                {a.services.length > 0 ? ` · ${a.services.join(', ')}` : ''}
                {a.reason ? ` · ${a.reason}` : ''}
              </Typography.Text>
            </div>
          </div>
        </List.Item>
      )}
    />
  )
}
