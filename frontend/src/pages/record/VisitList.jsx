import { Collapse, Empty, Space, Tag, Typography } from 'antd'
import dayjs from 'dayjs'
import { shortTime } from '../../utils/week'
import { ReadOnlyTeeth } from './ReadOnlyTeeth'

const TYPES = { kham_moi: { label: 'Khám mới', color: 'blue' }, tai_kham: { label: 'Tái khám', color: 'purple' } }

function Field({ label, value }) {
  if (!value) {
    return null
  }
  return (
    <div style={{ marginBottom: 8 }}>
      <Typography.Text type="secondary">{label}</Typography.Text>
      <div style={{ whiteSpace: 'pre-wrap' }}>{value}</div>
    </div>
  )
}

function VisitBody({ visit, compact }) {
  const done = visit.services.filter((s) => s.status === 'da_thuc_hien')
  const skipped = visit.services.filter((s) => s.status === 'khong_thuc_hien')
  return (
    <>
      <Field label="Lý do khám" value={visit.reason} />
      <Field label="Triệu chứng" value={visit.symptoms} />
      <Field label="Chẩn đoán" value={visit.diagnosis} />
      <Field label="Nội dung điều trị" value={visit.treatmentContent} />
      <Field label="Ghi chú, dặn dò" value={visit.note} />
      {done.length > 0 && (
        <div style={{ marginBottom: 8 }}>
          <Typography.Text type="secondary">Dịch vụ đã thực hiện</Typography.Text>
          <div>
            {done.map((s, i) => (
              <Tag key={i} color="green">
                {s.serviceName}
                {s.toothNumber ? ` · răng ${s.toothNumber}` : ''}
                {s.note ? ` · ${s.note}` : ''}
              </Tag>
            ))}
          </div>
        </div>
      )}
      {!compact && skipped.length > 0 && (
        <div style={{ marginBottom: 8 }}>
          <Typography.Text type="secondary">Không thực hiện</Typography.Text>
          <div>{skipped.map((s, i) => <Tag key={i}>{s.serviceName}</Tag>)}</div>
        </div>
      )}
      {!compact && visit.teeth.length > 0 && (
        <div>
          <Typography.Text type="secondary">Sơ đồ răng lần này</Typography.Text>
          <ReadOnlyTeeth teeth={visit.teeth} />
        </div>
      )}
    </>
  )
}

// Dòng thời gian các lần khám đã hoàn thành, mới nhất trước.
// compact: bản gọn cho màn khám, bỏ sơ đồ răng từng lần và dịch vụ không thực hiện
export function VisitList({ visits, compact }) {
  if (visits.length === 0) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có lần khám nào hoàn thành" />
  }
  return (
    <Collapse
      defaultActiveKey={[visits[0].examRecordId]}
      items={visits.map((v) => ({
        key: v.examRecordId,
        label: (
          <Space wrap size={4}>
            <Typography.Text strong>{dayjs(v.appointmentDate).format('DD/MM/YYYY')} {shortTime(v.appointmentTime)}</Typography.Text>
            <Tag color={TYPES[v.appointmentType]?.color}>{TYPES[v.appointmentType]?.label ?? v.appointmentType}</Tag>
            <Typography.Text type="secondary">{v.doctorName}</Typography.Text>
            {v.diagnosis && <Typography.Text ellipsis style={{ maxWidth: 260 }}>{v.diagnosis}</Typography.Text>}
          </Space>
        ),
        children: <VisitBody visit={v} compact={compact} />,
      }))}
    />
  )
}
