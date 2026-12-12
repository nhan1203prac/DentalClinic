import { Typography } from 'antd'

// Tên phòng khám làm logo chữ, không dùng icon có sẵn; onDark: nền tối ở thanh bên
export function Brand({ onDark = false }) {
  return (
    <span style={{ display: 'inline-flex', alignItems: 'baseline', gap: 6, whiteSpace: 'nowrap' }}>
      <Typography.Text strong style={{ fontSize: 18, letterSpacing: '-0.02em', color: onDark ? '#fff' : undefined }}>
        Nha khoa
      </Typography.Text>
      <span style={{ width: 6, height: 6, borderRadius: 1, background: onDark ? '#7fd1c3' : '#0f6b5f', display: 'inline-block' }} />
    </span>
  )
}
