import { request, requestBlob } from './client'

// Tài liệu nội bộ của trợ lý (requirements 4.2) và tra cứu (4.4)
export const documentApi = {
  // [{ documentId, documentName, documentType, fileType, uploadedBy, createdAt, updatedAt, chunkCount }]
  list: () => request({ method: 'GET', url: '/tai-lieu' }),
  upload: (file, type, name) => {
    const form = new FormData()
    form.append('file', file)
    form.append('loaiTaiLieu', type)
    if (name) form.append('tenTaiLieu', name)
    return request({ method: 'POST', url: '/tai-lieu', data: form, timeout: 180000 })
  },
  replace: (id, file, name) => {
    const form = new FormData()
    form.append('file', file)
    if (name) form.append('tenTaiLieu', name)
    return request({ method: 'PUT', url: `/tai-lieu/${id}`, data: form, timeout: 180000 })
  },
  remove: (id) => request({ method: 'DELETE', url: `/tai-lieu/${id}` }),
  file: (id) => requestBlob({ method: 'GET', url: `/tai-lieu/${id}/file` }),
}

export const assistantApi = {
  // [{ conversationId, title, featureType, patientId, createdAt }]
  conversations: () => request({ method: 'GET', url: '/tro-ly/hoi-thoai' }),
  // [{ messageId, sender, content, sentAt, citations: [{ number, documentId, documentName, documentType, location }] }]
  messages: (id) => request({ method: 'GET', url: `/tro-ly/hoi-thoai/${id}/tin-nhan` }),
  // { conversation, question, answer }
  start: (question) => request({ method: 'POST', url: '/tro-ly/hoi-thoai', data: { question }, timeout: 120000 }),
  ask: (id, question) =>
    request({ method: 'POST', url: `/tro-ly/hoi-thoai/${id}/tin-nhan`, data: { question }, timeout: 120000 }),
}

// Tóm tắt hồ sơ và phân tích triệu chứng: chỉ bác sĩ, cho lượt đang khám (BR-60). Mỗi lần gọi tạo một hội thoại mới
export const clinicalApi = {
  summarize: (appointmentId) =>
    request({ method: 'POST', url: '/tro-ly/tom-tat', data: { appointmentId }, timeout: 120000 }),
  analyze: (appointmentId, symptoms) =>
    request({ method: 'POST', url: '/tro-ly/phan-tich', data: { appointmentId, symptoms }, timeout: 120000 }),
}
