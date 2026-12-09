import { Button, Card, Empty, List, Space, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import { useNavigate } from 'react-router-dom'

const SOON_DAYS = 3

// Hạn của bước so với hôm nay: quá hạn, sắp đến hạn hoặc chưa tới
export function DueTag({ plannedDate }) {
  if (!plannedDate) {
    return null
  }
  const days = dayjs(plannedDate).startOf('day').diff(dayjs().startOf('day'), 'day')
  if (days < 0) {
    return <Tag color="red">Quá hạn {-days} ngày</Tag>
  }
  return <Tag color={days <= SOON_DAYS ? 'orange' : 'default'}>{days === 0 ? 'Hôm nay' : `Còn ${days} ngày`}</Tag>
}

const byDate = (a, b) => (a.plannedDate ?? '9999').localeCompare(b.plannedDate ?? '9999') || a.stepOrder - b.stepOrder

// Nhóm các bước theo lộ trình, lộ trình có việc gần hạn nhất đứng trước
function groupByPlan(steps) {
  const plans = new Map()
  for (const step of steps) {
    if (!plans.has(step.planId)) {
      plans.set(step.planId, { planId: step.planId, planName: step.planName, doctorName: step.doctorName, steps: [] })
    }
    plans.get(step.planId).steps.push(step)
  }
  return [...plans.values()]
    .map((plan) => ({ ...plan, steps: plan.steps.sort(byDate) }))
    .sort((a, b) => byDate(a.steps[0], b.steps[0]))
}

function StepRow({ step }) {
  const navigate = useNavigate()
  return (
    <List.Item style={{ flexWrap: 'wrap', gap: 8 }}>
      <div style={{ flex: '1 1 240px' }}>
        <Typography.Text strong>Bước {step.stepOrder}. {step.content}</Typography.Text>
        <div>
          <Space size={4} wrap>
            {step.serviceName && <Typography.Text type="secondary">{step.serviceName}</Typography.Text>}
            {step.plannedDate && <Typography.Text type="secondary">· dự kiến {dayjs(step.plannedDate).format('DD/MM/YYYY')}</Typography.Text>}
            <DueTag plannedDate={step.plannedDate} />
          </Space>
        </div>
      </div>
      {step.serviceId ? (
        <Button type="primary" onClick={() => navigate(`/app/dat-lich?buoc=${step.stepId}`)}>Đặt lịch tái khám</Button>
      ) : (
        <Typography.Text type="secondary">Chưa có dịch vụ, liên hệ phòng khám</Typography.Text>
      )}
    </List.Item>
  )
}

// Các bước điều trị đang chờ đặt lịch tái khám (BR-44) của một người khám, nhóm theo lộ trình.
// showPatient: gom thêm theo người khám khi đang xem tất cả
export function ReExamSteps({ steps, showPatient }) {
  if (steps.length === 0) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Không có việc nào cần đặt lịch tái khám" />
  }
  const people = showPatient
    ? [...new Map(steps.map((s) => [s.patientId, s.patientName])).entries()].map(([id, name]) => ({ id, name, steps: steps.filter((s) => s.patientId === id) }))
    : [{ id: 'one', name: null, steps }]

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      {people.map((person) => (
        <div key={person.id}>
          {person.name && <Typography.Title level={5}>{person.name}</Typography.Title>}
          <Space direction="vertical" size="small" style={{ width: '100%' }}>
            {groupByPlan(person.steps).map((plan) => (
              <Card key={plan.planId} size="small" type="inner" title={plan.planName} extra={<Typography.Text type="secondary">{plan.doctorName}</Typography.Text>}>
                <List dataSource={plan.steps} rowKey="stepId" renderItem={(step) => <StepRow step={step} />} />
              </Card>
            ))}
          </Space>
        </div>
      ))}
    </Space>
  )
}
