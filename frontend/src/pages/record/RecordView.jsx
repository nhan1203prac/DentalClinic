import { Alert, Card, Descriptions, Empty, Space, Tabs, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import { historyLabel } from '../booking/bookingConstants'
import { PlanList } from './PlanList'
import { ReadOnlyTeeth } from './ReadOnlyTeeth'
import { UpcomingList } from './UpcomingList'
import { VisitList } from './VisitList'

const TAG_COLORS = { di_ung: 'red', benh_nen: 'orange', thuoc_dang_dung: 'gold', can_thiep_rang: 'blue' }

function Info({ record }) {
  const allergies = record.medicalHistories.filter((h) => h.historyType === 'di_ung').map((h) => h.historyName)
  return (
    <Card size="small" style={{ marginBottom: 16 }}>
      <Space direction="vertical" size="small" style={{ width: '100%' }}>
        {allergies.length > 0 && <Alert type="error" showIcon message={<Typography.Text strong>Dị ứng: {allergies.join(', ')}</Typography.Text>} />}
        <Descriptions size="small" column={{ xs: 1, sm: 3 }}>
          <Descriptions.Item label="Ngày sinh">
            {dayjs(record.dateOfBirth).format('DD/MM/YYYY')} ({dayjs().diff(record.dateOfBirth, 'year')} tuổi)
          </Descriptions.Item>
          <Descriptions.Item label="Giới tính">{record.gender || '—'}</Descriptions.Item>
          <Descriptions.Item label="Địa chỉ">{record.address || '—'}</Descriptions.Item>
        </Descriptions>
        <div>
          <Typography.Text type="secondary">Tiền sử: </Typography.Text>
          {record.medicalHistories.length === 0 && <Typography.Text type="secondary">chưa ghi nhận</Typography.Text>}
          {record.medicalHistories.map((h) => (
            <Tag key={h.historyId} color={TAG_COLORS[h.historyType]}>{historyLabel(h.historyType)}: {h.historyName}</Tag>
          ))}
        </div>
      </Space>
    </Card>
  )
}

// Hồ sơ khám bệnh: các lần khám, sơ đồ răng hiện tại, lộ trình. Dùng cho bệnh nhân và bác sĩ.
// showInfo=false khi nơi dùng đã có thông tin người khám (màn khám); bookableStepIds + onBook chỉ cho bệnh nhân;
// manage (usePlanManagement) chỉ cho nhân viên và bác sĩ; onCancelAppointment chỉ cho nhân viên (hủy giúp)
export function RecordView({ record, showInfo = true, bookableStepIds, onBook, manage, onCancelAppointment }) {
  return (
    <>
      {showInfo && <Info record={record} />}
      <Tabs
        items={[
          { key: 'upcoming', label: `Lịch hẹn (${record.upcomingAppointments.length})`, children: <UpcomingList appointments={record.upcomingAppointments} onCancel={onCancelAppointment} /> },
          { key: 'visits', label: `Các lần khám (${record.visits.length})`, children: <VisitList visits={record.visits} /> },
          {
            key: 'teeth',
            label: 'Tình trạng răng',
            children:
              record.currentTeeth.length === 0 ? (
                <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa ghi nhận tình trạng răng" />
              ) : (
                <ReadOnlyTeeth teeth={record.currentTeeth} />
              ),
          },
          {
            key: 'plans',
            label: `Lộ trình (${record.plans.length})`,
            children: <PlanList plans={record.plans} bookableStepIds={bookableStepIds} onBook={onBook} manage={manage} />,
          },
        ]}
      />
    </>
  )
}
