import { request } from './client'

// API lịch làm việc (giai đoạn 4). Ngày dạng yyyy-MM-dd, giờ dạng HH:mm:ss
export const scheduleApi = {
  // Chủ phòng khám thấy mọi bác sĩ; bác sĩ chỉ thấy lịch của mình (backend tự lọc)
  list: (fromDate, toDate, doctorId) =>
    request({ method: 'GET', url: '/lich-lam-viec', params: { tuNgay: fromDate, denNgay: toDate, maBacSi: doctorId } }),
  // upserts: các ô thêm hoặc sửa, deletes: các ô xóa; trả về lịch cả tuần
  saveWeek: (weekStart, save = [], remove = []) =>
    request({ method: 'PUT', url: '/lich-lam-viec/tuan', data: { fromDate: weekStart, upserts: save, deletes: remove } }),
  copyPreviousWeek: (weekStart) =>
    request({ method: 'POST', url: '/lich-lam-viec/sao-chep-tuan', data: { fromDate: weekStart } }),
  // Đổi buổi đã có lịch hẹn: trả { schedule, affectedAppointments }
  update: (scheduleId, data) => request({ method: 'PATCH', url: `/lich-lam-viec/${scheduleId}`, data }),
}
