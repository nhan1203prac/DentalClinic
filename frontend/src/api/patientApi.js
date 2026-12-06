import { request } from './client'

// Tra cứu người khám cho nhân viên và bác sĩ (có phân trang, trang đếm từ 1)
export const patientApi = {
  // => { items: [{ patientId, fullName, dateOfBirth, gender, phone, visitCount, lastVisitDate }], page, size, totalElements, totalPages }
  search: (keyword, page, size) =>
    request({ method: 'GET', url: '/benh-nhan', params: { tuKhoa: keyword, trang: page, kichThuoc: size } }),
}
