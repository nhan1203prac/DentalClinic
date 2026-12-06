import { useState } from 'react'
import { Space, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import { Odontogram, ToothLegend } from '../../components/Odontogram'
import { byToothNumber, toothCondition } from '../../utils/teeth'

// Sơ đồ răng chỉ xem: bấm vào răng để xem ghi chú. teeth: [{ toothNumber, condition, note, examDate? }]
export function ReadOnlyTeeth({ teeth }) {
  const [selected, setSelected] = useState(null)
  const marks = byToothNumber(teeth)
  const current = marks[selected]

  return (
    <Space direction="vertical" size="small" style={{ width: '100%' }}>
      <ToothLegend showPreviousHint={false} />
      <Odontogram marks={marks} selected={selected} onSelect={setSelected} />
      {current && (
        <Typography.Text>
          Răng {selected}: <strong>{toothCondition(current.condition)?.label}</strong>
          {current.note ? ` · ${current.note}` : ''}
          {current.examDate ? ` (ghi nhận ${dayjs(current.examDate).format('DD/MM/YYYY')})` : ''}
        </Typography.Text>
      )}
      <div>
        {teeth.map((t) => (
          <Tag key={t.toothNumber} style={{ cursor: 'pointer' }} onClick={() => setSelected(t.toothNumber)}>
            {t.toothNumber}: {toothCondition(t.condition)?.label}
          </Tag>
        ))}
      </div>
    </Space>
  )
}
