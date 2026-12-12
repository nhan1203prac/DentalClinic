import { Alert, Tag } from 'antd'
import { FileTextOutlined } from '@ant-design/icons'
import { documentTypeInfo, openDocumentFile } from '../../utils/documents'
import { AnswerText } from './AnswerText'

// BR-63: câu cảnh báo backend thêm vào cuối kết quả phân tích triệu chứng, hiện thành dòng riêng
const ANALYSIS_WARNING = 'Gợi ý chỉ mang tính tham khảo, bác sĩ là người quyết định.'

// message.local: tin của giao diện (ví dụ hỏi lại triệu chứng), chưa lưu ở máy chủ
export function MessageBubble({ message: m }) {
  const mine = m.sender === 'nguoi_dung'
  const openSource = (source) => openDocumentFile(source.documentId, source.documentName)
  const hasWarning = !mine && m.content.trimEnd().endsWith(ANALYSIS_WARNING)
  const content = hasWarning ? m.content.trimEnd().slice(0, -ANALYSIS_WARNING.length).trimEnd() : m.content
  return (
    <div style={{ display: 'flex', justifyContent: mine ? 'flex-end' : 'flex-start', margin: '8px 0' }}>
      <div
        style={{
          maxWidth: '92%',
          padding: '8px 12px',
          borderRadius: 12,
          background: mine ? '#0f6b5f' : '#efeadf',
          color: mine ? '#fff' : undefined,
          whiteSpace: mine ? 'pre-wrap' : undefined,
          wordBreak: 'break-word',
        }}
      >
        {mine ? m.content : <AnswerText content={content} citations={m.citations} onCite={openSource} />}
        {!mine && m.citations.length > 0 && (
          <div style={{ marginTop: 8, display: 'flex', flexDirection: 'column', gap: 4 }}>
            {m.citations.map((c) => {
              const info = documentTypeInfo(c.documentType)
              return (
                <Tag
                  key={c.number}
                  icon={<FileTextOutlined />}
                  color={info.color}
                  style={{ cursor: 'pointer', whiteSpace: 'normal', marginInlineEnd: 0, width: 'fit-content', maxWidth: '100%' }}
                  onClick={() => openSource(c)}
                >
                  [{c.number}] {c.documentName}
                  {c.location && <span style={{ opacity: 0.75 }}> – {c.location}</span>}
                </Tag>
              )
            })}
          </div>
        )}
        {hasWarning && <Alert type="warning" showIcon message={ANALYSIS_WARNING} style={{ marginTop: 8, padding: '4px 8px', fontSize: 12 }} />}
      </div>
    </div>
  )
}
