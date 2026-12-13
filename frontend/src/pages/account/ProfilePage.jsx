import { useState } from 'react'
import { Alert, Button, Card, Descriptions, Form, Input, Space, Tag, message } from 'antd'
import { useAuth } from '../../auth/useAuth'
import { authApi } from '../../api/auth'
import { AvatarUpload } from '../../components/AvatarUpload'
import { ROLE_LABELS } from '../../layouts/appMenu'
import { applyFieldErrors, errorMessage } from '../../utils/formErrors'

const PHONE_RULES = [
  { required: true, message: 'Vui lòng nhập số điện thoại' },
  { pattern: /^[0-9]{9,15}$/, message: 'Số điện thoại gồm 9 đến 15 chữ số' },
]
const EMAIL_RULES = [
  { required: true, message: 'Vui lòng nhập email' },
  { type: 'email', message: 'Email không hợp lệ' }, { max: 100, message: 'Tối đa 100 ký tự' },
]

// Thông tin tài khoản của chính người đăng nhập: xem, sửa số điện thoại và email (BR-02), đổi mật khẩu
export function ProfilePage() {
  const { user, updateProfile, updateAvatar } = useAuth()
  const hasAvatar = user.role === 'bac_si' || user.role === 'nhan_vien'
  const [contactForm] = Form.useForm()
  const [passwordForm] = Form.useForm()
  const [savingContact, setSavingContact] = useState(false)
  const [savingPassword, setSavingPassword] = useState(false)
  const [contactError, setContactError] = useState(null)
  const [passwordError, setPasswordError] = useState(null)

  async function saveContact(values) {
    setSavingContact(true)
    setContactError(null)
    try {
      await updateProfile({ phone: values.phone.trim(), email: values.email.trim() })
      message.success('Đã cập nhật thông tin liên lạc')
    } catch (e) {
      if (e.code === 'EMAIL_ALREADY_EXISTS') {
        contactForm.setFields([{ name: 'email', errors: [e.message] }])
      } else if (!applyFieldErrors(contactForm, e)) {
        setContactError(errorMessage(e))
      }
    } finally {
      setSavingContact(false)
    }
  }

  // Lưu ngay khi tải ảnh lên hoặc xóa ảnh
  async function saveAvatar(avatarUrl) {
    try {
      await updateAvatar(avatarUrl)
      message.success(avatarUrl ? 'Đã đổi ảnh đại diện' : 'Đã xóa ảnh đại diện')
    } catch (e) {
      message.error(errorMessage(e))
    }
  }

  async function savePassword(values) {
    setSavingPassword(true)
    setPasswordError(null)
    try {
      await authApi.changePassword({ currentPassword: values.currentPassword, newPassword: values.newPassword })
      message.success('Đã đổi mật khẩu')
      passwordForm.resetFields()
    } catch (e) {
      if (!applyFieldErrors(passwordForm, e)) {
        setPasswordError(errorMessage(e))
      }
    } finally {
      setSavingPassword(false)
    }
  }

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%', maxWidth: 640 }}>
      {hasAvatar && (
        <Card title="Ảnh đại diện">
          <AvatarUpload value={user.avatarUrl} onChange={saveAvatar} />
        </Card>
      )}

      <Card title="Thông tin tài khoản">
        <Descriptions column={1} size="small" style={{ marginBottom: 16 }}>
          <Descriptions.Item label="Tên đăng nhập">{user.username}</Descriptions.Item>
          <Descriptions.Item label="Vai trò"><Tag color="blue">{ROLE_LABELS[user.role]}</Tag></Descriptions.Item>
        </Descriptions>
        {contactError && <Alert type="error" showIcon message={contactError} style={{ marginBottom: 16 }} />}
        <Form form={contactForm} layout="vertical" requiredMark={false} initialValues={{ phone: user.phone, email: user.email ?? '' }} onFinish={saveContact}>
          <Form.Item name="phone" label="Số điện thoại" rules={PHONE_RULES}>
            <Input inputMode="numeric" maxLength={15} />
          </Form.Item>
          <Form.Item name="email" label="Email (nhận thông báo)" rules={EMAIL_RULES}>
            <Input maxLength={100} />
          </Form.Item>
          <Button type="primary" htmlType="submit" loading={savingContact}>Lưu thay đổi</Button>
        </Form>
      </Card>

      <Card title="Đổi mật khẩu">
        {passwordError && <Alert type="error" showIcon message={passwordError} style={{ marginBottom: 16 }} />}
        <Form form={passwordForm} layout="vertical" requiredMark={false} onFinish={savePassword}>
          <Form.Item name="currentPassword" label="Mật khẩu hiện tại" rules={[{ required: true, message: 'Vui lòng nhập mật khẩu hiện tại' }]}>
            <Input.Password autoComplete="current-password" />
          </Form.Item>
          <Form.Item
            name="newPassword"
            label="Mật khẩu mới"
            rules={[{ required: true, message: 'Vui lòng nhập mật khẩu mới' }, { min: 6, max: 72, message: 'Mật khẩu từ 6 đến 72 ký tự' }]}
          >
            <Input.Password autoComplete="new-password" />
          </Form.Item>
          <Form.Item
            name="confirm"
            label="Nhập lại mật khẩu mới"
            dependencies={['newPassword']}
            rules={[
              { required: true, message: 'Vui lòng nhập lại mật khẩu mới' },
              ({ getFieldValue }) => ({
                validator: (_, value) => (!value || getFieldValue('newPassword') === value ? Promise.resolve() : Promise.reject(new Error('Mật khẩu nhập lại không khớp'))),
              }),
            ]}
          >
            <Input.Password autoComplete="new-password" />
          </Form.Item>
          <Button type="primary" htmlType="submit" loading={savingPassword}>Đổi mật khẩu</Button>
        </Form>
      </Card>
    </Space>
  )
}
