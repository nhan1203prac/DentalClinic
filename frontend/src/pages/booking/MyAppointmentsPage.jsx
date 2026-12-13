import { useEffect, useState } from 'react'
import { Alert, Badge, Button, Popconfirm, Segmented, Select, Space, Table, Tabs, Tag, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { useDispatch, useSelector } from 'react-redux'
import { Link, useSearchParams } from 'react-router-dom'
import { bookingApi } from '../../api/bookingApi'
import { AppointmentStatusTag } from '../../components/AppointmentStatusTag'
import { fetchMyAppointments, fetchMyPatients, fetchReExamSteps } from '../../store/bookingSlice'
import { errorMessage } from '../../utils/formErrors'
import { shortTime } from '../../utils/week'
import { isUrgent } from '../../utils/treatment'
import { ReExamSteps } from './ReExamSteps'

const ALL = 'all'
const UPCOMING_STATUSES = ['da_dat', 'da_den']
const PAGE_SIZE = 10

const startOf = (a) => `${a.appointmentDate}T${a.appointmentTime}`
const isUpcoming = (a) => UPCOMING_STATUSES.includes(a.status) && !dayjs(a.appointmentDate).isBefore(dayjs(), 'day')

// Lịch khám và việc cần tái khám của các người khám thuộc tài khoản. Chọn người khám trước,
// rồi xem lịch hẹn hoặc việc cần tái khám của người đó (BR-26, BR-44)
export function MyAppointmentsPage() {
  const dispatch = useDispatch()
  const { items: appointments, status, error } = useSelector((state) => state.myAppointments)
  const { items: patients } = useSelector((state) => state.myPatients)
  const { items: steps, error: stepsError } = useSelector((state) => state.reExamSteps)
  // ?lich=ID (sau khi đặt, từ thông báo hoặc email): mở đúng người khám và tô lịch đó
  const [params] = useSearchParams()
  const focusId = Number(params.get('lich'))
  const [chosen, setChosen] = useState(null)
  const [tab, setTab] = useState('appointments')
  const [chosenScope, setScope] = useState(null)
  const [chosenPage, setPage] = useState(null)
  const [cancelling, setCancelling] = useState(null)

  useEffect(() => {
    dispatch(fetchMyAppointments())
    dispatch(fetchMyPatients())
    dispatch(fetchReExamSteps())
  }, [dispatch])

  // Mặc định người khám của lịch trên link, không có thì người đầu tiên
  const focus = appointments.find((a) => a.appointmentId === focusId)
  const personId = chosen ?? focus?.patientId ?? patients[0]?.patientId ?? ALL
  const scope = chosenScope ?? (focus && !isUpcoming(focus) ? 'all' : 'upcoming')
  const ofPerson = (item) => personId === ALL || item.patientId === personId
  const myAppointments = appointments.filter(ofPerson)
  const mySteps = steps.filter(ofPerson)
  const upcoming = myAppointments.filter(isUpcoming).sort((a, b) => startOf(a).localeCompare(startOf(b)))
  const shown = scope === 'upcoming' ? upcoming : myAppointments
  const focusIndex = shown.findIndex((a) => a.appointmentId === focusId)
  const page = chosenPage ?? (focusIndex < 0 ? 1 : Math.floor(focusIndex / PAGE_SIZE) + 1)

  async function cancel(id) {
    setCancelling(id)
    try {
      await bookingApi.cancel(id)
      message.success('Đã hủy lịch hẹn')
    } catch (e) {
      message.error(errorMessage(e))
    } finally {
      setCancelling(null)
      // Tải lại cả khi lỗi: lịch có thể vừa quá giờ hoặc đã đổi trạng thái; hủy lịch cũng làm bước cần đặt lại
      dispatch(fetchMyAppointments())
      dispatch(fetchReExamSteps())
    }
  }

  const personOptions = [
    ...patients.map((p) => {
      const count = steps.filter((s) => s.patientId === p.patientId).length
      return { value: p.patientId, label: count > 0 ? `${p.fullName} (${count} việc cần tái khám)` : p.fullName }
    }),
    { value: ALL, label: 'Tất cả người khám' },
  ]

  const columns = [
    {
      title: 'Thời gian',
      render: (_, a) => (
        <>
          <Typography.Text strong>{shortTime(a.appointmentTime)}</Typography.Text>{' '}
          <Typography.Text>{dayjs(a.appointmentDate).format('DD/MM/YYYY')}</Typography.Text>
        </>
      ),
    },
    ...(personId === ALL ? [{ title: 'Người khám', dataIndex: 'patientName' }] : []),
    { title: 'Bác sĩ', dataIndex: 'doctorName', responsive: ['sm'] },
    {
      title: 'Nội dung',
      responsive: ['md'],
      render: (_, a) => (
        <>
          {a.services.map((name, index) => <Tag key={`${name}-${index}`}>{name}</Tag>)}
          {a.reason && <div><Typography.Text type="secondary">{a.reason}</Typography.Text></div>}
          {!a.reason && a.services.length === 0 && '—'}
        </>
      ),
    },
    { title: 'Trạng thái', dataIndex: 'status', render: (value) => <AppointmentStatusTag status={value} /> },
    {
      title: '',
      align: 'right',
      render: (_, a) =>
        a.cancellable && (
          <Popconfirm
            title="Hủy lịch hẹn này?"
            description="Khung giờ sẽ được trả lại cho người khác."
            okText="Hủy lịch"
            cancelText="Giữ lại"
            okButtonProps={{ danger: true }}
            onConfirm={() => cancel(a.appointmentId)}
          >
            <Button danger size="small" loading={cancelling === a.appointmentId}>Hủy lịch</Button>
          </Popconfirm>
        ),
    },
  ]

  return (
    <>
      <Typography.Title level={2}>Lịch khám của tôi</Typography.Title>
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />}
      {stepsError && <Alert type="error" showIcon message={stepsError} style={{ marginBottom: 16 }} />}
      <Space wrap style={{ marginBottom: 8 }}>
        <Typography.Text>Người khám:</Typography.Text>
        <Select style={{ minWidth: 280 }} value={personId} onChange={(value) => { setChosen(value); setPage(null) }} options={personOptions} />
      </Space>
      <Tabs
        activeKey={tab}
        onChange={setTab}
        items={[
          {
            key: 'appointments',
            label: `Lịch hẹn (${upcoming.length} sắp tới)`,
            children: (
              <>
                <Segmented
                  style={{ marginBottom: 12 }}
                  value={scope}
                  onChange={(value) => { setScope(value); setPage(null) }}
                  options={[{ value: 'upcoming', label: 'Sắp tới' }, { value: 'all', label: 'Tất cả' }]}
                />
                <Table
                  rowKey="appointmentId"
                  columns={columns}
                  dataSource={shown}
                  loading={status === 'idle' || status === 'loading'}
                  pagination={{ pageSize: PAGE_SIZE, current: page, onChange: setPage, hideOnSinglePage: true }}
                  onRow={(a) => ({ style: a.appointmentId === focusId ? { background: '#e3efec' } : undefined })}
                  locale={{ emptyText: <>{scope === 'upcoming' ? 'Không có lịch hẹn sắp tới.' : 'Chưa có lịch khám nào.'} <Link to="/app/dat-lich">Đặt lịch ngay</Link></> }}
                />
              </>
            ),
          },
          {
            key: 'reexam',
            label: (
              <Badge dot={mySteps.some(isUrgent)} offset={[6, 0]}>
                Cần tái khám ({mySteps.length})
              </Badge>
            ),
            children: <ReExamSteps steps={mySteps} showPatient={personId === ALL} />,
          },
        ]}
      />
    </>
  )
}
