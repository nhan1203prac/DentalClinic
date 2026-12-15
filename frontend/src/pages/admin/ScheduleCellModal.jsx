import { useState } from 'react'
import { Button, Form, Input, Modal, Popconfirm, Radio, Table, Typography, TimePicker, message } from 'antd'
import dayjs from 'dayjs'
import { scheduleApi } from '../../api/scheduleApi'
import { ConfirmCancelModal } from '../../components/ConfirmCancelModal'
import { EntityFormModal } from '../../components/EntityFormModal'
import { errorMessage } from '../../utils/formErrors'
import { shortTime } from '../../utils/week'

const TIME_FORMAT = 'HH:mm'
const DEFAULT_RANGE = ['08:00', '17:00']

// Sau khi đã hủy và gửi thông báo, vẫn đưa số điện thoại để gọi người không xem tin kịp
function showCancelled(cancelled) {
  Modal.success({
    title: `Đã hủy ${cancelled.length} lịch và gửi thông báo`,
    width: 600,
    content: (
      <>
        <Typography.Paragraph>Lịch gần ngày hoặc người khám không có email thì nên gọi báo thêm.</Typography.Paragraph>
        <Table
          size="small"
          rowKey="appointmentId"
          pagination={false}
          dataSource={cancelled}
          columns={[
            { title: 'Giờ', dataIndex: 'appointmentTime', render: shortTime, width: 70 },
            { title: 'Người khám', dataIndex: 'patientName' },
            { title: 'Điện thoại', dataIndex: 'phone' },
          ]}
        />
      </>
    ),
  })
}

// cell = { doctor, date (yyyy-MM-dd), schedule | null }. onSaved() tải lại lịch tuần.
export function ScheduleCellModal({ cell, weekStart, onClose, onSaved }) {
  const schedule = cell?.schedule
  const hasAppointments = (schedule?.appointmentCount ?? 0) > 0
  // Đổi lịch làm mất lịch hẹn: giữ thay đổi ở đây cho tới khi chủ phòng khám xác nhận
  const [pending, setPending] = useState(null)

  function finish() {
    message.success('Đã lưu lịch làm việc')
    onClose()
    onSaved()
  }

  async function confirmCancel(note) {
    try {
      const result = await scheduleApi.update(schedule.scheduleId, { ...pending.data, cancelAffected: true, message: note })
      setPending(null)
      onClose()
      onSaved()
      showCancelled(result.affectedAppointments)
    } catch (e) {
      message.error(errorMessage(e))
    }
  }

  const initialValues = {
    status: schedule?.status ?? 'lam_viec',
    timeRange: [
      dayjs(schedule ? shortTime(schedule.startTime) : DEFAULT_RANGE[0], TIME_FORMAT),
      dayjs(schedule ? shortTime(schedule.endTime) : DEFAULT_RANGE[1], TIME_FORMAT),
    ],
    note: schedule?.note ?? '',
  }

  async function handleSubmit(values) {
    const [start, end] = values.timeRange
    const startTime = `${start.format(TIME_FORMAT)}:00`
    const endTime = `${end.format(TIME_FORMAT)}:00`
    if (hasAppointments) {
      // Buổi đã có lịch hẹn chỉ đổi được qua PATCH; xem trước để biết lịch hẹn nào bị ảnh hưởng
      const data = { startTime, endTime, status: values.status, note: values.note ?? '' }
      const preview = await scheduleApi.update(schedule.scheduleId, { ...data, dryRun: true })
      if (preview.affectedAppointments.length > 0) {
        setPending({ data, affected: preview.affectedAppointments })
        return
      }
      await scheduleApi.update(schedule.scheduleId, data)
    } else {
      await scheduleApi.saveWeek(weekStart, [{
        doctorId: cell.doctor.doctorId,
        workDate: cell.date,
        startTime: startTime,
        endTime: endTime,
        status: values.status,
        note: values.note || null,
      }])
    }
    finish()
  }

  async function handleDelete() {
    try {
      await scheduleApi.saveWeek(weekStart, [], [{ doctorId: cell.doctor.doctorId, workDate: cell.date }])
      message.success('Đã xóa buổi làm việc')
      onClose()
      onSaved()
    } catch (e) {
      message.error(errorMessage(e))
    }
  }

  return (
    <>
    <EntityFormModal
      title={cell ? `${cell.doctor.fullName} – ${dayjs(cell.date).format('dddd DD/MM/YYYY')}` : ''}
      open={cell !== null}
      initialValues={initialValues}
      onCancel={onClose}
      onSubmit={handleSubmit}
    >
      {hasAppointments && (
        <Typography.Paragraph type="warning">
          Buổi này đã có {schedule.appointmentCount} lịch hẹn. Nếu đổi giờ hoặc chuyển nghỉ, bạn sẽ được xem các lịch hẹn bị ảnh hưởng và xác nhận trước khi hủy.
        </Typography.Paragraph>
      )}
      <Form.Item name="status" label="Trạng thái">
        <Radio.Group optionType="button" buttonStyle="solid" options={[
          { value: 'lam_viec', label: 'Làm việc' },
          { value: 'nghi', label: 'Nghỉ' },
        ]} />
      </Form.Item>
      <Form.Item name="timeRange" label="Giờ làm việc (theo mốc 30 phút)" rules={[{ required: true, message: 'Chọn giờ bắt đầu và kết thúc' }]}>
        <TimePicker.RangePicker format={TIME_FORMAT} minuteStep={30} showSecond={false} needConfirm={false} style={{ width: '100%' }} />
      </Form.Item>
      <Form.Item name="note" label="Ghi chú" rules={[{ max: 255 }]}>
        <Input placeholder="Lý do nghỉ, ghi chú làm thêm..." />
      </Form.Item>
      {schedule && (
        <Popconfirm title="Xóa buổi làm việc này?" onConfirm={handleDelete} okText="Xóa" cancelText="Hủy" disabled={hasAppointments}>
          <Button danger disabled={hasAppointments}>Xóa buổi này</Button>
        </Popconfirm>
      )}
      {hasAppointments && (
        <Typography.Text type="secondary" style={{ marginLeft: 8 }}>
          Buổi đã có lịch hẹn không xóa được, hãy chuyển sang Nghỉ.
        </Typography.Text>
      )}
    </EntityFormModal>
    {pending && (
      <ConfirmCancelModal
        affected={pending.affected}
        action={pending.data.status === 'nghi' ? 'Cho nghỉ' : 'Đổi giờ'}
        onBack={() => setPending(null)}
        onConfirm={confirmCancel}
      />
    )}
    </>
  )
}
