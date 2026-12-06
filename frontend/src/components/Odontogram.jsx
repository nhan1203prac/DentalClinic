import { LOWER_TEETH, TOOTH_CONDITIONS, UPPER_TEETH, toothCondition } from '../utils/teeth'

const CELL = 40
const MIDLINE_GAP = 16
const WIDTH = CELL * 16 + MIDLINE_GAP

// Hình răng hàm dưới (thân ở trên, chân ở dưới) trong khung rộng 36; răng hàm trên lật dọc
const MOLAR = 'M4 10 Q4 2 12 4 Q18 7 24 4 Q32 2 32 10 L31 30 L28 52 Q25 56 23 50 L20 36 L16 36 L13 50 Q11 56 8 52 L5 30 Z'
const SINGLE = 'M8 8 Q8 2 18 2 Q28 2 28 8 L27 30 L21 52 Q18 58 15 52 L9 30 Z'

function Tooth({ number, x, y, upper, mark, previous, selected, onSelect }) {
  // đánh dấu của lần này đè lên tình trạng cũ; tình trạng cũ hiện nhạt, viền đứt
  const shown = mark ?? previous
  const condition = shown && toothCondition(shown.condition)
  const faded = !mark && Boolean(previous)
  const label = `Răng ${number}: ${condition ? condition.label + (faded ? ' (lần khám trước)' : '') : 'chưa ghi nhận'}`

  function onKeyDown(e) {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault()
      onSelect(number)
    }
  }

  return (
    <g
      transform={`translate(${x}, ${y})`}
      role="button"
      tabIndex={0}
      aria-label={label}
      aria-pressed={selected}
      onClick={() => onSelect(number)}
      onKeyDown={onKeyDown}
      style={{ cursor: 'pointer' }}
    >
      <title>{label}</title>
      <rect width={CELL} height={80} rx={6} fill={selected ? '#e6f4ff' : 'transparent'} stroke={selected ? '#1677ff' : 'none'} />
      <path
        d={number % 10 >= 6 ? MOLAR : SINGLE}
        transform={upper ? 'translate(2, 78) scale(1, -1)' : 'translate(2, 2)'}
        fill={condition?.color ?? '#fff'}
        fillOpacity={faded ? 0.35 : 1}
        stroke={mark ? '#262626' : '#8c8c8c'}
        strokeWidth={mark ? 1.8 : 1}
        strokeDasharray={faded ? '3 2' : undefined}
      />
      {condition && (
        <text x={CELL / 2} y={upper ? 60 : 24} textAnchor="middle" fontSize={13} fontWeight={700} fill="#141414" fillOpacity={faded ? 0.55 : 1}>
          {condition.code}
        </text>
      )}
      {/* số răng nằm phía giữa hai hàm */}
      <text x={CELL / 2} y={upper ? 95 : -6} textAnchor="middle" fontSize={12} fill="#595959" fontWeight={selected ? 700 : 400}>
        {number}
      </text>
    </g>
  )
}

// Sơ đồ 32 răng vĩnh viễn theo FDI. marks, previous: object tra theo số răng
export function Odontogram({ marks, previous = {}, selected, onSelect }) {
  const row = (numbers, y, upper) =>
    numbers.map((number, i) => (
      <Tooth
        key={number}
        number={number}
        x={i * CELL + (i >= 8 ? MIDLINE_GAP : 0)}
        y={y}
        upper={upper}
        mark={marks[number]}
        previous={previous[number]}
        selected={selected === number}
        onSelect={onSelect}
      />
    ))

  return (
    <div style={{ overflowX: 'auto' }}>
      <svg viewBox={`0 0 ${WIDTH} 224`} style={{ width: '100%', minWidth: 560, maxWidth: 860, display: 'block', margin: '0 auto' }} role="group" aria-label="Sơ đồ răng">
        <line x1={WIDTH / 2} y1={0} x2={WIDTH / 2} y2={224} stroke="#d9d9d9" strokeDasharray="4 4" />
        <line x1={0} y1={112} x2={WIDTH} y2={112} stroke="#d9d9d9" strokeDasharray="4 4" />
        {row(UPPER_TEETH, 4, true)}
        {row(LOWER_TEETH, 138, false)}
      </svg>
      <div style={{ display: 'flex', justifyContent: 'space-between', maxWidth: 860, minWidth: 560, margin: '0 auto', color: '#8c8c8c', fontSize: 12 }}>
        <span>Bên phải người bệnh</span>
        <span>Bên trái người bệnh</span>
      </div>
    </div>
  )
}

export function ToothLegend({ showPreviousHint = true }) {
  return (
    <div style={{ display: 'flex', flexWrap: 'wrap', gap: 12, fontSize: 13 }}>
      {TOOTH_CONDITIONS.map((c) => (
        <span key={c.value} style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
          <span style={{ background: c.color, border: '1px solid #8c8c8c', borderRadius: 4, minWidth: 22, textAlign: 'center', fontWeight: 700, fontSize: 12 }}>{c.code}</span>
          {c.label}
        </span>
      ))}
      {showPreviousHint && <span style={{ color: '#8c8c8c' }}>Màu nhạt, viền đứt: ghi nhận ở lần khám trước</span>}
    </div>
  )
}
