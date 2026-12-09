import { Button, Card, Collapse, Empty, List, Popconfirm, Progress, Space, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import { STEP_STATUSES, nextStep, planStatusInfo, splitPlans } from '../../utils/treatment'

// Nút dừng lộ trình cho nhân viên và bác sĩ (BR-46). manage là kết quả của usePlanManagement
function PlanButtons({ plan, manage }) {
  if (plan.status === 'hoan_thanh' || !plan.steps.some((s) => s.status === 'chua_thuc_hien')) {
    return null
  }
  return (
    <Popconfirm
      title="Dừng lộ trình?"
      description="Hủy mọi bước còn chờ. Các lịch hẹn chưa khám của chúng sẽ được liệt kê để báo và hủy."
      okText="Dừng lộ trình"
      cancelText="Không"
      okButtonProps={{ danger: true }}
      onConfirm={() => manage.onStop(plan)}
    >
      <Button size="small" danger disabled={manage.busy}>Dừng lộ trình</Button>
    </Popconfirm>
  )
}

function StepButton({ plan, step, manage }) {
  if (step.status === 'huy') {
    // Khôi phục được cả khi lộ trình đã hoàn thành hoặc đã dừng; lộ trình tự mở lại
    return <Button type="link" size="small" disabled={manage.busy} onClick={() => manage.onRestoreStep(step)}>Khôi phục</Button>
  }
  if (step.status === 'chua_thuc_hien' && plan.status !== 'hoan_thanh') {
    return (
      <Popconfirm
        title={`Hủy bước ${step.stepOrder}?`}
        description="Lịch hẹn chưa khám của bước này sẽ được liệt kê để báo và hủy."
        okText="Hủy bước"
        cancelText="Không"
        onConfirm={() => manage.onCancelStep(step)}
      >
        <Button type="link" size="small" danger disabled={manage.busy}>Hủy bước</Button>
      </Popconfirm>
    )
  }
  return null
}

// Lộ trình điều trị chỉ xem. Đang thực hiện hiện trước và mở sẵn, đã hoàn thành hoặc đã dừng gom vào mục thu gọn.
// bookableStepIds + onBook: nút đặt tái khám (chỉ bệnh nhân);
// manage: nút dừng lộ trình, hủy, khôi phục bước (chỉ nhân viên và bác sĩ)
export function PlanList({ plans, bookableStepIds = [], onBook, manage }) {
  if (plans.length === 0) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có lộ trình điều trị" />
  }
  const { current, finished } = splitPlans(plans)

  function renderPlan(plan) {
    const counted = plan.steps.filter((s) => s.status !== 'huy')
    const done = counted.filter((s) => s.status === 'da_thuc_hien').length
    const status = planStatusInfo(plan)
    const next = nextStep(plan)
    return (
      <Card
        key={plan.planId}
        type="inner"
        title={
          <Space wrap>
            <span style={{ whiteSpace: 'normal' }}>{plan.planName}</span>
            <Tag color={status.color}>{status.label}</Tag>
          </Space>
        }
        extra={manage && <PlanButtons plan={plan} manage={manage} />}
      >
        <Typography.Text type="secondary">{plan.doctorName} lập ngày {dayjs(plan.startDate).format('DD/MM/YYYY')}</Typography.Text>
        <Progress percent={counted.length ? Math.round((done / counted.length) * 100) : 0} format={() => `${done}/${counted.length} bước`} />
        {plan.status === 'dang_thuc_hien' && next && (
          <Typography.Paragraph style={{ marginBottom: 4 }}>
            <Tag color="blue">Kế tiếp</Tag>
            Bước {next.stepOrder}. {next.content}
            {next.plannedDate ? ` · dự kiến ${dayjs(next.plannedDate).format('DD/MM/YYYY')}` : ''}
          </Typography.Paragraph>
        )}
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
              {manage && <StepButton plan={plan} step={step} manage={manage} />}
            </List.Item>
          )}
        />
      </Card>
    )
  }

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      {current.length === 0 && <Typography.Text type="secondary">Không có lộ trình đang thực hiện.</Typography.Text>}
      {current.map(renderPlan)}
      {finished.length > 0 && (
        <Collapse
          size="small"
          items={[{ key: 'finished', label: `Lộ trình đã hoàn thành hoặc đã dừng (${finished.length})`, children: <Space direction="vertical" size="middle" style={{ width: '100%' }}>{finished.map(renderPlan)}</Space> }]}
        />
      )}
    </Space>
  )
}
