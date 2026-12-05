import { request } from './client'

// API lộ trình điều trị (BR-40), chỉ bác sĩ đang khám người đó. Mọi lời gọi trả về cả lộ trình sau thay đổi
export const treatmentApi = {
  createPlan: (data) => request({ method: 'POST', url: '/lo-trinh', data }),
  updatePlan: (planId, data) => request({ method: 'PUT', url: `/lo-trinh/${planId}`, data }),
  addStep: (planId, data) => request({ method: 'POST', url: `/lo-trinh/${planId}/buoc`, data }),
  updateStep: (stepId, data) => request({ method: 'PUT', url: `/buoc/${stepId}`, data }),
}
