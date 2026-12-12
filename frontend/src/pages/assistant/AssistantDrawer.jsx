import { useEffect, useRef, useState } from 'react'
import { Alert, Button, Drawer, Empty, Grid, Input, List, Space, Spin, Tag, Tooltip, Typography } from 'antd'
import {
  ExperimentOutlined,
  FileSearchOutlined,
  HistoryOutlined,
  PlusOutlined,
  SendOutlined,
  UserOutlined,
} from '@ant-design/icons'
import dayjs from 'dayjs'
import { assistantApi, clinicalApi } from '../../api/assistantApi'
import { useAuth } from '../../auth/useAuth'
import { useAssistant } from './assistantContext'
import { MessageBubble } from './MessageBubble'

const MAX_CHARS = 1000
const LOOKUP = 'tra_cuu_tai_lieu'
const TYPE_TAGS = {
  tra_cuu_tai_lieu: { label: 'Tra cứu', color: 'blue' },
  tom_tat_ho_so: { label: 'Tóm tắt', color: 'green' },
  phan_tich_trieu_chung: { label: 'Phân tích', color: 'purple' },
}
const SUGGESTIONS = {
  nhan_vien: ['Bệnh nhân hủy lịch cần báo trước bao lâu?', 'Bọc răng sứ được bảo hành bao lâu?', 'Giá trồng một răng Implant?'],
  bac_si: ['Phác đồ điều trị răng khôn mọc lệch?', 'Chăm sóc sau nhổ răng khôn thế nào?', 'Các bước tiệt khuẩn dụng cụ?'],
  chu_phong_kham: ['Quy trình xử lý khi bác sĩ nghỉ đột xuất?', 'Chính sách bảo hành Implant?', 'Giá niềng răng mắc cài?'],
}
const ASK_SYMPTOMS =
  'Ô Triệu chứng trong form khám đang trống. Hãy nhập triệu chứng của bệnh nhân vào đây (ví dụ: đau răng hàm dưới bên phải, ê buốt khi uống nước lạnh, đau tăng về đêm), tôi sẽ phân tích.'

// Khung chat trợ lý (requirements 4.4 đến 4.6): tra cứu tài liệu cho mọi vai trò; tóm tắt hồ sơ và phân tích triệu chứng
// chỉ hiện cho bác sĩ khi đang ở trang Khám của lượt đang khám (BR-60). Mỗi lần bấm tạo một hội thoại mới
export function AssistantDrawer() {
  const { user } = useAuth()
  const { open, setOpen, exam } = useAssistant()
  const screens = Grid.useBreakpoint()
  const [view, setView] = useState('chat')
  const [conversations, setConversations] = useState([])
  const [active, setActive] = useState(null)
  const [messages, setMessages] = useState([])
  const [loadingMessages, setLoadingMessages] = useState(false)
  const [question, setQuestion] = useState('')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)
  // Đã hỏi lại triệu chứng trong chat: câu kế tiếp của bác sĩ được dùng làm triệu chứng để phân tích
  const [awaitingSymptoms, setAwaitingSymptoms] = useState(false)
  const bottomRef = useRef(null)

  // Mở khung thì tải lại lịch sử để thấy hội thoại mới nhất
  useEffect(() => {
    if (!open) {
      return
    }
    assistantApi
      .conversations()
      .then(setConversations)
      .catch((e) => setError(e.message))
  }, [open])

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' })
  }, [messages, sending, view])

  // Chỉ hỏi tiếp được trong hội thoại tra cứu; tóm tắt và phân tích chỉ để xem lại
  const readOnly = active != null && active.featureType !== LOOKUP
  const waiting = awaitingSymptoms && exam != null

  async function refreshConversations() {
    try {
      setConversations(await assistantApi.conversations())
    } catch {
      // danh sách lịch sử chỉ để xem lại, lỗi tải không làm hỏng cuộc trò chuyện đang diễn ra
    }
  }

  function newConversation() {
    setActive(null)
    setMessages([])
    setError(null)
    setAwaitingSymptoms(false)
    setView('chat')
  }

  async function openConversation(conversation) {
    setActive(conversation)
    setAwaitingSymptoms(false)
    setError(null)
    setView('chat')
    setLoadingMessages(true)
    try {
      setMessages(await assistantApi.messages(conversation.conversationId))
    } catch (e) {
      setError(e.message)
    } finally {
      setLoadingMessages(false)
    }
  }

  // Chạy một lượt gọi máy chủ: hiện câu hỏi ngay, nhận kết quả rồi thay thế
  async function run(label, call) {
    setSending(true)
    setError(null)
    const pending = { messageId: `pending-${Date.now()}`, sender: 'nguoi_dung', content: label, sentAt: new Date().toISOString(), citations: [] }
    setMessages((list) => [...list, pending])
    try {
      const result = await call()
      setMessages((list) => [...list.filter((m) => m !== pending), result.question, result.answer])
      return result
    } catch (e) {
      setError(e.message)
      setMessages((list) => list.filter((m) => m !== pending))
      return null
    } finally {
      setSending(false)
    }
  }

  async function send(text = question) {
    const value = text.trim()
    if (!value || sending || readOnly) {
      return
    }
    setQuestion('')
    if (waiting) {
      await analyze(value)
      return
    }
    const result = await run(value, () => (active ? assistantApi.ask(active.conversationId, value) : assistantApi.start(value)))
    if (result) {
      setActive(result.conversation)
      refreshConversations()
    } else {
      setQuestion(value)
    }
  }

  // Tóm tắt chạy ngay, luôn tạo hội thoại mới
  async function summarize() {
    setActive(null)
    setMessages([])
    setAwaitingSymptoms(false)
    setView('chat')
    const result = await run('Tóm tắt hồ sơ khám', () => clinicalApi.summarize(exam.appointmentId))
    if (result) {
      setActive(result.conversation)
      refreshConversations()
    }
  }

  // Phân tích lấy nội dung ô Triệu chứng của form khám; trống thì hỏi lại ngay trong chat
  async function analyze(typed) {
    const symptoms = (typed ?? exam.getSymptoms() ?? '').trim()
    setView('chat')
    if (!symptoms) {
      setActive(null)
      setMessages([{ messageId: `local-${Date.now()}`, sender: 'tro_ly', content: ASK_SYMPTOMS, sentAt: new Date().toISOString(), citations: [], local: true }])
      setAwaitingSymptoms(true)
      return
    }
    if (typed == null) {
      setActive(null)
      setMessages([])
    }
    setAwaitingSymptoms(false)
    const result = await run(`Phân tích triệu chứng: ${symptoms}`, () => clinicalApi.analyze(exam.appointmentId, symptoms))
    if (result) {
      setActive(result.conversation)
      refreshConversations()
    } else if (typed != null) {
      // lỗi thì giữ lại triệu chứng vừa gõ để bác sĩ gửi lại
      setAwaitingSymptoms(true)
      setQuestion(typed)
    }
  }

  const wide = screens.md
  const history = (
    <List
      size="small"
      dataSource={conversations}
      locale={{ emptyText: 'Chưa có hội thoại' }}
      renderItem={(c) => {
        const tag = TYPE_TAGS[c.featureType] ?? TYPE_TAGS[LOOKUP]
        return (
          <List.Item
            onClick={() => openConversation(c)}
            style={{ cursor: 'pointer', paddingInline: 8, borderRadius: 6, background: c.conversationId === active?.conversationId ? '#e3efec' : undefined }}
          >
            <div style={{ minWidth: 0, width: '100%' }}>
              <Typography.Text ellipsis style={{ display: 'block' }}>{c.title}</Typography.Text>
              <Space size={8}>
                <Tag color={tag.color} style={{ marginInlineEnd: 0 }}>{tag.label}</Tag>
                <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                  {dayjs(c.createdAt).format('DD/MM/YYYY HH:mm')}
                </Typography.Text>
              </Space>
            </div>
          </List.Item>
        )
      }}
    />
  )

  return (
    <Drawer
      open={open}
      onClose={() => setOpen(false)}
      placement="right"
      width={wide ? 460 : '100%'}
      title={
        view === 'history' ? 'Lịch sử hội thoại' : 'Hỏi tài liệu nội bộ'
      }
      extra={
        <Space>
          <Tooltip title="Lịch sử hội thoại">
            <Button icon={<HistoryOutlined />} type={view === 'history' ? 'primary' : 'default'} onClick={() => setView(view === 'history' ? 'chat' : 'history')} />
          </Tooltip>
          <Tooltip title="Hội thoại mới">
            <Button icon={<PlusOutlined />} onClick={newConversation} />
          </Tooltip>
        </Space>
      }
      styles={{ body: { padding: 0, display: 'flex', flexDirection: 'column' } }}
    >
      {view === 'history' ? (
        <div style={{ flex: 1, overflowY: 'auto', padding: 12 }}>{history}</div>
      ) : (
        <>
          <div style={{ flex: 1, overflowY: 'auto', padding: 16 }}>
            {loadingMessages ? (
              <Spin style={{ display: 'block', marginTop: 48 }} />
            ) : messages.length === 0 ? (
              <Empty
                image={Empty.PRESENTED_IMAGE_SIMPLE}
                description="Hỏi về quy trình, bảng giá, chính sách hoặc tài liệu chuyên môn của phòng khám"
              >
                <Space wrap style={{ justifyContent: 'center' }}>
                  {(SUGGESTIONS[user.role] ?? []).map((s) => (
                    <Button key={s} size="small" onClick={() => send(s)} disabled={sending}>
                      {s}
                    </Button>
                  ))}
                </Space>
              </Empty>
            ) : (
              messages.map((m) => <MessageBubble key={m.messageId} message={m} />)
            )}
            {sending && (
              <div style={{ display: 'flex', gap: 8, alignItems: 'center', color: '#8c8c8c', margin: '8px 0' }}>
                <Spin size="small" /> Trợ lý đang trả lời...
              </div>
            )}
            <div ref={bottomRef} />
          </div>

          <div style={{ borderTop: '1px solid #f0f0f0', padding: 12 }}>
            {error && <Alert type="warning" showIcon message={error} closable onClose={() => setError(null)} style={{ marginBottom: 8 }} />}
            {exam && (
              <div style={{ marginBottom: 8 }}>
                <Space size={6} style={{ marginBottom: 6 }}>
                  <UserOutlined />
                  <Typography.Text strong>Đang khám: {exam.patientName}</Typography.Text>
                </Space>
                <Space wrap>
                  <Button size="small" icon={<FileSearchOutlined />} onClick={summarize} disabled={sending}>
                    Tóm tắt hồ sơ
                  </Button>
                  <Button size="small" icon={<ExperimentOutlined />} onClick={() => analyze()} disabled={sending}>
                    Phân tích triệu chứng
                  </Button>
                </Space>
              </div>
            )}
            {readOnly ? (
              <Typography.Text type="secondary">
                Hội thoại này chỉ để xem lại. Bấm dấu + để hỏi tra cứu mới.
              </Typography.Text>
            ) : (
              <>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
                  <Input.TextArea
                    value={question}
                    onChange={(e) => setQuestion(e.target.value)}
                    onPressEnter={(e) => {
                      if (!e.shiftKey) {
                        e.preventDefault()
                        send()
                      }
                    }}
                    placeholder={waiting ? 'Nhập triệu chứng của bệnh nhân' : 'Nhập câu hỏi (Enter để gửi, Shift + Enter xuống dòng)'}
                    autoSize={{ minRows: 1, maxRows: 5 }}
                    maxLength={MAX_CHARS}
                    showCount={question.length > MAX_CHARS - 100}
                    disabled={sending}
                  />
                  <Button type="primary" icon={<SendOutlined />} onClick={() => send()} loading={sending} disabled={!question.trim()} />
                </div>
                <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                  Trợ lý chỉ trả lời dựa trên tài liệu nội bộ bạn được phép xem. Hãy kiểm tra lại nguồn trước khi áp dụng.
                </Typography.Text>
              </>
            )}
          </div>
        </>
      )}
    </Drawer>
  )
}
