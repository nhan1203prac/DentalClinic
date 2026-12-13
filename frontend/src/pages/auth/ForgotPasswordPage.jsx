import { useState } from 'react'
import { Alert, Button, Card, Form, Input, Typography } from 'antd'
import { Link } from 'react-router-dom'
import { authApi } from '../../api/auth'
import { errorMessage } from '../../utils/formErrors'

export function ForgotPasswordPage() {
  const [submitting, setSubmitting] = useState(false)
  const [sent, setSent] = useState(false)
  const [error, setError] = useState(null)

  async function onFinish({ email }) {
    setSubmitting(true)
    setError(null)
    try {
      await authApi.forgotPassword(email.trim())
      setSent(true)
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Card style={{ maxWidth: 420, margin: '32px auto' }}>
      <Typography.Title level={3} style={{ textAlign: 'center' }}>Quên mật khẩu</Typography.Title>
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />}
      {sent ? (
        // Câu trả lời giống nhau dù tài khoản có tồn tại hay không
        <Alert
          type="success"
          showIcon
          message="Hãy kiểm tra hộp thư"
          description="Nếu email này đã đăng ký, link đặt lại mật khẩu đã được gửi, kèm tên đăng nhập của bạn. Link có hạn 15 phút. Không thấy thư thì xem mục thư rác hoặc liên hệ phòng khám."
        />
      ) : (
        <Form layout="vertical" onFinish={onFinish} requiredMark={false}>
          <Form.Item name="email" label="Email đã đăng ký" rules={[{ required: true, message: 'Nhập email' }, { type: 'email', message: 'Email không hợp lệ' }]}>
            <Input autoFocus autoComplete="email" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={submitting}>Gửi link đặt lại</Button>
        </Form>
      )}
      <Typography.Paragraph style={{ marginTop: 16, marginBottom: 0, textAlign: 'center' }}>
        <Link to="/dang-nhap">Quay lại đăng nhập</Link>
      </Typography.Paragraph>
    </Card>
  )
}
