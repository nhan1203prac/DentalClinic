import { useState } from 'react'
import { Button, Card, DatePicker, Form, Input, Radio, Select, Space, Tag, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { RELATIONS, historyLabel, relationLabel } from './bookingConstants'

const NEW = 'new'

// Ô ngày tự trả về giá trị cũ khi gõ ngày tương lai, nên báo lý do ngay lúc rời ô (BR-03)
function warnFutureBirthDate(e) {
  const m = /^(\d{1,2})\/(\d{1,2})\/(\d{4})$/.exec(e.target.value.trim())
  if (m && dayjs(`${m[3]}-${m[2]}-${m[1]}`).isAfter(dayjs())) {
    message.warning('Ngày sinh phải trước hôm nay')
  }
}

// Bước 1: chọn người khám có sẵn hoặc nhập người khám mới (BR-03)
export function PatientStep({ patients, draft, onNext }) {
  const [form] = Form.useForm()
  const known = patients.some((x) => x.patientId === draft.patientId) ? draft.patientId : null
  const initial = known ?? (draft.newPatient || patients.length === 0 ? NEW : patients[0]?.patientId)
  const [selected, setSelected] = useState(initial)

  async function next() {
    if (selected !== NEW) {
      onNext({ patientId: selected, newPatient: null })
      return
    }
    const values = await form.validateFields()
    onNext({
      patientId: null,
      newPatient: {
        fullName: values.fullName.trim(),
        dateOfBirth: values.dateOfBirth.format('YYYY-MM-DD'),
        gender: values.gender,
        address: values.address,
        relationship: values.relationship,
      },
    })
  }

  const saved = draft.newPatient
  return (
    <>
      <Radio.Group value={selected} onChange={(e) => setSelected(e.target.value)} style={{ width: '100%' }}>
        <Space direction="vertical" style={{ width: '100%' }}>
          {patients.map((p) => (
            <Card key={p.patientId} size="small">
              <Radio value={p.patientId}>
                <Typography.Text strong>{p.fullName}</Typography.Text>{' '}
                <Typography.Text type="secondary">
                  {dayjs(p.dateOfBirth).format('DD/MM/YYYY')}
                  {p.gender ? ` · ${p.gender}` : ''}
                  {p.relationship ? ` · ${relationLabel(p.relationship)}` : ''}
                </Typography.Text>
              </Radio>
              {p.medicalHistories.length > 0 && (
                <div style={{ marginTop: 8, marginInlineStart: 24 }}>
                  {p.medicalHistories.map((h, i) => (
                    <Tag key={i}>{historyLabel(h.historyType)}: {h.historyName}</Tag>
                  ))}
                </div>
              )}
            </Card>
          ))}
          <Card size="small">
            <Radio value={NEW}>Thêm người khám mới</Radio>
          </Card>
        </Space>
      </Radio.Group>

      {selected === NEW && (
        <Form
          form={form}
          layout="vertical"
          style={{ marginTop: 16 }}
          initialValues={saved ? { ...saved, dateOfBirth: dayjs(saved.dateOfBirth) } : undefined}
        >
          <Form.Item name="fullName" label="Họ tên" rules={[{ required: true, whitespace: true, message: 'Nhập họ tên' }, { max: 100, message: 'Tối đa 100 ký tự' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="relationship" label="Quan hệ với chủ tài khoản">
            <Select allowClear options={RELATIONS} />
          </Form.Item>
          <Form.Item name="dateOfBirth" label="Ngày sinh" rules={[{ required: true, message: 'Chọn ngày sinh' }]}>
            <DatePicker format="DD/MM/YYYY" disabledDate={(d) => d.isAfter(dayjs())} onBlur={warnFutureBirthDate} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="gender" label="Giới tính">
            <Select allowClear options={['Nam', 'Nữ', 'Khác'].map((v) => ({ value: v, label: v }))} />
          </Form.Item>
          <Form.Item name="address" label="Địa chỉ" rules={[{ max: 255, message: 'Tối đa 255 ký tự' }]}>
            <Input />
          </Form.Item>
        </Form>
      )}

      <div style={{ marginTop: 16, textAlign: 'right' }}>
        <Button type="primary" onClick={next}>Tiếp tục</Button>
      </div>
    </>
  )
}
