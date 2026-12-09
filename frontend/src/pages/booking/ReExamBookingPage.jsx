import { useEffect, useState } from 'react'
import { Alert, Button, Descriptions, Input, Result, Skeleton, Steps, Typography } from 'antd'
import dayjs from 'dayjs'
import { useDispatch, useSelector } from 'react-redux'
import { Link, useNavigate } from 'react-router-dom'
import { ApiError } from '../../api/client'
import { bookingApi } from '../../api/bookingApi'
import { fetchFreeSlots, fetchReExamSteps } from '../../store/bookingSlice'
import { errorMessage } from '../../utils/formErrors'
import { shortTime } from '../../utils/week'
import { MAX_BOOKING_DAYS } from './bookingConstants'
import { SlotStep } from './SlotStep'

const DATE_FORMAT = 'YYYY-MM-DD'

// Lỗi do khung giờ: quay lại bước chọn giờ để chọn lại
const SLOT_ERRORS = ['SLOT_TAKEN', 'INVALID_SLOT', 'BOOKING_OUT_OF_RANGE', 'PATIENT_TIME_CONFLICT']

// Ngày dự kiến nếu còn đặt được, không thì hôm nay
function defaultDate(plannedDate) {
  const today = dayjs().startOf('day')
  const planned = plannedDate ? dayjs(plannedDate) : null
  const ok = planned && !planned.isBefore(today) && planned.isBefore(today.add(MAX_BOOKING_DAYS, 'day'))
  return (ok ? planned : today).format(DATE_FORMAT)
}

// Đặt lịch tái khám từ một bước của lộ trình (BR-44): người khám và dịch vụ theo bước,
// bệnh nhân chọn ngày giờ và có thể đổi bác sĩ
export function ReExamBookingPage({ stepId }) {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const { items, status, error: loadError } = useSelector((state) => state.reExamSteps)
  const step = items.find((s) => s.stepId === stepId)
  const [stage, setStage] = useState(0)
  const [draft, setDraft] = useState(null)
  const [reason, setReason] = useState(null)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState(null)
  const [booked, setBooked] = useState(null)

  useEffect(() => {
    dispatch(fetchReExamSteps())
  }, [dispatch])

  const update = (patch) => setDraft((d) => ({ ...d, ...patch }))

  // Điền sẵn khi đã có bước; đặt xong danh sách đổi nên không dựng lại nháp
  if (step && !draft && !booked) {
    setDraft({ date: defaultDate(step.plannedDate), scheduleId: null, doctorId: null, doctorName: null, time: null })
    setReason(`Tái khám: ${step.content}`)
  }

  async function submit() {
    setSubmitting(true)
    setError(null)
    try {
      const result = await bookingApi.bookReExam({
        stepId,
        scheduleId: draft.scheduleId,
        appointmentTime: draft.time,
        reason: reason.trim() || undefined,
      })
      setBooked(result)
      dispatch(fetchReExamSteps())
    } catch (e) {
      if (e instanceof ApiError && SLOT_ERRORS.includes(e.code)) {
        setError(e.message)
        update({ scheduleId: null, doctorId: null, doctorName: null, time: null })
        dispatch(fetchFreeSlots(draft.date))
        setStage(0)
      } else {
        setError(e instanceof ApiError && e.fields ? Object.values(e.fields).join('; ') : errorMessage(e))
      }
    } finally {
      setSubmitting(false)
    }
  }

  if (booked) {
    return (
      <Result
        status="success"
        title="Đặt lịch tái khám thành công"
        subTitle={`${booked.patientName} khám với ${booked.doctorName} lúc ${shortTime(booked.appointmentTime)} ngày ${dayjs(booked.appointmentDate).format('DD/MM/YYYY')}`}
        extra={<Button type="primary" onClick={() => navigate('/app/lich-kham')}>Xem lịch khám của tôi</Button>}
      />
    )
  }
  if (status === 'idle' || status === 'loading') {
    return <Skeleton active />
  }
  if (loadError) {
    return <Alert type="error" showIcon message={loadError} />
  }
  if (!step) {
    // Bước đã có lịch, đã làm xong, đã hủy hoặc lộ trình đã dừng
    return (
      <Result
        status="info"
        title="Bước này hiện không cần đặt lịch"
        subTitle="Có thể bước đã có lịch hẹn, đã thực hiện, đã hủy hoặc lộ trình đã dừng. Hãy xem danh sách cần tái khám."
        extra={<Link to="/app/lich-kham"><Button type="primary">Về lịch khám của tôi</Button></Link>}
      />
    )
  }

  return (
    <>
      <Typography.Title level={2}>Đặt lịch tái khám</Typography.Title>
      <Descriptions bordered size="small" column={1} style={{ marginBottom: 24 }}>
        <Descriptions.Item label="Người khám">{step.patientName}</Descriptions.Item>
        <Descriptions.Item label="Lộ trình">{step.planName}</Descriptions.Item>
        <Descriptions.Item label="Bước">{step.content}</Descriptions.Item>
        <Descriptions.Item label="Dịch vụ">{step.serviceName}</Descriptions.Item>
        {step.plannedDate && <Descriptions.Item label="Ngày dự kiến">{dayjs(step.plannedDate).format('DD/MM/YYYY')}</Descriptions.Item>}
      </Descriptions>
      <Steps current={stage} items={[{ title: 'Chọn giờ' }, { title: 'Xác nhận' }]} responsive style={{ marginBottom: 24 }} />
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />}
      {stage === 0 && (
        <SlotStep
          draft={draft}
          onChange={update}
          preferredDoctorId={step.doctorId}
          onBack={() => navigate('/app/lich-kham')}
          onNext={() => {
            setError(null)
            setStage(1)
          }}
        />
      )}
      {stage === 1 && (
        <>
          <Descriptions bordered size="small" column={1}>
            <Descriptions.Item label="Bác sĩ">{draft.doctorName}</Descriptions.Item>
            <Descriptions.Item label="Thời gian">
              {shortTime(draft.time)} ngày {dayjs(draft.date).format('DD/MM/YYYY')}
            </Descriptions.Item>
            <Descriptions.Item label="Lý do khám">
              <Input.TextArea rows={2} maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} />
            </Descriptions.Item>
          </Descriptions>
          <div style={{ marginTop: 16, display: 'flex', justifyContent: 'space-between' }}>
            <Button onClick={() => setStage(0)} disabled={submitting}>Quay lại</Button>
            <Button type="primary" loading={submitting} onClick={submit}>Xác nhận đặt lịch</Button>
          </div>
        </>
      )}
    </>
  )
}
