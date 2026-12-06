import { Button, Card, Empty, List, Progress, Space, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import { PLAN_STATUSES, STEP_STATUSES } from '../../utils/treatment'

// Lộ trình điều trị chỉ xem. bookableStepIds: bước được đặt lịch tái khám ngay (chỉ bệnh nhân); onBook(stepId)
export function PlanList({ plans, bookableStepIds = [], onBook }) {
  if (plans.length === 0) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có lộ trình điều trị" />
  }
  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      {plans.map((plan) => {
        const counted = plan.steps.filter((s) => s.status !== 'huy')
        const done = counted.filter((s) => s.status === 'da_thuc_hien').length
        return (
          <Card
            key={plan.planId}
            type="inner"
            title={
              <Space wrap>
                <span style={{ whiteSpace: 'normal' }}>{plan.planName}</span>
                <Tag color={PLAN_STATUSES[plan.status]?.color}>{PLAN_STATUSES[plan.status]?.label ?? plan.status}</Tag>
              </Space>
            }
          >
            <Typography.Text type="secondary">{plan.doctorName} lập ngày {dayjs(plan.startDate).format('DD/MM/YYYY')}</Typography.Text>
            <Progress percent={counted.length ? Math.round((done / counted.length) * 100) : 0} format={() => `${done}/${counted.length} bước`} />
            <List
              dataSource={plan.steps}
              rowKey="stepId"
              renderItem={(step) => (
                <List.Item style={{ flexWrap: 'wrap', gap: 8 }}>
                  <div style={{ flex: '1 1 240px' }}>
                    <Typography.Text strong delete={step.status === 'huy'}>Bước {step.stepOrder}. {step.content}</Typography.Text>
                    <div>
                      <Tag color={STEP_STATUSES[step.status]?.color}>{STEP_STATUSES[step.status]?.label ?? step.status}</Tag>
                      <Typography.Text type="secondary">
                        {step.serviceName ?? ''}
                        {step.plannedDate ? ` · dự kiến ${dayjs(step.plannedDate).format('DD/MM/YYYY')}` : ''}
                      </Typography.Text>
                    </div>
                  </div>
                  {onBook && bookableStepIds.includes(step.stepId) && (
                    <Button type="primary" size="small" onClick={() => onBook(step.stepId)}>Đặt lịch tái khám</Button>
                  )}
                </List.Item>
              )}
            />
          </Card>
        )
      })}
    </Space>
  )
}
