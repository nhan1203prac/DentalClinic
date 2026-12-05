import { useState } from 'react'
import { Button, Input, Radio, Space, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import { Odontogram, ToothLegend } from '../../components/Odontogram'
import { TOOTH_CONDITIONS, byToothNumber, toothCondition } from '../../utils/teeth'

// BR-33: bấm vào răng rồi chọn tình trạng. marks là răng đánh dấu trong lần khám này
export function ToothChart({ marks, previousTeeth, editable, onChange }) {
  const [selected, setSelected] = useState(null)
  const previous = byToothNumber(previousTeeth)
  const mark = marks[selected]
  const before = previous[selected]
  const markedNumbers = Object.keys(marks).map(Number).sort((a, b) => a - b)

  const setMark = (patch) => onChange({ ...marks, [selected]: { note: '', ...mark, ...patch } })

  function unmark() {
    const rest = { ...marks }
    delete rest[selected]
    onChange(rest)
  }

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <ToothLegend />
      <Odontogram marks={marks} previous={previous} selected={selected} onSelect={setSelected} />

      {selected ? (
        <div style={{ border: '1px solid #f0f0f0', borderRadius: 8, padding: 16 }}>
          <Typography.Title level={5} style={{ marginTop: 0 }}>Răng {selected}</Typography.Title>
          <Typography.Paragraph type="secondary">
            {before
              ? `Lần khám ${dayjs(before.examDate).format('DD/MM/YYYY')}: ${toothCondition(before.condition)?.label}${before.note ? ` · ${before.note}` : ''}`
              : 'Các lần khám trước chưa ghi nhận răng này'}
          </Typography.Paragraph>
          <Radio.Group
            disabled={!editable}
            optionType="button"
            buttonStyle="solid"
            value={mark?.condition ?? null}
            onChange={(e) => setMark({ condition: e.target.value })}
            options={TOOTH_CONDITIONS.map((c) => ({ value: c.value, label: c.label }))}
          />
          <Input
            style={{ marginTop: 12 }}
            maxLength={500}
            aria-label={`Ghi chú răng ${selected}`}
            placeholder={mark ? 'Ghi chú cho răng này' : 'Chọn tình trạng trước khi ghi chú'}
            disabled={!editable || !mark}
            value={mark?.note ?? ''}
            onChange={(e) => setMark({ note: e.target.value })}
          />
          {editable && mark && <Button type="link" danger style={{ paddingLeft: 0, marginTop: 8 }} onClick={unmark}>Bỏ đánh dấu lần này</Button>}
        </div>
      ) : (
        <Typography.Text type="secondary">Bấm vào một răng để {editable ? 'đánh dấu' : 'xem'} tình trạng.</Typography.Text>
      )}

      <div>
        <Typography.Text strong>Ghi nhận lần này: </Typography.Text>
        {markedNumbers.length === 0 && <Typography.Text type="secondary">chưa có</Typography.Text>}
        {markedNumbers.map((n) => (
          <Tag key={n} style={{ cursor: 'pointer' }} onClick={() => setSelected(n)}>
            {n}: {toothCondition(marks[n].condition)?.label}
          </Tag>
        ))}
      </div>
    </Space>
  )
}
