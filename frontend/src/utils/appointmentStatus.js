// Nhãn và màu cho trạng thái lịch hẹn (BR-31), khớp enum AppointmentStatus của backend
export const APPOINTMENT_STATUSES = {
  da_dat: { color: 'blue', label: 'Đã đặt' },
  da_den: { color: 'cyan', label: 'Đã đến' },
  dang_kham: { color: 'orange', label: 'Đang khám' },
  hoan_thanh: { color: 'green', label: 'Hoàn thành' },
  vang_mat: { color: 'default', label: 'Vắng mặt' },
  da_huy: { color: 'red', label: 'Đã hủy' },
}
