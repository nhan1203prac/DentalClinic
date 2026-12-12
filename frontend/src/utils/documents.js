import { message } from 'antd'
import { documentApi } from '../api/assistantApi'

export const DOCUMENT_TYPES = [
  { value: 'quy_trinh', label: 'Quy trình', color: 'blue' },
  { value: 'huong_dan_ky_thuat', label: 'Hướng dẫn kỹ thuật', color: 'purple' },
  { value: 'phac_do', label: 'Phác đồ', color: 'magenta' },
  { value: 'bang_gia', label: 'Bảng giá', color: 'gold' },
  { value: 'chinh_sach', label: 'Chính sách', color: 'green' },
]

export function documentTypeInfo(type) {
  return DOCUMENT_TYPES.find((t) => t.value === type) ?? { value: type, label: type, color: 'default' }
}

// BR-61: nhân viên chỉ quản lý bảng giá, chính sách, quy trình; chủ phòng khám mọi loại; bác sĩ chỉ xem
export function manageableTypes(role) {
  if (role === 'chu_phong_kham') return DOCUMENT_TYPES
  if (role === 'nhan_vien') return DOCUMENT_TYPES.filter((t) => ['bang_gia', 'chinh_sach', 'quy_trinh'].includes(t.value))
  return []
}

// File cần token nên tải về dạng blob. PDF mở trong tab mới; DOCX trình duyệt không xem được nên tải xuống
export async function openDocumentFile(documentId, documentName) {
  try {
    const blob = await documentApi.file(documentId)
    const url = URL.createObjectURL(blob)
    const isPdf = blob.type === 'application/pdf'
    if (!isPdf || !window.open(url, '_blank')) {
      const link = document.createElement('a')
      link.href = url
      link.download = `${documentName ?? 'tai-lieu'}${isPdf ? '.pdf' : '.docx'}`
      link.click()
    }
    setTimeout(() => URL.revokeObjectURL(url), 60000)
  } catch {
    message.error('Không mở được tài liệu')
  }
}
