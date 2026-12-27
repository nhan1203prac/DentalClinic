import { useState } from 'react'
import { Alert, Button, Popconfirm, Space, Table, Typography, message } from 'antd'
import { ReloadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { useDispatch, useSelector } from 'react-redux'
import { useNavigate } from 'react-router-dom'
import { examinationApi } from '../../api/examinationApi'
import { AppointmentStatusTag } from '../../components/AppointmentStatusTag'
import { useAutoReload } from '../../hooks/useAutoReload'
import { fetchQueue } from '../../store/examinationSlice'
import { errorMessage } from '../../utils/formErrors'
import { shortTime } from '../../utils/week'
import { VisitContent } from './VisitContent'

// Hàng chờ hôm nay của bác sĩ (BR-31). Hoàn thành lượt khám làm ở màn khám vì cần chẩn đoán và chốt dịch vụ
export function QueuePage() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const { items, status, error } = useSelector((state) => state.queue)
  const [starting, setStarting] = useState(null)

  useAutoReload(fetchQueue)

  async function start(visit) {
    setStarting(visit.appointmentId)
    try {
      await examinationApi.changeStatus(visit.appointmentId, 'dang_kham')
      navigate(`/app/kham/${visit.examRecordId}`)
    } catch (e) {
      message.error(errorMessage(e))
      dispatch(fetchQueue())
    } finally {
      setStarting(null)
    }
  }

  // BR-31: trả về hàng chờ khi bấm nhầm người; backend chỉ cho khi hồ sơ còn trống
  async function giveBack(visit) {
    try {
      await examinationApi.changeStatus(visit.appointmentId, 'da_den')
      message.success('Đã trả về hàng chờ')
    } catch (e) {
      message.error(errorMessage(e))
    }
    dispatch(fetchQueue())
  }

  const waiting = items.filter((v) => v.status === 'da_den').length

  const columns = [
    { title: 'STT', dataIndex: 'queueNumber', width: 70, render: (v) => <Typography.Text strong style={{ fontSize: 20 }}>{v}</Typography.Text> },
    {
      title: 'Người khám',
      render: (_, v) => (
        <>
          <Typography.Text strong>{v.patientName}</Typography.Text>
          <div>
            <Typography.Text type="secondary">
              {dayjs().diff(v.dateOfBirth, 'year')} tuổi
              {v.gender ? ` · ${v.gender}` : ''}
            </Typography.Text>
          </div>
        </>
      ),
    },
    { title: 'Giờ hẹn', dataIndex: 'appointmentTime', width: 90, responsive: ['md'], render: shortTime },
    { title: 'Nội dung', responsive: ['lg'], render: (_, v) => <VisitContent services={v.services} reason={v.reason} /> },
    { title: 'Trạng thái', dataIndex: 'status', responsive: ['sm'], render: (v) => <AppointmentStatusTag status={v} /> },
    {
      title: '',
      align: 'right',
      render: (_, v) => {
        if (v.status === 'da_den') {
          return (
            <Popconfirm
              title={`Bắt đầu khám ${v.patientName}?`}
              description="Mỗi lúc chỉ khám một người."
              okText="Bắt đầu"
              cancelText="Chưa"
              onConfirm={() => start(v)}
            >
              <Button type="primary" size="small" loading={starting === v.appointmentId}>
                Bắt đầu khám
              </Button>
            </Popconfirm>
          )
        }
        if (v.status === 'dang_kham') {
          return (
            <Space size={4}>
              <Popconfirm
                title={`Trả ${v.patientName} về hàng chờ?`}
                description="Chỉ được khi chưa ghi gì vào hồ sơ."
                okText="Trả về"
                cancelText="Không"
                onConfirm={() => giveBack(v)}
              >
                <Button size="small">Trả về hàng chờ</Button>
              </Popconfirm>
              <Button type="primary" ghost size="small" onClick={() => navigate(`/app/kham/${v.examRecordId}`)}>Mở màn khám</Button>
            </Space>
          )
        }
        if (v.status === 'hoan_thanh') {
          return <Button type="link" size="small" onClick={() => navigate(`/app/kham/${v.examRecordId}`)}>Xem hồ sơ</Button>
        }
        return null
      },
    },
  ]

  return (
    <>
      <Typography.Title level={2}>Hàng chờ hôm nay</Typography.Title>
      <Space wrap style={{ marginBottom: 16 }}>
        <Typography.Text type="secondary">
          {dayjs().format('dddd, DD/MM/YYYY')} · {waiting} người đang chờ
        </Typography.Text>
        <Button icon={<ReloadOutlined />} onClick={() => dispatch(fetchQueue())}>Tải lại</Button>
      </Space>
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />}
      <Table
        rowKey="appointmentId"
        columns={columns}
        dataSource={items}
        loading={status === 'idle' || (status === 'loading' && items.length === 0)}
        pagination={false}
        locale={{ emptyText: 'Chưa có bệnh nhân nào được tiếp nhận' }}
      />
    </>
  )
}
