import { useState } from 'react'
import { Alert, Button, Card, Form, Input, Result, Typography } from 'antd'
import { Link, useLocation } from 'react-router-dom'
import { authApi } from '../../api/auth'
import { applyFieldErrors, errorMessage } from '../../utils/formErrors'

// Mở từ link trong email: /dat-lai-mat-khau#token=...
export function ResetPasswordPage() {
  const { hash } = useLocation()
  const token = new URLSearchParams(hash.slice(1)).get('token')
  const [form] = Form.useForm()
  const [submitting, setSubmitting] = useState(false)
  const [done, setDone] = useState(false)
  const [error, setError] = useState(null)

  async function onFinish({ newPassword }) {
    setSubmitting(true)
    setError(null)
    try {
      await authApi.resetPassword({ token, newPassword })
      setDone(true)
    } catch (e) {
      if (!applyFieldErrors(form, e)) {
        setError(errorMessage(e))
      }
    } finally {
      setSubmitting(false)
    }
  }

  if (!token) {
    return <Result status="warning" title="Link không đầy đủ" extra={<Link to="/quen-mat-khau"><Button type="primary">Gửi lại link</Button></Link>} />
  }
  if (done) {
    return <Result status="success" title="Đã đặt mật khẩu mới" extra={<Link to="/dang-nhap"><Button type="primary">Đăng nhập</Button></Link>} />
  }
  return (
    <Card style={{ maxWidth: 420, margin: '32px auto' }}>
      <Typography.Title level={3} style={{ textAlign: 'center' }}>Đặt mật khẩu mới</Typography.Title>
      {error && (
        <Alert type="error" showIcon message={error} description={<Link to="/quen-mat-khau">Gửi lại link mới</Link>} style={{ marginBottom: 16 }} />
      )}
      <Form form={form} layout="vertical" onFinish={onFinish} requiredMark={false}>
        <Form.Item
          name="newPassword"
          label="Mật khẩu mới"
          rules={[{ required: true, message: 'Nhập mật khẩu mới' }, { min: 6, max: 72, message: 'Từ 6 đến 72 ký tự' }]}
        >
          <Input.Password autoFocus autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          name="confirm"
          label="Nhập lại mật khẩu mới"
          dependencies={['newPassword']}
          rules={[
            { required: true, message: 'Nhập lại mật khẩu mới' },
            ({ getFieldValue }) => ({
              validator: (_, value) => (!value || getFieldValue('newPassword') === value ? Promise.resolve() : Promise.reject(new Error('Mật khẩu nhập lại không khớp'))),
            }),
          ]}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Button type="primary" htmlType="submit" block loading={submitting}>Đặt lại mật khẩu</Button>
      </Form>
    </Card>
  )
}
