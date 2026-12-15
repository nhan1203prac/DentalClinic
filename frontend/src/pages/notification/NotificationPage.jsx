import { useMemo, useState } from 'react'
import { Alert, Badge, Button, Empty, List, Segmented, Skeleton, Space, Tag, Typography } from 'antd'
import { useDispatch, useSelector } from 'react-redux'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { useAutoReload } from '../../hooks/useAutoReload'
import { fetchNotifications, markAllNotificationsRead, markNotificationRead } from '../../store/notificationSlice'
import { NOTIFICATION_TYPES, formatSentAt, notificationLink } from '../../utils/notification'

const FILTERS = [
  { value: 'all', label: 'Tất cả' },
  { value: 'unread', label: 'Chưa đọc' },
]

// Thông báo hủy lịch và nhắc tái khám; bấm vào để đánh dấu đã đọc và chuyển tới trang xử lý
export function NotificationPage() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const { items, unreadCount, status, error } = useSelector((state) => state.notifications)
  const [filter, setFilter] = useState('all')
  // ?tb=ID: thông báo vừa bấm ở chuông
  const picked = Number(useSearchParams()[0].get('tb'))

  useAutoReload(fetchNotifications)

  const shown = useMemo(() => (filter === 'unread' ? items.filter((n) => !n.read) : items), [items, filter])

  function open(n) {
    if (!n.read) {
      dispatch(markNotificationRead(n.notificationId))
    }
    navigate(notificationLink(n))
  }

  return (
    <>
      <Typography.Title level={2}>Thông báo</Typography.Title>
      <Space wrap style={{ marginBottom: 16 }}>
        <Segmented options={FILTERS} value={filter} onChange={setFilter} />
        <Button disabled={unreadCount === 0} onClick={() => dispatch(markAllNotificationsRead())}>Đánh dấu tất cả đã đọc</Button>
        <Typography.Text type="secondary">{unreadCount} chưa đọc</Typography.Text>
      </Space>
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />}
      {status === 'idle' || status === 'loading' ? (
        <Skeleton active />
      ) : (
        <List
          bordered
          dataSource={shown}
          rowKey="notificationId"
          locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={filter === 'unread' ? 'Không còn thông báo chưa đọc' : 'Chưa có thông báo nào'} /> }}
          renderItem={(n) => (
            <List.Item style={{ cursor: 'pointer', background: n.notificationId === picked ? '#e3efec' : n.read ? undefined : '#f0f7ff' }} onClick={() => open(n)}>
              <div style={{ width: '100%' }}>
                <Space size={6} wrap>
                  {!n.read && <Badge status="processing" />}
                  <Tag color={NOTIFICATION_TYPES[n.type]?.color} style={{ marginInlineEnd: 0 }}>{NOTIFICATION_TYPES[n.type]?.label ?? n.type}</Tag>
                  <Typography.Text type="secondary">{n.patientName} · {formatSentAt(n.sentAt)}</Typography.Text>
                </Space>
                <Typography.Paragraph strong={!n.read} style={{ marginBottom: 0, marginTop: 4 }}>{n.content}</Typography.Paragraph>
              </div>
            </List.Item>
          )}
        />
      )}
      {items.length >= 50 && <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>Chỉ hiện 50 thông báo mới nhất.</Typography.Paragraph>}
    </>
  )
}
