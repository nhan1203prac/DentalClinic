import { request } from './client'

// Thông báo của bệnh nhân: hủy lịch và nhắc tái khám (BR-50)
export const notificationApi = {
  // { unreadCount, items: [{ notificationId, type, content, read, sentAt, patientName, appointmentId, stepId }] }
  list: () => request({ method: 'GET', url: '/me/thong-bao' }),
  markRead: (id) => request({ method: 'PATCH', url: `/thong-bao/${id}/da-doc` }),
  markAllRead: () => request({ method: 'PATCH', url: '/me/thong-bao/da-doc-tat-ca' }),
}
