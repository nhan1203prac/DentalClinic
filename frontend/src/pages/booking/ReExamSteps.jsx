import { useEffect } from 'react'
import { Alert, Button, Card, List, Space, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import { useDispatch, useSelector } from 'react-redux'
import { useNavigate } from 'react-router-dom'
import { fetchReExamSteps } from '../../store/bookingSlice'

const SOON_DAYS = 3

// Hạn của bước so với hôm nay: quá hạn, sắp đến hạn hoặc chưa tới
function DueTag({ plannedDate }) {
  if (!plannedDate) {
    return null
  }
  const days = dayjs(plannedDate).startOf('day').diff(dayjs().startOf('day'), 'day')
  if (days < 0) {
    return <Tag color="red">Quá hạn {-days} ngày</Tag>
  }
  return <Tag color={days <= SOON_DAYS ? 'orange' : 'default'}>{days === 0 ? 'Hôm nay' : `Còn ${days} ngày`}</Tag>
}

// Các bước điều trị đang chờ bệnh nhân đặt lịch tái khám (BR-44)
export function ReExamSteps() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const { items, status, error } = useSelector((state) => state.reExamSteps)

  useEffect(() => {
    dispatch(fetchReExamSteps())
  }, [dispatch])

  if (error) {
    return <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />
  }
  if (items.length === 0) {
    return null
  }

  return (
    <Card title="Cần tái khám" size="small" loading={status === 'idle'} style={{ marginBottom: 24 }}>
      <List
        dataSource={items}
        rowKey="stepId"
        renderItem={(step) => (
          <List.Item style={{ flexWrap: 'wrap', gap: 8 }}>
            <div style={{ flex: '1 1 260px' }}>
              <Typography.Text strong>{step.content}</Typography.Text>
              <div>
                <Typography.Text type="secondary">
                  {step.patientName} · {step.planName}
                  {step.serviceName ? ` · ${step.serviceName}` : ''}
                </Typography.Text>
              </div>
              <Space size={4} wrap>
                {step.plannedDate && <Typography.Text type="secondary">Dự kiến {dayjs(step.plannedDate).format('DD/MM/YYYY')}</Typography.Text>}
                <DueTag plannedDate={step.plannedDate} />
              </Space>
            </div>
            {step.serviceId ? (
              <Button type="primary" onClick={() => navigate(`/app/dat-lich?buoc=${step.stepId}`)}>Đặt lịch tái khám</Button>
            ) : (
              <Typography.Text type="secondary">Liên hệ phòng khám để bổ sung dịch vụ</Typography.Text>
            )}
          </List.Item>
        )}
      />
    </Card>
  )
}
