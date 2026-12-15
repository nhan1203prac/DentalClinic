import { useState } from 'react'
import { Alert, Button, Input, List, Modal, Space, Tag, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { examinationApi } from '../api/examinationApi'
import { errorMessage } from '../utils/formErrors'
import { shortTime } from '../utils/week'

const CAUSES = {
  lo_trinh: { color: 'orange', label: 'Bước đã hủy hoặc lộ trình đã dừng' },
  lich_lam_viec: { color: 'red', label: 'Bác sĩ nghỉ hoặc đổi giờ' },
  yeu_cau_benh_nhan: { color: 'blue', label: 'Theo yêu cầu của bệnh nhân' },
}

// Cảnh báo các lịch hẹn chưa khám bị ảnh hưởng sau khi dừng lộ trình hoặc hủy bước (BR-46):
// người xử lý báo cho người khám rồi hủy từng lịch hoặc tất cả, mỗi lịch hủy gửi thông báo và email.
// affected: danh sách lịch (null hoặc rỗng thì không hiện); onClose gọi khi đóng hoặc đã xử lý hết;
// onCancelled gọi sau mỗi lần hủy xong; title thay tiêu đề mặc định (vd khi nhân viên hủy giúp bệnh nhân)
export function AffectedAppointmentsModal({ affected, onClose, onCancelled, title }) {
  // Dựng lại hộp mỗi khi có danh sách mới để trạng thái từng dòng luôn bắt đầu từ đầu
  return affected?.length ? <Body key={affected.map((a) => a.appointmentId).join('-')} affected={affected} onClose={onClose} onCancelled={onCancelled} title={title} /> : null
}

function Body({ affected, onClose, onCancelled, title }) {
  const [rows, setRows] = useState(() => affected.map((a) => ({ ...a, state: 'pending' })))
  const [note, setNote] = useState('')
  const [working, setWorking] = useState(false)

  const pending = rows.filter((r) => r.state !== 'done')
  // Chỉ một lịch thì nút trên dòng trùng với nút ở chân hộp nên bỏ nút trên dòng
  const single = rows.length === 1

  async function cancelRows(targets) {
    setWorking(true)
    let failed = 0
    for (const target of targets) {
      try {
        await examinationApi.cancelByStaff(target.appointmentId, note.trim() || undefined)
        setRows((prev) => prev.map((r) => (r.appointmentId === target.appointmentId ? { ...r, state: 'done' } : r)))
        onCancelled?.()
      } catch (e) {
        failed += 1
        setRows((prev) => prev.map((r) => (r.appointmentId === target.appointmentId ? { ...r, state: 'failed', error: errorMessage(e) } : r)))
      }
    }
    setWorking(false)
    if (failed === 0) {
      message.success(`Đã hủy ${targets.length} lịch và gửi thông báo`)
      if (targets.length === pending.length) {
        onClose()
      }
    }
  }

  return (
    <Modal
      open
      title={title ?? `${pending.length} lịch hẹn chưa khám bị ảnh hưởng`}
      onCancel={onClose}
      maskClosable={false}
      width={680}
      footer={
        <Space>
          <Button onClick={onClose} disabled={working}>Để sau</Button>
          <Button type="primary" danger disabled={pending.length === 0} loading={working} onClick={() => cancelRows(pending)}>
            {single ? 'Hủy lịch này' : `Hủy tất cả (${pending.length})`}
          </Button>
        </Space>
      }
    >
      <Alert
        type="warning"
        showIcon
        style={{ marginBottom: 12 }}
        message="Nên gọi báo cho người khám trước khi hủy. Lịch chưa hủy vẫn còn giữ khung giờ và không bị ghi vắng mặt."
      />
      <Input.TextArea
        rows={2}
        maxLength={255}
        value={note}
        onChange={(e) => setNote(e.target.value)}
        placeholder="Lời nhắn thêm vào thông báo (không bắt buộc)"
        style={{ marginBottom: 12 }}
      />
      <List
        dataSource={rows}
        rowKey="appointmentId"
        renderItem={(a) => (
          <List.Item
            actions={[
              a.state === 'done' ? (
                <Tag color="green" key="done">Đã hủy</Tag>
              ) : !single && (
                <Button key="cancel" danger size="small" disabled={working} onClick={() => cancelRows([a])}>Hủy lịch</Button>
              ),
            ]}
          >
            <div>
              <Typography.Text strong>{a.patientName}</Typography.Text>{' '}
              <Typography.Text type="secondary">{a.phone ? <a href={`tel:${a.phone}`}>{a.phone}</a> : 'Không có số điện thoại'}</Typography.Text>
              <div>
                {shortTime(a.appointmentTime)} {dayjs(a.appointmentDate).format('DD/MM/YYYY')} · {a.doctorName}{' '}
                <Tag color={CAUSES[a.cause]?.color}>{CAUSES[a.cause]?.label ?? a.cause}</Tag>
              </div>
              {a.state === 'failed' && <Typography.Text type="danger">{a.error}</Typography.Text>}
            </div>
          </List.Item>
        )}
      />
    </Modal>
  )
}
