import { Alert } from 'antd'
import { Link } from 'react-router-dom'
import { useAuth } from '../../auth/useAuth'

// BR-02: email không bắt buộc nên chỉ nhắc, không chặn đặt lịch
export function NoEmailNotice() {
  const { user } = useAuth()
  if (user.email) {
    return null
  }
  return (
    <Alert
      type="info"
      showIcon
      style={{ marginTop: 16 }}
      message="Bạn chưa có email nên sẽ không nhận được thư thông báo về lịch khám"
      description={
        // Mở tab mới để không mất các bước đã chọn
        <Link to="/app/tai-khoan" target="_blank">Thêm email ở trang Thông tin tài khoản</Link>
      }
    />
  )
}
