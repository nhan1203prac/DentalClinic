import { useEffect, useState } from 'react'
import { Alert, Button, Card, Form, Input, Popconfirm, Space, Tag, Typography, message } from 'antd'
import { ArrowLeftOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { useNavigate } from 'react-router-dom'
import { examinationApi } from '../../api/examinationApi'
import { AppointmentStatusTag } from '../../components/AppointmentStatusTag'
import { applyFieldErrors, errorMessage } from '../../utils/formErrors'
import { byToothNumber, toToothPayload } from '../../utils/teeth'
import { dropUnperformableRows, stepLabels } from '../../utils/treatment'
import { shortTime } from '../../utils/week'
import { useAssistant } from '../assistant/assistantContext'
import { PatientCard } from './PatientCard'
import { PreviousVisits } from './PreviousVisits'
import { toPayload, toRows } from './detailRows'
import { ServiceDetails } from './ServiceDetails'
import { ToothChart } from './ToothChart'
import { TreatmentPlans } from './TreatmentPlans'

const NOTE_FIELDS = [
  { name: 'symptoms', label: 'Triệu chứng', rows: 3 },
  { name: 'diagnosis', label: 'Chẩn đoán (bắt buộc khi hoàn thành)', rows: 2 },
  { name: 'treatmentContent', label: 'Nội dung điều trị', rows: 3 },
  { name: 'note', label: 'Ghi chú', rows: 2 },
]

const notesOf = (exam) => Object.fromEntries(NOTE_FIELDS.map((f) => [f.name, exam[f.name] ?? '']))

export function ExamEditor({ initialExam }) {
  const navigate = useNavigate()
  const [form] = Form.useForm()
  const [exam, setExam] = useState(initialExam)
  const [rows, setRows] = useState(() => toRows(initialExam.details))
  const [marks, setMarks] = useState(() => byToothNumber(initialExam.teeth))
  const [dirty, setDirty] = useState(false)
  const [busy, setBusy] = useState(null)

  // BR-33: sửa đầy đủ khi đang khám; đã hoàn thành thì bấm "Sửa hồ sơ" mới sửa được phần ghi chép, trong ngày khám
  const editable = exam.status === 'dang_kham'
  const [correcting, setCorrecting] = useState(false)
  const writable = editable || correcting

  // BR-60: trợ lý hiện nút Tóm tắt hồ sơ và Phân tích triệu chứng khi bác sĩ ở trang Khám của lượt đang khám.
  // getSymptoms đọc ô Triệu chứng của form (kể cả chữ chưa lưu)
  const { setExam: setAssistantExam } = useAssistant()
  useEffect(() => {
    if (!editable) {
      return undefined
    }
    setAssistantExam({
      appointmentId: exam.appointmentId,
      patientName: exam.patientName,
      getSymptoms: () => form.getFieldValue('symptoms'),
    })
    return () => setAssistantExam(null)
  }, [editable, exam.appointmentId, exam.patientName, form, setAssistantExam])

  // Cảnh báo khi đóng hoặc tải lại trang lúc còn nội dung chưa lưu
  useEffect(() => {
    if (!dirty) {
      return undefined
    }
    const warn = (e) => {
      e.preventDefault()
      e.returnValue = ''
    }
    window.addEventListener('beforeunload', warn)
    return () => window.removeEventListener('beforeunload', warn)
  }, [dirty])

  // Lưu nội dung khám, sơ đồ răng và dịch vụ; trả true khi tất cả đã lưu.
  // Dịch vụ lưu cuối: hai phần trước gửi lại được, còn dòng dịch vụ mới gửi lại sẽ bị thêm trùng
  async function save() {
    const values = await form.validateFields().catch(() => null)
    if (!values) {
      return false
    }
    if (rows.some((r) => !r.detailId && !r.serviceId)) {
      message.error('Chưa chọn dịch vụ cho dòng mới thêm')
      return false
    }
    try {
      await examinationApi.saveExam(exam.examRecordId, values)
      const withTeeth = await examinationApi.saveTeeth(exam.examRecordId, toToothPayload(marks))
      const saved = rows.length > 0 ? await examinationApi.saveDetails(exam.appointmentId, toPayload(rows)) : withTeeth
      setExam(saved)
      setRows(toRows(saved.details))
      setMarks(byToothNumber(saved.teeth))
      form.setFieldsValue(notesOf(saved))
      setDirty(false)
      return true
    } catch (e) {
      if (!applyFieldErrors(form, e)) {
        message.error(errorMessage(e))
      }
      return false
    }
  }

  // Thay lộ trình vừa đổi mà không tải lại hồ sơ, để không mất nội dung đang gõ
  function changePlan(plan) {
    setExam((prev) => ({
      ...prev,
      plans: prev.plans.some((p) => p.planId === plan.planId)
        ? prev.plans.map((p) => (p.planId === plan.planId ? plan : p))
        : [...prev.plans, plan],
    }))
    setRows((prev) => dropUnperformableRows(prev, plan))
  }

  // BR-41: làm một bước là thêm dòng dịch vụ gắn bước đó; bước đổi trạng thái khi lưu hồ sơ
  function performStep(step) {
    setRows((prev) => [...prev, { key: `s${step.stepId}`, stepId: step.stepId, serviceId: step.serviceId ?? undefined, status: 'da_thuc_hien' }])
    setDirty(true)
    message.info('Đã thêm vào bảng Dịch vụ, bấm "Lưu hồ sơ" để ghi nhận')
  }

  async function saveOnly() {
    setBusy('save')
    if (await save()) {
      message.success('Đã lưu hồ sơ khám')
    }
    setBusy(null)
  }

  async function saveCorrection() {
    setBusy('save')
    if (await save()) {
      setCorrecting(false)
      message.success('Đã sửa hồ sơ khám')
    }
    setBusy(null)
  }

  // Bỏ các thay đổi chưa lưu, trở về bản đang có
  function cancelCorrection() {
    form.setFieldsValue(notesOf(exam))
    setRows(toRows(exam.details))
    setMarks(byToothNumber(exam.teeth))
    setDirty(false)
    setCorrecting(false)
  }

  // Lưu trước rồi mới hoàn thành; backend từ chối nếu thiếu chẩn đoán hoặc còn dịch vụ chưa chốt
  async function complete() {
    setBusy('complete')
    if (await save()) {
      try {
        await examinationApi.changeStatus(exam.appointmentId, 'hoan_thanh')
        setExam((prev) => ({ ...prev, status: 'hoan_thanh', correctable: prev.appointmentDate === dayjs().format('YYYY-MM-DD') }))
        message.success('Đã hoàn thành lượt khám')
      } catch (e) {
        message.error(errorMessage(e))
      }
    }
    setBusy(null)
  }

  // BR-31: bấm nhầm người thì trả về hàng chờ; backend từ chối nếu đã ghi nội dung
  async function giveBack() {
    setBusy('giveBack')
    try {
      await examinationApi.changeStatus(exam.appointmentId, 'da_den')
      setDirty(false)
      message.success('Đã trả về hàng chờ')
      navigate('/app/hang-cho')
    } catch (e) {
      message.error(errorMessage(e))
    }
    setBusy(null)
  }

  const backButton = <Button icon={<ArrowLeftOutlined />} onClick={dirty ? undefined : () => navigate('/app/hang-cho')}>Về hàng chờ</Button>

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: 8 }}>
        {dirty ? (
          <Popconfirm title="Rời trang khi chưa lưu?" okText="Bỏ thay đổi" cancelText="Ở lại" onConfirm={() => navigate('/app/hang-cho')}>
            {backButton}
          </Popconfirm>
        ) : (
          backButton
        )}
        <Typography.Title level={3} style={{ margin: 0 }}>Khám số {exam.queueNumber}</Typography.Title>
        <AppointmentStatusTag status={exam.status} />
        <Typography.Text type="secondary">
          {dayjs(exam.appointmentDate).format('DD/MM/YYYY')} · hẹn {shortTime(exam.appointmentTime)}
        </Typography.Text>
        {editable && (
          <Popconfirm
            title={`Trả ${exam.patientName} về hàng chờ?`}
            description={dirty ? 'Nội dung chưa lưu sẽ mất. Chỉ được khi chưa lưu gì vào hồ sơ.' : 'Chỉ được khi chưa ghi gì vào hồ sơ.'}
            okText="Trả về"
            cancelText="Không"
            onConfirm={giveBack}
          >
            {/* nằm bên phải, tách khỏi nút "Về hàng chờ" (chỉ quay lại danh sách) để không nhầm hai việc */}
            <Button style={{ marginLeft: 'auto' }} loading={busy === 'giveBack'}>Trả bệnh nhân về hàng chờ</Button>
          </Popconfirm>
        )}
      </div>

      {!editable && (
        <Alert
          type={correcting ? 'warning' : 'info'}
          showIcon
          message={
            correcting
              ? 'Đang sửa hồ sơ đã hoàn thành: chỉ sửa được nội dung khám, sơ đồ răng, số răng và ghi chú dịch vụ'
              : exam.status === 'hoan_thanh' ? 'Lượt khám đã hoàn thành, hồ sơ chỉ xem' : 'Bắt đầu khám ở hàng chờ rồi mới ghi hồ sơ được'
          }
          action={exam.correctable && !correcting && <Button size="small" onClick={() => setCorrecting(true)}>Sửa hồ sơ</Button>}
        />
      )}

      <PatientCard
        exam={exam}
        editable={editable}
        // chỉ nối thêm tiền sử, không tải lại cả hồ sơ để không mất nội dung đang gõ
        onHistoryAdded={(history) => setExam((prev) => ({ ...prev, medicalHistories: [...prev.medicalHistories, history] }))}
      />

      <PreviousVisits patientId={exam.patientId} currentExamId={exam.examRecordId} />

      <Card title="Nội dung khám">
        <Form form={form} name="exam" layout="vertical" disabled={!writable} initialValues={notesOf(initialExam)} onValuesChange={() => setDirty(true)}>
          {NOTE_FIELDS.map((f) => (
            <Form.Item key={f.name} name={f.name} label={f.label} rules={[{ max: 5000, message: 'Tối đa 5000 ký tự' }]}>
              <Input.TextArea autoSize={{ minRows: f.rows, maxRows: 10 }} />
            </Form.Item>
          ))}
        </Form>
      </Card>

      <Card title="Sơ đồ răng">
        <ToothChart
          marks={marks}
          previousTeeth={exam.previousTeeth}
          editable={writable}
          onChange={(next) => {
            setMarks(next)
            setDirty(true)
          }}
        />
      </Card>

      <Card title="Lộ trình điều trị">
        <TreatmentPlans
          patientId={exam.patientId}
          plans={exam.plans}
          editable={editable}
          linkedStepIds={rows.map((r) => r.stepId).filter(Boolean)}
          onPlanChanged={changePlan}
          onPerform={performStep}
        />
      </Card>

      <Card title="Dịch vụ">
        <ServiceDetails
          rows={rows}
          stepLabels={stepLabels(exam.plans)}
          editable={editable}
          correcting={correcting}
          onChange={(next) => {
            setRows(next)
            setDirty(true)
          }}
        />
      </Card>

      {editable && (
        <Space wrap style={{ width: '100%', justifyContent: 'flex-end' }}>
          {dirty && <Tag color="warning">Chưa lưu</Tag>}
          <Button loading={busy === 'save'} disabled={busy !== null} onClick={saveOnly}>Lưu hồ sơ</Button>
          <Popconfirm
            title={`Hoàn thành lượt khám của ${exam.patientName}?`}
            description="Sau đó chỉ sửa được phần ghi chép, trong ngày khám."
            okText="Hoàn thành"
            cancelText="Chưa"
            onConfirm={complete}
          >
            <Button type="primary" loading={busy === 'complete'} disabled={busy !== null}>Hoàn thành khám</Button>
          </Popconfirm>
        </Space>
      )}
      {correcting && (
        <Space wrap style={{ width: '100%', justifyContent: 'flex-end' }}>
          {dirty && <Tag color="warning">Chưa lưu</Tag>}
          <Button disabled={busy !== null} onClick={cancelCorrection}>Hủy sửa</Button>
          <Button type="primary" loading={busy === 'save'} disabled={busy !== null} onClick={saveCorrection}>Lưu thay đổi</Button>
        </Space>
      )}
    </Space>
  )
}
