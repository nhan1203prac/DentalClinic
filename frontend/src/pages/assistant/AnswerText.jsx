import { Fragment } from 'react'
import { Tooltip, Typography } from 'antd'

// Hiển thị câu trả lời của Gemini: xử lý **đậm**, gạch đầu dòng và số nguồn [n] (bấm vào mở tài liệu).
// Không dùng HTML trong nội dung để tránh chèn mã
function inline(text, citations, onCite, keyPrefix) {
  const parts = text.split(/(\*\*[^*]+\*\*|\[\d+\])/g)
  return parts.map((part, i) => {
    const key = `${keyPrefix}-${i}`
    const bold = part.match(/^\*\*([^*]+)\*\*$/)
    if (bold) return <strong key={key}>{bold[1]}</strong>
    const cite = part.match(/^\[(\d+)\]$/)
    if (cite) {
      const source = citations.find((c) => c.number === Number(cite[1]))
      if (!source) return <Fragment key={key}>{part}</Fragment>
      return (
        <Tooltip key={key} title={`${source.documentName} – ${source.location}`}>
          <sup>
            <Typography.Link onClick={() => onCite(source)} style={{ fontSize: 11, marginLeft: 1 }}>
              [{source.number}]
            </Typography.Link>
          </sup>
        </Tooltip>
      )
    }
    return <Fragment key={key}>{part}</Fragment>
  })
}

export function AnswerText({ content, citations = [], onCite }) {
  const lines = content.split('\n')
  const blocks = []
  let list = null
  lines.forEach((raw, i) => {
    const bullet = raw.match(/^(\s*)[-*•]\s+(.*)$/)
    if (bullet) {
      if (!list) {
        list = []
        blocks.push({ type: 'list', items: list })
      }
      list.push({ depth: bullet[1].length >= 2 ? 1 : 0, text: bullet[2], key: i })
      return
    }
    list = null
    if (raw.trim()) blocks.push({ type: 'p', text: raw.replace(/^#+\s*/, ''), key: i })
  })
  return (
    <div className="answer-text">
      {blocks.map((block, b) =>
        block.type === 'list' ? (
          <ul key={b} style={{ margin: '4px 0', paddingLeft: 20 }}>
            {block.items.map((item) => (
              <li key={item.key} style={{ marginLeft: item.depth * 16 }}>
                {inline(item.text, citations, onCite, `${b}-${item.key}`)}
              </li>
            ))}
          </ul>
        ) : (
          <p key={b} style={{ margin: '4px 0' }}>
            {inline(block.text, citations, onCite, `${b}`)}
          </p>
        ),
      )}
    </div>
  )
}
