import { createContext, useContext } from 'react'

// open: Drawer trợ lý đang mở. exam: lượt đang khám mà trang Khám đăng ký cho trợ lý (null nếu không ở trang Khám):
// { appointmentId, patientName, getSymptoms }
export const AssistantContext = createContext(null)

export function useAssistant() {
  return useContext(AssistantContext)
}
