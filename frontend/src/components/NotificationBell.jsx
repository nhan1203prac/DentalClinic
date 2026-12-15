import { useState } from 'react'
import { Badge, Button, Empty, List, Popover, Space, Tag, Typography } from 'antd'
import { BellOutlined } from '@ant-design/icons'
import { useDispatch, useSelector } from 'react-redux'
import { useNavigate } from 'react-router-dom'
import { useAutoReload } from '../hooks/useAutoReload'
import { fetchNotifications, markAllNotificationsRead, markNotificationRead } from '../store/notificationSlice'
import { NOTIFICATION_TYPES, formatSentAt } from '../utils/notification'

const RELOAD_MS = 60000
const PREVIEW = 5

// Chuông thông báo của bệnh nhân: số chưa đọc và vài thông báo mới nhất
export function NotificationBell() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const { items, unreadCount } = useSelector((state) => state.notifications)
  const [open, setOpen] = useState(false)

  useAutoReload(fetchNotifications, RELOAD_MS)

  function openNotification(n) {
    setOpen(false)
    if (!n.read) {
      dispatch(markNotificationRead(n.notificationId))
    }
    // Mở trang xem tất cả và làm nổi dòng vừa bấm; từ đó bấm tiếp mới sang trang xử lý
    navigate(`/app/thong-bao?tb=${n.notificationId}`)
  }

  const content = (
    <div style={{ width: 'min(340px, calc(100vw - 72px))' }}>
      {items.length === 0 ? (
        <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có thông báo" />
      ) : (
        <List
          size="small"
          dataSource={items.slice(0, PREVIEW)}
          rowKey="notificationId"
          renderItem={(n) => (
            <List.Item style={{ cursor: 'pointer', alignItems: 'flex-start' }} onClick={() => openNotification(n)}>
              <div>
                <Space size={4} wrap>
                  {!n.read && <Badge status="processing" />}
                  <Tag color={NOTIFICATION_TYPES[n.type]?.color} style={{ marginInlineEnd: 0 }}>{NOTIFICATION_TYPES[n.type]?.label ?? n.type}</Tag>
                  <Typography.Text type="secondary" style={{ fontSize: 12 }}>{formatSentAt(n.sentAt)}</Typography.Text>
                </Space>
                <Typography.Paragraph ellipsis={{ rows: 2 }} strong={!n.read} style={{ marginBottom: 0 }}>{n.content}</Typography.Paragraph>
              </div>
            </List.Item>
          )}
        />
      )}
      <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 8 }}>
        <Button
          type="link"
          size="small"
          disabled={unreadCount === 0}
          onClick={() => dispatch(markAllNotificationsRead())}
        >
          Đánh dấu tất cả đã đọc
        </Button>
        <Button
          type="link"
          size="small"
          onClick={() => {
            setOpen(false)
            navigate('/app/thong-bao')
          }}
        >
          Xem tất cả
        </Button>
      </div>
    </div>
  )

  return (
    <Popover content={content} trigger="click" placement="bottom" open={open} onOpenChange={setOpen}>
      <Badge count={unreadCount} overflowCount={99} size="small">
        <Button shape="circle" icon={<BellOutlined />} aria-label={`Thông báo, ${unreadCount} chưa đọc`} />
      </Badge>
    </Popover>
  )
}
