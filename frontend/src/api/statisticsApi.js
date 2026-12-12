import { request } from './client'

// Thống kê cho chủ phòng khám; ngày dạng yyyy-MM-dd, bỏ trống thì lấy 30 ngày gần nhất
export const statisticsApi = {
  overview: (from, to) => request({ method: 'GET', url: '/thong-ke/tong-quan', params: { tuNgay: from, denNgay: to } }),
}
