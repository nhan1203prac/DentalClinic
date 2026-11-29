// Khớp enum LoaiTienSu của backend
export const HISTORY_TYPES = [
  { value: 'benh_nen', label: 'Bệnh nền' },
  { value: 'di_ung', label: 'Dị ứng' },
  { value: 'thuoc_dang_dung', label: 'Thuốc đang dùng' },
  { value: 'can_thiep_rang', label: 'Can thiệp răng miệng' },
]

export const historyLabel = (value) => HISTORY_TYPES.find((t) => t.value === value)?.label ?? value

// Khớp enum QuanHe của backend: người khám là gì của chủ tài khoản
export const RELATIONS = [
  { value: 'ban_than', label: 'Bản thân' },
  { value: 'cha_me', label: 'Cha / mẹ' },
  { value: 'vo_chong', label: 'Vợ / chồng' },
  { value: 'con', label: 'Con' },
  { value: 'anh_chi_em', label: 'Anh / chị / em' },
  { value: 'khac', label: 'Khác' },
]

export const relationLabel = (value) => RELATIONS.find((r) => r.value === value)?.label ?? null

// BR-25: backend giới hạn số ngày đặt trước (app.clinic.max-booking-days); đây chỉ để giới hạn ô chọn ngày,
// backend vẫn là nơi quyết định
export const MAX_BOOKING_DAYS = 14
