import dayjs from 'dayjs'

// Khớp enum NotificationType của backend
export const NOTIFICATION_TYPES = {
  huy_lich: { color: 'red', label: 'Hủy lịch' },
  nhac_tai_kham: { color: 'blue', label: 'Nhắc tái khám' },
}

// Bấm vào thông báo: nhắc tái khám đặt thẳng lịch cho bước đó (BR-44), hủy lịch thì đặt lại từ đầu
export const notificationLink = (n) => (n.type === 'nhac_tai_kham' && n.stepId ? `/app/dat-lich?buoc=${n.stepId}` : '/app/dat-lich')

export function formatSentAt(value) {
  const time = dayjs(value)
  if (time.isSame(dayjs(), 'day')) {
    return `Hôm nay ${time.format('HH:mm')}`
  }
  return time.format('DD/MM/YYYY HH:mm')
}
