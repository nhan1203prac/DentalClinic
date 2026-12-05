import { request } from './client'

// API tiếp nhận và khám (giai đoạn 6). Không truyền ngày thì backend lấy hôm nay
export const examinationApi = {
  // Lịch hẹn trong ngày cho nhân viên tiếp nhận
  checkInList: () => request({ method: 'GET', url: '/tiep-nhan' }),
  // BR-30: tạo hồ sơ khám, trả về dòng đã có queueNumber
  checkIn: (appointmentId) => request({ method: 'POST', url: '/ho-so-kham', data: { appointmentId } }),
  // BR-15: lịch chưa khám thuộc buổi đã nghỉ hoặc ngoài giờ làm mới
  affectedAppointments: () => request({ method: 'GET', url: '/lich-hen/can-huy' }),
  cancelByStaff: (appointmentId, message) =>
    request({ method: 'PATCH', url: `/lich-hen/${appointmentId}/huy-boi-nhan-vien`, data: { message } }),
  // Hàng chờ của bác sĩ đang đăng nhập
  queue: () => request({ method: 'GET', url: '/bac-si/me/hang-cho' }),
  changeStatus: (appointmentId, status) =>
    request({ method: 'PATCH', url: `/lich-hen/${appointmentId}/trang-thai`, data: { status } }),
  // Màn khám (BR-33, BR-34): hồ sơ lượt khám của bác sĩ đang đăng nhập
  exam: (examRecordId) => request({ method: 'GET', url: `/ho-so-kham/${examRecordId}` }),
  saveExam: (examRecordId, data) => request({ method: 'PUT', url: `/ho-so-kham/${examRecordId}`, data }),
  saveTeeth: (examRecordId, teeth) =>
    request({ method: 'PUT', url: `/ho-so-kham/${examRecordId}/so-do-rang`, data: { teeth } }),
  saveDetails: (appointmentId, details) =>
    request({ method: 'PUT', url: `/lich-hen/${appointmentId}/chi-tiet`, data: { details } }),
  addHistory: (patientId, data) => request({ method: 'POST', url: `/benh-nhan/${patientId}/tien-su`, data }),
}
