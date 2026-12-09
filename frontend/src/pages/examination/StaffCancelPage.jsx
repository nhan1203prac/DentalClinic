import { useState } from 'react'
import { Alert, Button, Form, Input, Modal, Space, Table, Tag, Typography, message } from 'antd'
import { ReloadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { useDispatch, useSelector } from 'react-redux'
import { examinationApi } from '../../api/examinationApi'
import { AppointmentStatusTag } from '../../components/AppointmentStatusTag'
import { EntityFormModal } from '../../components/EntityFormModal'
import { useAutoReload } from '../../hooks/useAutoReload'
import { fetchAffected } from '../../store/examinationSlice'
import { errorMessage } from '../../utils/formErrors'
import { shortTime } from '../../utils/week'

const formatDate = (value) => dayjs(value).format('DD/MM/YYYY')

// Nhân viên hủy lịch do bác sĩ nghỉ hoặc đổi giờ làm, mỗi lịch hủy gửi một thông báo (BR-15, BR-50)
export function StaffCancelPage() {
  const dispatch = useDispatch()
  const { items, status, error } = useSelector((state) => state.affected)
  const [selectedIds, setSelectedIds] = useState([])
  const [cancelling, setCancelling] = useState([])
  const [modal, modalHolder] = Modal.useModal()

  useAutoReload(fetchAffected)

  // Bỏ khỏi lựa chọn những lịch đã không còn trong danh sách sau khi tải lại
  const selected = items.filter((a) => selectedIds.includes(a.appointmentId))

  // API hủy từng lịch nên gọi lần lượt; lịch lỗi không chặn các lịch còn lại
  async function cancel({ message: note }) {
    const done = []
    const failed = []
    for (const a of cancelling) {
      try {
        await examinationApi.cancelByStaff(a.appointmentId, note?.trim() || undefined)
        done.push(a)
      } catch (e) {
        failed.push({ ...a, error: errorMessage(e) })
      }
    }
    setCancelling([])
    setSelectedIds([])
    dispatch(fetchAffected())
    if (failed.length === 0) {
      message.success(`Đã hủy ${done.length} lịch và gửi thông báo`)
      return
    }
    modal.warning({
      title: `Hủy được ${done.length}, không hủy được ${failed.length} lịch`,
      content: failed.map((a) => (
        <div key={a.appointmentId}>
          {a.patientName} ({shortTime(a.appointmentTime)} {formatDate(a.appointmentDate)}): {a.error}
        </div>
      )),
      okText: 'Đóng',
    })
  }

  const columns = [
    {
      title: 'Thời gian hẹn',
      width: 130,
      render: (_, a) => (
        <>
          <Typography.Text strong>{shortTime(a.appointmentTime)}</Typography.Text>
          <div>{formatDate(a.appointmentDate)}</div>
        </>
      ),
    },
    {
      title: 'Người khám',
      width: 220,
      render: (_, a) => (
        <>
          <Typography.Text strong>{a.patientName}</Typography.Text>
          <div>{a.phone ? <a href={`tel:${a.phone}`}>{a.phone}</a> : <Typography.Text type="secondary">Không có số điện thoại</Typography.Text>}</div>
          {a.reason && <Typography.Text type="secondary">{a.reason}</Typography.Text>}
        </>
      ),
    },
    {
      title: 'Bác sĩ',
      width: 200,
      render: (_, a) => (
        <>
          {a.doctorName}
          <div>
            {a.cause === 'lo_trinh' ? (
              <Tag color="orange">Bước đã hủy hoặc lộ trình đã dừng</Tag>
            ) : a.scheduleStatus === 'nghi' ? (
              <Tag color="red">Nghỉ</Tag>
            ) : (
              <Tag color="orange">Đổi giờ: {shortTime(a.scheduleStartTime)}–{shortTime(a.scheduleEndTime)}</Tag>
            )}
          </div>
        </>
      ),
    },
    { title: 'Trạng thái', dataIndex: 'status', width: 110, render: (v) => <AppointmentStatusTag status={v} /> },
    {
      title: '',
      align: 'right',
      width: 90,
      render: (_, a) => <Button danger size="small" onClick={() => setCancelling([a])}>Hủy lịch</Button>,
    },
  ]

  return (
    <>
      {modalHolder}
      <Typography.Title level={2}>Lịch cần hủy</Typography.Title>
      <Typography.Paragraph type="secondary">
        Lịch chưa khám thuộc buổi bác sĩ đã nghỉ hoặc nằm ngoài giờ làm mới, hoặc gắn với bước đã hủy hay lộ trình đã dừng. Nên gọi báo người khám trước khi hủy.
      </Typography.Paragraph>
      <Space wrap style={{ marginBottom: 16 }}>
        <Button danger type="primary" disabled={selected.length === 0} onClick={() => setCancelling(selected)}>
          Hủy {selected.length > 0 ? `${selected.length} ` : ''}lịch đã chọn
        </Button>
        <Button icon={<ReloadOutlined />} onClick={() => dispatch(fetchAffected())}>Tải lại</Button>
      </Space>
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />}
      <Table
        rowKey="appointmentId"
        columns={columns}
        dataSource={items}
        rowSelection={{ selectedRowKeys: selected.map((a) => a.appointmentId), onChange: setSelectedIds }}
        loading={status === 'idle' || (status === 'loading' && items.length === 0)}
        pagination={false}
        scroll={{ x: 800 }}
        locale={{ emptyText: 'Không có lịch nào cần hủy' }}
      />

      <EntityFormModal
        open={cancelling.length > 0}
        title={cancelling.length === 1 ? `Hủy lịch của ${cancelling[0].patientName}` : `Hủy ${cancelling.length} lịch`}
        okText="Hủy lịch và gửi thông báo"
        cancelText="Quay lại"
        onCancel={() => setCancelling([])}
        onSubmit={cancel}
      >
        <Typography.Paragraph>
          {cancelling.map((a) => (
            <div key={a.appointmentId}>
              {a.patientName} · {shortTime(a.appointmentTime)} {formatDate(a.appointmentDate)} · {a.doctorName}
            </div>
          ))}
        </Typography.Paragraph>
        <Form.Item name="message" label="Lời nhắn thêm vào thông báo (không bắt buộc)" rules={[{ max: 255, message: 'Tối đa 255 ký tự' }]}>
          <Input.TextArea rows={3} placeholder="Ví dụ: Phòng khám xin lỗi vì sự bất tiện" />
        </Form.Item>
        <Typography.Text type="secondary">Lịch đã hủy không khôi phục được.</Typography.Text>
      </EntityFormModal>
    </>
  )
}
