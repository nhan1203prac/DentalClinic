import { request } from './client'

// API tiếp nhận và khám (giai đoạn 6). Không truyền ngày thì backend lấy hôm nay
export const examinationApi = {
  // Lịch hẹn trong ngày cho nhân viên tiếp nhận
  checkInList: () => request({ method: 'GET', url: '/tiep-nhan' }),
  // BR-30: tạo hồ sơ khám, trả về dòng đã có queueNumber
  checkIn: (appointmentId) => request({ method: 'POST', url: '/ho-so-kham', data: { appointmentId } }),
  // Hàng chờ của bác sĩ đang đăng nhập
  queue: () => request({ method: 'GET', url: '/bac-si/me/hang-cho' }),
  changeStatus: (appointmentId, status) =>
    request({ method: 'PATCH', url: `/lich-hen/${appointmentId}/trang-thai`, data: { status } }),
}
