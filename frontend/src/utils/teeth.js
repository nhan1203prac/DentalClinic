// Khớp enum ToothCondition của backend. code là ký hiệu in trên răng để không phải phân biệt chỉ bằng màu
export const TOOTH_CONDITIONS = [
  { value: 'binh_thuong', label: 'Bình thường', code: '✓', color: '#95de64' },
  { value: 'sau_rang', label: 'Sâu răng', code: 'S', color: '#ff7875' },
  { value: 'da_tram', label: 'Đã trám', code: 'T', color: '#69b1ff' },
  { value: 'mat_rang', label: 'Mất răng', code: '✕', color: '#bfbfbf' },
  { value: 'boc_su', label: 'Bọc sứ', code: 'BS', color: '#ffd666' },
  { value: 'implant', label: 'Implant', code: 'I', color: '#b37feb' },
  { value: 'can_nho', label: 'Cần nhổ', code: 'N', color: '#ffa940' },
]

export const toothCondition = (value) => TOOTH_CONDITIONS.find((c) => c.value === value)

// Ký hiệu FDI, xếp như bác sĩ nhìn người bệnh: bên phải người bệnh nằm bên trái màn hình
export const UPPER_TEETH = [18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28]
export const LOWER_TEETH = [48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38]

// Danh sách răng từ API thành object tra theo số răng
export const byToothNumber = (teeth) => Object.fromEntries(teeth.map((t) => [t.toothNumber, t]))

export const toToothPayload = (marks) =>
  Object.entries(marks).map(([number, mark]) => ({ toothNumber: Number(number), condition: mark.condition, note: mark.note ?? '' }))
