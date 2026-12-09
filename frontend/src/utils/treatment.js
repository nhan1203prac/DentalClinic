import dayjs from 'dayjs'

// Khớp enum PlanStatus và StepStatus của backend
export const PLAN_STATUSES = {
  dang_thuc_hien: { color: 'processing', label: 'Đang thực hiện' },
  // tam_dung chỉ còn dùng cho lộ trình đã dừng mà chưa làm bước nào (BR-46)
  tam_dung: { color: 'default', label: 'Đã dừng' },
  hoan_thanh: { color: 'success', label: 'Hoàn thành' },
}

export const STEP_STATUSES = {
  chua_thuc_hien: { color: 'default', label: 'Chưa thực hiện' },
  da_thuc_hien: { color: 'success', label: 'Đã thực hiện' },
  huy: { color: 'error', label: 'Đã hủy' },
}

// Nhãn và màu của trạng thái lộ trình
export const planStatusInfo = (plan) => PLAN_STATUSES[plan.status] ?? { color: 'default', label: plan.status }

// BR-41: bước chỉ làm được khi lộ trình đang thực hiện và bước chưa thực hiện
export const isPerformable = (plan, step) => plan.status === 'dang_thuc_hien' && step.status === 'chua_thuc_hien'

// Nhãn ngắn của từng bước, tra theo stepId để hiện ở bảng dịch vụ
export const stepLabels = (plans) =>
  Object.fromEntries(plans.flatMap((p) => p.steps.map((s) => [s.stepId, `Bước ${s.stepOrder} · ${p.planName}`])))

// Bỏ các dòng dịch vụ chưa lưu đang gắn vào bước của lộ trình này mà không còn làm được
export function dropUnperformableRows(rows, plan) {
  const blocked = new Set(plan.steps.filter((s) => !isPerformable(plan, s)).map((s) => s.stepId))
  return rows.filter((r) => r.detailId || !blocked.has(r.stepId))
}

// Lộ trình đang thực hiện đứng trước, mới nhất trước; đã hoàn thành hoặc đã dừng gom riêng
export function splitPlans(plans) {
  const newestFirst = (a, b) => b.planId - a.planId
  return {
    current: plans.filter((p) => p.status === 'dang_thuc_hien').sort(newestFirst),
    finished: plans.filter((p) => p.status !== 'dang_thuc_hien').sort(newestFirst),
  }
}

// Bước chờ làm đầu tiên của lộ trình, để biết đang tới đâu
export const nextStep = (plan) => plan.steps.find((s) => s.status === 'chua_thuc_hien')

// Bước cần chú ý: đã quá hạn hoặc còn không quá 3 ngày tới ngày dự kiến
export const isUrgent = (step) =>
  Boolean(step.plannedDate) && dayjs(step.plannedDate).startOf('day').diff(dayjs().startOf('day'), 'day') <= 3
