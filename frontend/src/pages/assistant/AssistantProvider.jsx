import { useMemo, useState } from 'react'
import { Button } from 'antd'
import { MessageOutlined } from '@ant-design/icons'
import { AssistantContext } from './assistantContext'
import { AssistantDrawer } from './AssistantDrawer'

// Icon nổi bên phải và khung chat trợ lý cho nhân viên, bác sĩ, chủ phòng khám (BR-60), có ở mọi màn hình trong /app
export function AssistantProvider({ children }) {
  const [open, setOpen] = useState(false)
  const [exam, setExam] = useState(null)
  const value = useMemo(() => ({ open, setOpen, exam, setExam }), [open, exam])
  return (
    <AssistantContext.Provider value={value}>
      {children}
      <Button
        type="primary"
        icon={<MessageOutlined />}
        onClick={() => setOpen(true)}
        style={{ position: 'fixed', insetInlineEnd: 24, bottom: 24, zIndex: 100, height: 40, boxShadow: '0 4px 14px rgba(28, 43, 41, 0.25)' }}
      >
        Hỏi tài liệu
      </Button>
      <AssistantDrawer />
    </AssistantContext.Provider>
  )
}
