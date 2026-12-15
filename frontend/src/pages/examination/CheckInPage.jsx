import { useMemo, useState } from 'react'
import { Alert, Button, Input, Modal, Popconfirm, Segmented, Space, Table, Tag, Typography, message } from 'antd'
import { ReloadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { useDispatch, useSelector } from 'react-redux'
import { Link } from 'react-router-dom'
import { examinationApi } from '../../api/examinationApi'
import { AppointmentStatusTag } from '../../components/AppointmentStatusTag'
import { useAutoReload } from '../../hooks/useAutoReload'
import { fetchCheckIns } from '../../store/examinationSlice'
import { errorMessage } from '../../utils/formErrors'
import { shortTime } from '../../utils/week'
import { VisitContent } from './VisitContent'

const FILTERS = [
  { value: 'all', label: 'Tất cả' },
  { value: 'waiting', label: 'Chờ tiếp nhận' },
  { value: 'checkedIn', label: 'Đã tiếp nhận' },
]

// Người vắng mặt không còn chờ tiếp nhận; đã tiếp nhận là đã có số thứ tự
const MATCHES = {
  all: () => true,
  waiting: (a) => a.status === 'da_dat',
  checkedIn: (a) => a.queueNumber !== null,
}

// Nhân viên tiếp nhận bệnh nhân đến khám hôm nay và cấp số thứ tự (BR-30)
export function CheckInPage() {
  const dispatch = useDispatch()
  const { items, status, error } = useSelector((state) => state.checkIns)
  const [keyword, setKeyword] = useState('')
  const [filter, setFilter] = useState('all')
  const [checkingIn, setCheckingIn] = useState(null)
  const [modal, modalHolder] = Modal.useModal()

  useAutoReload(fetchCheckIns)

  const rows = useMemo(() => {
    const text = keyword.trim().toLowerCase()
    return items.filter(
      (a) =>
        MATCHES[filter](a) &&
        (!text || a.patientName.toLowerCase().includes(text) || a.phone?.includes(text)),
    )
  }, [items, keyword, filter])

  async function checkIn(appointmentId) {
    setCheckingIn(appointmentId)
    try {
      const result = await examinationApi.checkIn(appointmentId)
      modal.success({
        title: `Số thứ tự ${result.queueNumber}`,
        content: `${result.patientName} chờ khám với ${result.doctorName}.`,
        okText: 'Đóng',
      })
    } catch (e) {
      message.error(errorMessage(e))
    } finally {
      setCheckingIn(null)
      // Tải lại cả khi lỗi: lịch có thể vừa bị hủy hoặc người khác đã tiếp nhận
      dispatch(fetchCheckIns())
    }
  }

  const columns = [
    { title: 'Giờ hẹn', dataIndex: 'appointmentTime', width: 90, render: (v) => <Typography.Text strong>{shortTime(v)}</Typography.Text> },
    {
      title: 'Người khám',
      render: (_, a) => (
        <>
          <Typography.Text strong>{a.patientName}</Typography.Text>
          <div>
            <Typography.Text type="secondary">
              {dayjs(a.dateOfBirth).format('DD/MM/YYYY')}
              {a.phone ? ` · ${a.phone}` : ''}
            </Typography.Text>
          </div>
        </>
      ),
    },
    { title: 'Bác sĩ', dataIndex: 'doctorName', responsive: ['sm'] },
    { title: 'Nội dung', responsive: ['lg'], render: (_, a) => <VisitContent services={a.services} reason={a.reason} /> },
    { title: 'Trạng thái', dataIndex: 'status', responsive: ['md'], render: (v) => <AppointmentStatusTag status={v} /> },
    {
      title: 'Số thứ tự',
      align: 'right',
      render: (_, a) => {
        if (a.queueNumber !== null) {
          return <Typography.Text strong style={{ fontSize: 20 }}>{a.queueNumber}</Typography.Text>
        }
        if (a.status !== 'da_dat') {
          return '—'
        }
        // buổi đã nghỉ thì không tiếp nhận; lịch sót được hủy giúp ở Tra cứu bệnh nhân (BR-47)
        if (a.doctorOff) {
          return <Link to="/app/benh-nhan"><Tag color="red" style={{ marginInlineEnd: 0 }}>Bác sĩ nghỉ · hủy lịch</Tag></Link>
        }
        return (
          <Popconfirm
            title={`Tiếp nhận ${a.patientName}?`}
            okText="Tạo hồ sơ"
            cancelText="Chưa"
            onConfirm={() => checkIn(a.appointmentId)}
          >
            <Button type="primary" size="small" loading={checkingIn === a.appointmentId}>Tạo hồ sơ khám</Button>
          </Popconfirm>
        )
      },
    },
  ]

  return (
    <>
      {modalHolder}
      <Typography.Title level={2}>Tiếp nhận hôm nay</Typography.Title>
      <Typography.Paragraph type="secondary">{dayjs().format('dddd, DD/MM/YYYY')}</Typography.Paragraph>
      <Space wrap style={{ marginBottom: 16 }}>
        <Input.Search allowClear placeholder="Tìm theo tên hoặc số điện thoại" value={keyword} onChange={(e) => setKeyword(e.target.value)} style={{ width: 280 }} />
        <Segmented options={FILTERS} value={filter} onChange={setFilter} />
        <Button icon={<ReloadOutlined />} onClick={() => dispatch(fetchCheckIns())}>Tải lại</Button>
      </Space>
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />}
      <Table
        rowKey="appointmentId"
        columns={columns}
        dataSource={rows}
        // Tải lại định kỳ không che bảng đang xem
        loading={status === 'idle' || (status === 'loading' && items.length === 0)}
        pagination={false}
        locale={{ emptyText: items.length === 0 ? 'Hôm nay chưa có lịch hẹn nào' : 'Không có lịch hẹn phù hợp' }}
      />
    </>
  )
}
