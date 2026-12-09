import dayjs from 'dayjs'

// Khớp enum NotificationType của backend
export const NOTIFICATION_TYPES = {
  huy_lich: { color: 'red', label: 'Hủy lịch' },
  dat_lich: { color: 'green', label: 'Đặt lịch' },
  nhac_tai_kham: { color: 'blue', label: 'Nhắc tái khám' },
}

// Bấm vào thông báo: nhắc tái khám đặt thẳng lịch cho bước đó (BR-44), đặt lịch thì xem lịch khám, hủy lịch thì đặt lại từ đầu
export function notificationLink(n) {
  if (n.type === 'nhac_tai_kham' && n.stepId) {
    return `/app/dat-lich?buoc=${n.stepId}`
  }
  return n.type === 'dat_lich' ? '/app/lich-kham' : '/app/dat-lich'
}

export function formatSentAt(value) {
  const time = dayjs(value)
  if (time.isSame(dayjs(), 'day')) {
    return `Hôm nay ${time.format('HH:mm')}`
  }
  return time.format('DD/MM/YYYY HH:mm')
}
