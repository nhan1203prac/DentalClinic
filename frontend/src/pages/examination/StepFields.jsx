import { DatePicker, Form, Input, Select } from 'antd'
import dayjs from 'dayjs'
import { useSelector } from 'react-redux'

const isPast = (date) => date.isBefore(dayjs(), 'day')

// Các ô của một bước. prefix dùng khi nằm trong Form.List; currentStep giữ được dịch vụ đã ngừng áp dụng
export function StepFields({ prefix, currentStep }) {
  const services = useSelector((state) => state.services.items)
  const options = services.map((s) => ({ value: s.serviceId, label: s.serviceName }))
  if (currentStep?.serviceId && !options.some((o) => o.value === currentStep.serviceId)) {
    options.push({ value: currentStep.serviceId, label: currentStep.serviceName })
  }
  const name = (field) => (prefix === undefined ? field : [prefix, field])

  return (
    <>
      <Form.Item
        name={name('content')}
        label="Nội dung bước"
        rules={[{ required: true, whitespace: true, message: 'Chưa nhập nội dung' }, { max: 2000, message: 'Tối đa 2000 ký tự' }]}
      >
        <Input.TextArea autoSize={{ minRows: 1, maxRows: 4 }} placeholder="Ví dụ: lấy tủy răng 36" />
      </Form.Item>
      <Form.Item name={name('serviceId')} label="Dịch vụ dự kiến" rules={[{ required: true, message: 'Chưa chọn dịch vụ' }]}>
        <Select showSearch optionFilterProp="label" options={options} placeholder="Chọn dịch vụ" />
      </Form.Item>
      <Form.Item name={name('plannedDate')} label="Ngày tái khám dự kiến (không bắt buộc)" extra="Không có ngày thì không được nhắc tái khám">
        <DatePicker format="DD/MM/YYYY" disabledDate={isPast} style={{ width: '100%' }} />
      </Form.Item>
    </>
  )
}
