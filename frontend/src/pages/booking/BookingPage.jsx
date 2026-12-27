import { useEffect, useState } from 'react'
import { Alert, Skeleton, Steps, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { useDispatch, useSelector } from 'react-redux'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { ApiError } from '../../api/client'
import { bookingApi } from '../../api/bookingApi'
import { fetchFreeSlots, fetchMyPatients } from '../../store/bookingSlice'
import { fetchNotifications } from '../../store/notificationSlice'
import { errorMessage } from '../../utils/formErrors'
import { ConfirmStep } from './ConfirmStep'
import { DetailStep } from './DetailStep'
import { NoEmailNotice } from './NoEmailNotice'
import { PatientStep } from './PatientStep'
import { ReExamBookingPage } from './ReExamBookingPage'
import { SlotStep } from './SlotStep'

const STEP_TITLES = ['Người khám', 'Thông tin khám', 'Chọn giờ', 'Xác nhận']

const emptyDraft = (patientId = null) => ({
  patientId,
  newPatient: null,
  history: [],
  reason: '',
  serviceIds: [],
  date: dayjs().format('YYYY-MM-DD'),
  scheduleId: null,
  doctorId: null,
  doctorName: null,
  time: null,
})

// Lỗi do khung giờ: quay lại bước chọn giờ để chọn lại
const SLOT_ERRORS = ['SLOT_TAKEN', 'INVALID_SLOT', 'BOOKING_OUT_OF_RANGE', 'PATIENT_TIME_CONFLICT']

// Có ?buoc=ID (từ danh sách cần tái khám hoặc từ thông báo) thì đặt lịch tái khám cho bước đó (BR-44)
export function BookingPage() {
  const [params] = useSearchParams()
  const stepId = Number(params.get('buoc'))
  return stepId ? <ReExamBookingPage key={stepId} stepId={stepId} /> : <NewBookingPage />
}

// Bệnh nhân đặt lịch khám (BR-20 đến BR-25)
function NewBookingPage() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  // ?nguoi=ID (từ thông báo hủy lịch): chọn sẵn người khám đó
  const [params] = useSearchParams()
  const { items: patients, status, error: loadError } = useSelector((state) => state.myPatients)
  const [step, setStep] = useState(0)
  const [draft, setDraft] = useState(() => emptyDraft(Number(params.get('nguoi')) || null))
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    dispatch(fetchMyPatients())
  }, [dispatch])

  const update = (patch) => setDraft((d) => ({ ...d, ...patch }))
  const patient = patients.find((p) => p.patientId === draft.patientId) ?? null

  async function submit() {
    setSubmitting(true)
    setError(null)
    try {
      const result = await bookingApi.book({
        patientId: draft.patientId ?? undefined,
        newPatient: draft.newPatient ?? undefined,
        medicalHistories: draft.history,
        scheduleId: draft.scheduleId,
        appointmentTime: draft.time,
        reason: draft.reason || undefined,
        serviceIds: draft.serviceIds,
      })
      message.success('Đặt lịch thành công')
      // Đặt lịch sinh thông báo ngay; tải lại để chuông không phải chờ lượt tự tải
      dispatch(fetchNotifications())
      navigate(`/app/lich-kham?lich=${result.appointmentId}`)
    } catch (e) {
      if (e instanceof ApiError && SLOT_ERRORS.includes(e.code)) {
        message.error(e.message)
        update({ scheduleId: null, doctorId: null, doctorName: null, time: null })
        dispatch(fetchFreeSlots(draft.date))
        setStep(2)
      } else if (e instanceof ApiError && e.code === 'PATIENT_DUPLICATE') {
        message.error(e.message)
        dispatch(fetchMyPatients())
        update({ patientId: null, newPatient: null })
        setStep(0)
      } else {
        // Lỗi validate từng ô hiện thành một dòng vì các ô nằm ở nhiều bước
        setError(e instanceof ApiError && e.fields ? Object.values(e.fields).join('; ') : errorMessage(e))
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div style={{ maxWidth: 860 }}>
      <Typography.Title level={2}>Đặt lịch khám</Typography.Title>
      <Steps current={step} items={STEP_TITLES.map((title) => ({ title }))} responsive style={{ marginBottom: 24 }} />
      {loadError && <Alert type="error" showIcon message={loadError} style={{ marginBottom: 16 }} />}
      {status === 'idle' || status === 'loading' ? (
        <Skeleton active />
      ) : (
        <>
          {step === 0 && (
            <PatientStep
              patients={patients}
              draft={draft}
              onNext={(patch) => {
                update(patch)
                setStep(1)
              }}
            />
          )}
          {step === 1 && (
            <DetailStep
              patient={patient}
              draft={draft}
              onBack={() => setStep(0)}
              onNext={(patch) => {
                update(patch)
                setStep(2)
              }}
            />
          )}
          {step === 2 && <SlotStep draft={draft} onChange={update} onBack={() => setStep(1)} onNext={() => setStep(3)} />}
          {step === 3 && (
            <>
              <ConfirmStep draft={draft} patient={patient} submitting={submitting} error={error} onBack={() => setStep(2)} onSubmit={submit} />
              <NoEmailNotice />
            </>
          )}
        </>
      )}
    </div>
  )
}
