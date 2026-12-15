import { useState } from 'react'
import { Alert, Input, Modal, Table, Tag } from 'antd'
import dayjs from 'dayjs'
import { shortTime } from '../utils/week'

const STATUS = { da_dat: 'Đã đặt', da_den: 'Đã đến' }

// Xác nhận một lần trước một thay đổi kéo theo hủy lịch hẹn (BR-15, BR-46).
// action là tên thay đổi, đặt trước "và hủy N lịch" trên nút
export function ConfirmCancelModal({ affected, action, onBack, onConfirm }) {
  const [note, setNote] = useState('')
  const [working, setWorking] = useState(false)

  async function confirm() {
    setWorking(true)
    await onConfirm(note.trim() || undefined)
    setWorking(false)
  }

  return (
    <Modal
      open
      width={720}
      title={`${affected.length} lịch hẹn sẽ bị hủy`}
      okText={`${action} và hủy ${affected.length} lịch`}
      cancelText="Không đổi"
      okButtonProps={{ danger: true }}
      confirmLoading={working}
      maskClosable={false}
      onOk={confirm}
      onCancel={working ? undefined : onBack}
    >
      <Alert
        type="warning"
        showIcon
        style={{ marginBottom: 12 }}
        message="Người đặt sẽ nhận thông báo và email đề nghị đặt lại. Lịch đã hủy không khôi phục được."
      />
      <Table
        size="small"
        rowKey="appointmentId"
        pagination={false}
        scroll={{ y: 260 }}
        dataSource={affected}
        columns={[
          { title: 'Giờ', dataIndex: 'appointmentTime', render: shortTime, width: 70 },
          // Lịch của một buổi làm việc cùng ngày nên không có cột này
          ...(affected[0]?.appointmentDate ? [{ title: 'Ngày', dataIndex: 'appointmentDate', render: (v) => dayjs(v).format('DD/MM/YYYY'), width: 110 }] : []),
          { title: 'Người khám', dataIndex: 'patientName' },
          { title: 'Điện thoại', dataIndex: 'phone' },
          { title: 'Trạng thái', dataIndex: 'status', render: (v) => <Tag>{STATUS[v] ?? v}</Tag> },
        ]}
      />
      <Input.TextArea
        rows={2}
        maxLength={255}
        value={note}
        onChange={(e) => setNote(e.target.value)}
        placeholder="Lời nhắn thêm vào thông báo (không bắt buộc)"
        style={{ marginTop: 12 }}
      />
    </Modal>
  )
}
