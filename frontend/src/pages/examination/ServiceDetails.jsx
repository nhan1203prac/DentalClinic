import { useEffect } from 'react'
import { Alert, Button, Input, Radio, Select, Table, Tag, Typography } from 'antd'
import { DeleteOutlined, PlusOutlined } from '@ant-design/icons'
import { useDispatch, useSelector } from 'react-redux'
import { fetchServices } from '../../store/servicesSlice'

// Răng vĩnh viễn theo FDI: cung 1–4, mỗi cung 8 răng
const TOOTH_OPTIONS = [1, 2, 3, 4].flatMap((quadrant) =>
  [1, 2, 3, 4, 5, 6, 7, 8].map((position) => {
    const tooth = quadrant * 10 + position
    return { value: tooth, label: String(tooth) }
  }),
)

const RESULT_OPTIONS = [
  { value: 'da_thuc_hien', label: 'Đã làm' },
  { value: 'khong_thuc_hien', label: 'Không làm' },
]

let newRowCount = 0

// BR-33, BR-34: chốt dịch vụ đăng ký và thêm dịch vụ phát sinh.
// Dòng đã lưu không xóa được; dòng mới chưa lưu thì bỏ được
export function ServiceDetails({ rows, stepLabels, editable, correcting, onChange }) {
  // Sửa hồ sơ đã hoàn thành: chỉ số răng và ghi chú
  const writable = editable || correcting
  const dispatch = useDispatch()
  const { items: services, status } = useSelector((state) => state.services)

  useEffect(() => {
    dispatch(fetchServices())
  }, [dispatch])

  const patch = (key, values) => onChange(rows.map((r) => (r.key === key ? { ...r, ...values } : r)))

  function add() {
    newRowCount += 1
    onChange([...rows, { key: `n${newRowCount}`, status: 'da_thuc_hien' }])
  }

  const columns = [
    {
      title: 'Dịch vụ',
      width: 260,
      render: (_, r) => (
        <>
          {r.detailId ? (
            r.serviceName
          ) : (
            <Select
              showSearch
              style={{ width: '100%' }}
              placeholder="Chọn dịch vụ"
              optionFilterProp="label"
              loading={status === 'loading'}
              value={r.serviceId}
              onChange={(serviceId) => patch(r.key, { serviceId })}
              options={services.map((s) => ({ value: s.serviceId, label: s.serviceName }))}
            />
          )}
          {r.status === 'dang_ky' && <div><Tag color="warning">Chưa chốt</Tag></div>}
          {r.stepId && <div><Tag color="blue" style={{ whiteSpace: 'normal' }}>{stepLabels[r.stepId] ?? 'Bước lộ trình'}</Tag></div>}
        </>
      ),
    },
    {
      title: 'Răng',
      width: 110,
      render: (_, r) => (
        <Select
          showSearch
          allowClear
          style={{ width: '100%' }}
          placeholder="—"
          disabled={!writable}
          value={r.toothNumber ?? undefined}
          onChange={(toothNumber) => patch(r.key, { toothNumber })}
          options={TOOTH_OPTIONS}
        />
      ),
    },
    {
      title: 'Kết quả',
      width: 200,
      render: (_, r) => (
        <Radio.Group
          optionType="button"
          buttonStyle="solid"
          disabled={!editable}
          options={RESULT_OPTIONS}
          value={r.status}
          onChange={(e) => patch(r.key, { status: e.target.value })}
        />
      ),
    },
    {
      title: 'Ghi chú',
      width: 220,
      render: (_, r) => <Input maxLength={255} disabled={!writable} value={r.note ?? ''} onChange={(e) => patch(r.key, { note: e.target.value })} />,
    },
    {
      title: '',
      width: 60,
      render: (_, r) =>
        !r.detailId && (
          <Button type="text" danger icon={<DeleteOutlined />} aria-label="Bỏ dòng" onClick={() => onChange(rows.filter((x) => x.key !== r.key))} />
        ),
    },
  ]

  return (
    <>
      {status === 'failed' && <Alert type="warning" showIcon message="Không tải được danh sách dịch vụ" style={{ marginBottom: 16 }} />}
      <Table
        rowKey="key"
        size="small"
        columns={columns}
        dataSource={rows}
        pagination={false}
        scroll={{ x: 850 }}
        locale={{ emptyText: 'Chưa có dịch vụ nào' }}
      />
      {editable && (
        <>
          <Button icon={<PlusOutlined />} onClick={add} style={{ marginTop: 12 }}>Thêm dịch vụ phát sinh</Button>
          <Typography.Paragraph type="secondary" style={{ marginTop: 8, marginBottom: 0 }}>
            Dịch vụ đã lưu không xóa được; nếu không làm thì chọn “Không làm”.
          </Typography.Paragraph>
        </>
      )}
    </>
  )
}
