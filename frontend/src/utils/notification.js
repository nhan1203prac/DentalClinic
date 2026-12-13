import dayjs from 'dayjs'

// Khớp enum NotificationType của backend
export const NOTIFICATION_TYPES = {
  huy_lich: { color: 'red', label: 'Hủy lịch' },
  dat_lich: { color: 'green', label: 'Đặt lịch' },
  nhac_tai_kham: { color: 'blue', label: 'Nhắc tái khám' },
}

// Bấm vào thông báo: nhắc tái khám đặt thẳng lịch cho bước đó (BR-44); đặt lịch mở đúng lịch và người khám;
// hủy lịch thì đặt lại, chọn sẵn người khám. Link trong email (NotificationMailer) theo cùng quy tắc
export function notificationLink(n) {
  if (n.type === 'nhac_tai_kham' && n.stepId) {
    return `/app/dat-lich?buoc=${n.stepId}`
  }
  if (n.type === 'dat_lich' && n.appointmentId) {
    return `/app/lich-kham?lich=${n.appointmentId}`
  }
  return n.patientId ? `/app/dat-lich?nguoi=${n.patientId}` : '/app/dat-lich'
}

export function formatSentAt(value) {
  const time = dayjs(value)
  if (time.isSame(dayjs(), 'day')) {
    return `Hôm nay ${time.format('HH:mm')}`
  }
  return time.format('DD/MM/YYYY HH:mm')
}
