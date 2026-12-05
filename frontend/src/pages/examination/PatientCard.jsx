import { useState } from 'react'
import { Alert, Button, Card, Descriptions, Form, Input, List, Select, Space, Tag, Typography, message } from 'antd'
import { PlusOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { examinationApi } from '../../api/examinationApi'
import { EntityFormModal } from '../../components/EntityFormModal'
import { HISTORY_TYPES, historyLabel } from '../booking/bookingConstants'

const TAG_COLORS = { di_ung: 'red', benh_nen: 'orange', thuoc_dang_dung: 'gold', can_thiep_rang: 'blue' }

const namesOf = (histories, type) => histories.filter((h) => h.historyType === type).map((h) => h.historyName).join(', ')

// Thông tin người khám và cảnh báo tiền sử: dị ứng đỏ, bệnh nền và thuốc đang dùng vàng
export function PatientCard({ exam, editable, onHistoryAdded }) {
  const [adding, setAdding] = useState(false)
  const histories = exam.medicalHistories
  const allergies = namesOf(histories, 'di_ung')
  const conditions = ['benh_nen', 'thuoc_dang_dung']
    .map((type) => [historyLabel(type), namesOf(histories, type)])
    .filter(([, names]) => names)

  async function addHistory(values) {
    const history = await examinationApi.addHistory(exam.patientId, values)
    onHistoryAdded(history)
    setAdding(false)
    message.success('Đã thêm tiền sử')
  }

  return (
    <Card title={exam.patientName}>
      <Space direction="vertical" size="middle" style={{ width: '100%' }}>
        {allergies && <Alert type="error" showIcon message={<Typography.Text strong>Dị ứng: {allergies}</Typography.Text>} />}
        {conditions.length > 0 && (
          <Alert type="warning" showIcon message={conditions.map(([label, names]) => <div key={label}>{label}: {names}</div>)} />
        )}
        <Descriptions size="small" column={{ xs: 1, sm: 2 }}>
          <Descriptions.Item label="Ngày sinh">
            {dayjs(exam.dateOfBirth).format('DD/MM/YYYY')} ({dayjs().diff(exam.dateOfBirth, 'year')} tuổi)
          </Descriptions.Item>
          <Descriptions.Item label="Giới tính">{exam.gender || '—'}</Descriptions.Item>
          <Descriptions.Item label="Địa chỉ">{exam.address || '—'}</Descriptions.Item>
          <Descriptions.Item label="Lý do khám">{exam.reason || '—'}</Descriptions.Item>
        </Descriptions>
        <List
          size="small"
          header={<Typography.Text strong>Tiền sử</Typography.Text>}
          dataSource={histories}
          rowKey="historyId"
          locale={{ emptyText: 'Chưa ghi nhận tiền sử, nên hỏi lại người khám' }}
          renderItem={(h) => (
            <List.Item>
              <div>
                <Tag color={TAG_COLORS[h.historyType]}>{historyLabel(h.historyType)}</Tag>
                {h.historyName}
                {h.note && <Typography.Text type="secondary"> · {h.note}</Typography.Text>}
              </div>
              {h.recordedAt && <Typography.Text type="secondary">{dayjs(h.recordedAt).format('DD/MM/YYYY')}</Typography.Text>}
            </List.Item>
          )}
        />
        {editable && <Button icon={<PlusOutlined />} onClick={() => setAdding(true)}>Bổ sung tiền sử</Button>}
      </Space>

      <EntityFormModal open={adding} title="Bổ sung tiền sử" initialValues={{ historyType: 'di_ung' }} onCancel={() => setAdding(false)} onSubmit={addHistory}>
        <Form.Item name="historyType" label="Loại" rules={[{ required: true, message: 'Chưa chọn loại tiền sử' }]}>
          <Select options={HISTORY_TYPES} />
        </Form.Item>
        <Form.Item name="historyName" label="Tên" rules={[{ required: true, whitespace: true, message: 'Chưa nhập tên' }, { max: 150, message: 'Tối đa 150 ký tự' }]}>
          <Input placeholder="Ví dụ: Penicillin, tiểu đường" />
        </Form.Item>
        <Form.Item name="note" label="Ghi chú" rules={[{ max: 255, message: 'Tối đa 255 ký tự' }]}>
          <Input />
        </Form.Item>
      </EntityFormModal>
    </Card>
  )
}
