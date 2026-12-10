import { useState } from 'react'
import { Alert, Button, Drawer, Empty, Input, Skeleton, Table, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { patientApi } from '../../api/patientApi'
import { recordApi } from '../../api/recordApi'
import { useAuth } from '../../auth/useAuth'
import { AffectedAppointmentsModal } from '../../components/AffectedAppointmentsModal'
import { errorMessage } from '../../utils/formErrors'
import { RecordView } from '../record/RecordView'
import { usePlanManagement } from '../record/usePlanManagement'

const MIN_KEYWORD = 2
const PAGE_SIZES = ['5', '10', '20', '50']

// Nhân viên, bác sĩ và chủ phòng khám tra cứu người khám theo tên hoặc số điện thoại của tài khoản, rồi xem hồ sơ
export function PatientSearchPage() {
  const [keyword, setKeyword] = useState('')
  const [query, setQuery] = useState({ keyword: '', page: 1, size: 10 })
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)
  const [hint, setHint] = useState(null)
  const { user } = useAuth()
  const [viewing, setViewing] = useState(null)
  const [cancelling, setCancelling] = useState(null)
  const [record, setRecord] = useState({ id: null, data: null, error: null })

  // Lộ trình sau thay đổi thay vào hồ sơ đang mở
  const manage = usePlanManagement((plan) =>
    setRecord((prev) => (prev.data ? { ...prev, data: { ...prev.data, plans: prev.data.plans.map((p) => (p.planId === plan.planId ? plan : p)) } } : prev)),
  )

  async function load(next) {
    setLoading(true)
    setError(null)
    try {
      setResult(await patientApi.search(next.keyword, next.page, next.size))
      setQuery(next)
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setLoading(false)
    }
  }

  function submit(value) {
    const text = value.trim()
    if (text.length < MIN_KEYWORD) {
      setHint(`Nhập ít nhất ${MIN_KEYWORD} ký tự để tìm`)
      return
    }
    setHint(null)
    load({ keyword: text, page: 1, size: query.size })
  }

  async function reloadRecord(patientId) {
    try {
      const data = await recordApi.record(patientId)
      setRecord((prev) => (prev.id === patientId ? { id: patientId, data, error: null } : prev))
    } catch (e) {
      message.error(errorMessage(e))
    }
  }

  // Nhân viên hủy giúp lịch khi bệnh nhân gọi điện nhờ; hiện lại hộp xác nhận kèm lời nhắn
  const askCancel = (appointment) =>
    setCancelling([{ ...appointment, patientName: viewing.fullName, phone: viewing.phone, cause: 'yeu_cau_benh_nhan' }])

  async function view(patient) {
    setViewing(patient)
    setRecord({ id: patient.patientId, data: null, error: null })
    try {
      const data = await recordApi.record(patient.patientId)
      setRecord((prev) => (prev.id === patient.patientId ? { id: patient.patientId, data, error: null } : prev))
    } catch (e) {
      setRecord((prev) => (prev.id === patient.patientId ? { id: patient.patientId, data: null, error: errorMessage(e) } : prev))
    }
  }

  const columns = [
    { title: 'Họ tên', dataIndex: 'fullName', render: (v) => <Typography.Text strong>{v}</Typography.Text> },
    {
      title: 'Ngày sinh',
      responsive: ['sm'],
      render: (_, p) => `${dayjs(p.dateOfBirth).format('DD/MM/YYYY')} (${dayjs().diff(p.dateOfBirth, 'year')} tuổi)`,
    },
    { title: 'Giới tính', dataIndex: 'gender', responsive: ['md'], render: (v) => v || '—' },
    { title: 'Số điện thoại', dataIndex: 'phone' },
    { title: 'Số lần khám', dataIndex: 'visitCount', align: 'right', responsive: ['md'] },
    {
      title: 'Khám gần nhất',
      dataIndex: 'lastVisitDate',
      responsive: ['lg'],
      render: (v) => (v ? dayjs(v).format('DD/MM/YYYY') : '—'),
    },
    { title: '', align: 'right', render: (_, p) => <Button size="small" type="primary" ghost onClick={() => view(p)}>Xem hồ sơ</Button> },
  ]

  return (
    <>
      <Typography.Title level={2}>Tra cứu bệnh nhân</Typography.Title>
      <Input.Search
        allowClear
        enterButton="Tìm"
        placeholder="Nhập tên hoặc số điện thoại"
        value={keyword}
        loading={loading}
        onChange={(e) => setKeyword(e.target.value)}
        onSearch={submit}
        style={{ maxWidth: 480, marginBottom: 16 }}
      />
      {hint && <Alert type="warning" showIcon message={hint} style={{ marginBottom: 16 }} />}
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />}
      {result === null ? (
        <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Nhập tên hoặc số điện thoại của tài khoản đặt lịch để tìm người khám" />
      ) : (
        <Table
          rowKey="patientId"
          columns={columns}
          dataSource={result.items}
          loading={loading}
          scroll={{ x: 560 }}
          locale={{ emptyText: `Không tìm thấy người khám nào với "${query.keyword}"` }}
          pagination={{
            current: result.page,
            pageSize: result.size,
            total: result.totalElements,
            showSizeChanger: true,
            locale: { items_per_page: '/ trang' },
            pageSizeOptions: PAGE_SIZES,
            hideOnSinglePage: result.totalElements <= Number(PAGE_SIZES[0]),
            showTotal: (total) => `${total} người khám`,
            onChange: (page, size) => load({ keyword: query.keyword, page: size === query.size ? page : 1, size }),
          }}
        />
      )}

      <Drawer
        open={viewing !== null}
        onClose={() => setViewing(null)}
        width="min(760px, 100vw)"
        title={viewing ? `Hồ sơ: ${viewing.fullName}` : ''}
        destroyOnClose
      >
        {record.error && <Alert type="error" showIcon message={record.error} />}
        {!record.error && !record.data && <Skeleton active />}
        {record.data && (
          // chủ phòng khám chỉ xem; dừng lộ trình, hủy bước dành cho nhân viên và bác sĩ, hủy giúp chỉ nhân viên
          <RecordView
            record={record.data}
            manage={user.role === 'chu_phong_kham' ? undefined : manage}
            onCancelAppointment={user.role === 'nhan_vien' ? askCancel : undefined}
          />
        )}
      </Drawer>
      {manage.holder}
      <AffectedAppointmentsModal
        affected={cancelling}
        title="Hủy lịch theo yêu cầu của bệnh nhân"
        onClose={() => setCancelling(null)}
        onCancelled={() => reloadRecord(viewing.patientId)}
      />
    </>
  )
}
