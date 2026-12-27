import { Typography } from 'antd'

// Tên phòng khám làm logo chữ, không dùng icon có sẵn; onDark: nền tối ở thanh bên
export function Brand({ onDark = false }) {
  return (
    <span style={{ whiteSpace: 'nowrap' }}>
      <Typography.Text strong style={{ fontSize: 18, letterSpacing: '-0.02em', color: onDark ? '#fff' : undefined }}>
        Nha khoa
      </Typography.Text>
    </span>
  )
}
