import { request } from './client'

// Hồ sơ khám bệnh tổng hợp: thông tin, tiền sử, các lần khám đã hoàn thành, răng hiện tại, lộ trình
export const recordApi = {
  record: (patientId) => request({ method: 'GET', url: `/benh-nhan/${patientId}/ho-so` }),
}
