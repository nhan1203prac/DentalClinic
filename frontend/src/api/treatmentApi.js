import { request } from './client'

// API lộ trình điều trị (BR-40), chỉ bác sĩ đang khám người đó. Mọi lời gọi trả về cả lộ trình sau thay đổi
export const treatmentApi = {
  createPlan: (data) => request({ method: 'POST', url: '/lo-trinh', data }),
  updatePlan: (planId, data) => request({ method: 'PUT', url: `/lo-trinh/${planId}`, data }),
  addStep: (planId, data) => request({ method: 'POST', url: `/lo-trinh/${planId}/buoc`, data }),
  updateStep: (stepId, data) => request({ method: 'PUT', url: `/buoc/${stepId}`, data }),
  // BR-46: nhân viên và bác sĩ dừng lộ trình (hủy mọi bước còn chờ). Trả { plan, affectedAppointments }
  // options: { dryRun } xem trước lịch bị ảnh hưởng, { cancelAffected, message } xác nhận hủy luôn
  stopPlan: (planId, options) => request({ method: 'POST', url: `/lo-trinh/${planId}/dung`, data: options }),
  // status: huy | chua_thuc_hien (khôi phục). Trả { plan, affectedAppointments }
  changeStep: (stepId, status, options) =>
    request({ method: 'PATCH', url: `/buoc/${stepId}/trang-thai`, data: { status, ...options } }),
}
