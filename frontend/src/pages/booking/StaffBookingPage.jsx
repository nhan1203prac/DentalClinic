import { useState } from 'react'
import { Alert, Button, Input, Result, Steps, Table, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { useDispatch } from 'react-redux'
import { ApiError } from '../../api/client'
import { bookingApi } from '../../api/bookingApi'
import { patientApi } from '../../api/patientApi'
import { fetchFreeSlots } from '../../store/bookingSlice'
import { errorMessage } from '../../utils/formErrors'
import { shortTime } from '../../utils/week'
import { ConfirmStep } from './ConfirmStep'
import { DetailStep } from './DetailStep'
import { SlotStep } from './SlotStep'

const STEP_TITLES = ['Chọn bệnh nhân', 'Thông tin khám', 'Chọn giờ', 'Xác nhận']
const MIN_KEYWORD = 2
const SLOT_ERRORS = ['SLOT_TAKEN', 'INVALID_SLOT', 'BOOKING_OUT_OF_RANGE', 'PATIENT_TIME_CONFLICT']

const emptyDraft = () => ({
  history: [],
  reason: '',
  serviceIds: [],
  date: dayjs().format('YYYY-MM-DD'),
  scheduleId: null,
  doctorId: null,
  doctorName: null,
  time: null,
})

// Nhân viên đặt lịch hộ cho bệnh nhân đã có hồ sơ (gọi điện hoặc đến trực tiếp). Dùng lại các bước chọn giờ,
// thông tin khám và xác nhận của bệnh nhân nên cùng quy tắc khung giờ (BR-20 đến BR-25)
export function StaffBookingPage() {
  const dispatch = useDispatch()
  const [step, setStep] = useState(0)
  const [patient, setPatient] = useState(null)
  const [draft, setDraft] = useState(emptyDraft)
  const [keyword, setKeyword] = useState('')
  const [result, setResult] = useState({ items: [], loading: false, error: null, searched: false })
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState(null)
  const [booked, setBooked] = useState(null)

  const update = (patch) => setDraft((d) => ({ ...d, ...patch }))

  async function search(value) {
    const text = value.trim()
    if (text.length < MIN_KEYWORD) {
      setResult({ items: [], loading: false, error: `Nhập ít nhất ${MIN_KEYWORD} ký tự để tìm`, searched: false })
      return
    }
    setResult((r) => ({ ...r, loading: true, error: null }))
    try {
      const page = await patientApi.search(text, 1, 10)
      setResult({ items: page.items, loading: false, error: null, searched: true })
    } catch (e) {
      setResult({ items: [], loading: false, error: errorMessage(e), searched: false })
    }
  }

  async function submit() {
    setSubmitting(true)
    setError(null)
    try {
      setBooked(
        await bookingApi.bookForPatient({
          patientId: patient.patientId,
          medicalHistories: draft.history,
          scheduleId: draft.scheduleId,
          appointmentTime: draft.time,
          reason: draft.reason || undefined,
          serviceIds: draft.serviceIds,
        }),
      )
    } catch (e) {
      if (e instanceof ApiError && SLOT_ERRORS.includes(e.code)) {
        message.error(e.message)
        update({ scheduleId: null, doctorId: null, doctorName: null, time: null })
        dispatch(fetchFreeSlots(draft.date))
        setStep(2)
      } else {
        setError(errorMessage(e))
      }
    } finally {
      setSubmitting(false)
    }
  }

  function reset() {
    setBooked(null)
    setPatient(null)
    setDraft(emptyDraft())
    setError(null)
    setStep(0)
  }

  if (booked) {
    return (
      <Result
        status="success"
        title="Đã đặt lịch hộ"
        subTitle={`${booked.patientName} · ${booked.doctorName} · ${shortTime(booked.appointmentTime)} ngày ${dayjs(booked.appointmentDate).format('DD/MM/YYYY')}`}
        extra={<Button type="primary" onClick={reset}>Đặt cho bệnh nhân khác</Button>}
      />
    )
  }

  const columns = [
    { title: 'Họ tên', dataIndex: 'fullName' },
    { title: 'Ngày sinh', dataIndex: 'dateOfBirth', render: (v) => dayjs(v).format('DD/MM/YYYY') },
    { title: 'Số điện thoại', dataIndex: 'phone' },
    {
      title: '',
      key: 'pick',
      render: (_, row) => (
        <Button
          type="primary"
          size="small"
          onClick={() => {
            setPatient(row)
            setStep(1)
          }}
        >
          Chọn
        </Button>
      ),
    },
  ]

  return (
    <div style={{ maxWidth: 860 }}>
      <Typography.Title level={4}>Đặt lịch hộ bệnh nhân</Typography.Title>
      <Steps current={step} items={STEP_TITLES.map((title) => ({ title }))} size="small" responsive style={{ marginBottom: 24 }} />
      {patient && step > 0 && (
        <Alert type="info" showIcon style={{ marginBottom: 16 }} message={`Bệnh nhân: ${patient.fullName} · ${dayjs(patient.dateOfBirth).format('DD/MM/YYYY')} · ${patient.phone}`} />
      )}

      {step === 0 && (
        <>
          <Input.Search
            placeholder="Tên hoặc số điện thoại của bệnh nhân"
            enterButton="Tìm"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            onSearch={search}
            loading={result.loading}
            allowClear
            style={{ marginBottom: 16 }}
          />
          {result.error && <Alert type="warning" showIcon message={result.error} style={{ marginBottom: 16 }} />}
          {(result.searched || result.items.length > 0) && (
            <Table rowKey="patientId" size="small" columns={columns} dataSource={result.items} pagination={false} scroll={{ x: true }} locale={{ emptyText: 'Không tìm thấy bệnh nhân' }} />
          )}
          <Typography.Paragraph type="secondary" style={{ marginTop: 16 }}>
            Chỉ đặt hộ được cho bệnh nhân đã có hồ sơ. Người chưa có hồ sơ cần đăng ký tài khoản và tự đặt lần đầu.
          </Typography.Paragraph>
        </>
      )}
      {step === 1 && <DetailStep patient={null} draft={draft} onBack={() => setStep(0)} onNext={(values) => { update(values); setStep(2) }} />}
      {step === 2 && <SlotStep draft={draft} onChange={update} onBack={() => setStep(1)} onNext={() => setStep(3)} />}
      {step === 3 && <ConfirmStep draft={draft} patient={patient} submitting={submitting} error={error} onBack={() => setStep(2)} onSubmit={submit} />}
    </div>
  )
}
