import { useEffect, useState } from 'react'
import { Alert, Card, Col, DatePicker, Empty, Row, Skeleton, Space, Statistic, Table, Tooltip, Typography } from 'antd'
import dayjs from 'dayjs'
import { statisticsApi } from '../../api/statisticsApi'
import { errorMessage } from '../../utils/formErrors'
import { formatVnd } from '../../utils/format'

const FORMAT = 'YYYY-MM-DD'
const STATUS_LABELS = {
  da_dat: 'Đã đặt',
  da_den: 'Đã đến',
  dang_kham: 'Đang khám',
  hoan_thanh: 'Hoàn thành',
  vang_mat: 'Vắng mặt',
  da_huy: 'Đã hủy',
}
const percent = (value) => `${(value * 100).toFixed(1)}%`

// Biểu đồ cột số lượt khám mỗi ngày, vẽ bằng SVG để không thêm thư viện; cột đậm là lượt đã hoàn thành
function DailyChart({ daily }) {
  const max = Math.max(1, ...daily.map((d) => d.total))
  const width = 100 / daily.length
  return (
    <>
      <svg viewBox="0 0 100 40" preserveAspectRatio="none" style={{ width: '100%', height: 160 }} role="img" aria-label="Số lượt khám mỗi ngày">
        {daily.map((d, i) => {
          const total = (d.total / max) * 36
          const done = (d.completed / max) * 36
          return (
            <g key={d.date}>
              <title>{`${dayjs(d.date).format('DD/MM')}: ${d.total} lượt, ${d.completed} hoàn thành`}</title>
              <rect x={i * width + width * 0.1} y={38 - total} width={width * 0.8} height={total} fill="#9cc9c1" />
              <rect x={i * width + width * 0.1} y={38 - done} width={width * 0.8} height={done} fill="#0f6b5f" />
            </g>
          )
        })}
        <line x1="0" y1="38" x2="100" y2="38" stroke="#d9d9d9" strokeWidth="0.3" />
      </svg>
      {/* mốc ngày hai đầu và giá trị cao nhất để biết cột ứng với khoảng nào */}
      <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 4, fontSize: 12, color: '#8c8c8c' }}>
        <span>{dayjs(daily[0].date).format('DD/MM')}</span>
        <span>Cột cao nhất: {max} lượt/ngày</span>
        <span>{dayjs(daily[daily.length - 1].date).format('DD/MM')}</span>
      </div>
    </>
  )
}

// Tổng quan cho chủ phòng khám trong một khoảng ngày (mặc định 30 ngày gần nhất)
export function StatisticsPage() {
  const [range, setRange] = useState([dayjs().subtract(29, 'day'), dayjs()])
  const [state, setState] = useState({ key: null, data: null, error: null })
  const key = `${range[0].format(FORMAT)}|${range[1].format(FORMAT)}`

  useEffect(() => {
    let cancelled = false
    statisticsApi
      .overview(range[0].format(FORMAT), range[1].format(FORMAT))
      .then((data) => !cancelled && setState({ key, data, error: null }))
      .catch((e) => !cancelled && setState({ key, data: null, error: errorMessage(e) }))
    return () => {
      cancelled = true
    }
  }, [range, key])

  const loading = state.key !== key
  const data = state.data

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <Space wrap align="center">
        <Typography.Title level={2} style={{ margin: 0 }}>Thống kê</Typography.Title>
        <DatePicker.RangePicker
          allowClear={false}
          format="DD/MM/YYYY"
          value={range}
          disabledDate={(d) => d.isAfter(dayjs().add(1, 'year'))}
          onChange={(value) => value && setRange(value)}
        />
        <Typography.Text type="secondary">Tính theo ngày khám của lịch hẹn</Typography.Text>
      </Space>

      {state.error && !loading && <Alert type="error" showIcon message={state.error} />}
      {loading && <Skeleton active />}
      {data && !loading && (
        <>
          <Row gutter={[16, 16]}>
            <Col xs={12} md={8}><Card><Statistic title="Tổng lịch hẹn" value={data.totalAppointments} /></Card></Col>
            <Col xs={12} md={8}><Card><Statistic title="Đã khám xong" value={data.appointmentsByStatus.hoan_thanh} /></Card></Col>
            <Col xs={12} md={8}><Card><Statistic title="Bệnh nhân mới" value={data.newPatients} /></Card></Col>
            <Col xs={12} md={8}>
              <Card>
                <Tooltip title="Tổng giá hiện tại của các dịch vụ đã thực hiện. Hệ thống không lưu giá tại thời điểm làm nên đây chỉ là số ước tính.">
                  <Statistic title="Doanh thu ước tính" value={formatVnd(data.estimatedRevenue)} />
                </Tooltip>
              </Card>
            </Col>
            <Col xs={12} md={8}>
              <Card>
                <Tooltip title="Vắng mặt / (hoàn thành + vắng mặt)">
                  <Statistic title="Tỉ lệ vắng mặt" value={percent(data.noShowRate)} />
                </Tooltip>
              </Card>
            </Col>
            <Col xs={12} md={8}>
              <Card>
                <Tooltip title="Lịch đã hủy / tổng lịch hẹn">
                  <Statistic title="Tỉ lệ hủy lịch" value={percent(data.cancelRate)} />
                </Tooltip>
              </Card>
            </Col>
          </Row>

          <Card title="Lượt khám mỗi ngày" extra={<Typography.Text type="secondary">Cột đậm: đã hoàn thành. Không tính lịch hủy.</Typography.Text>}>
            {data.totalAppointments === 0 ? <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có lịch hẹn trong khoảng này" /> : <DailyChart daily={data.daily} />}
          </Card>

          <Row gutter={[16, 16]}>
            <Col xs={24} md={12}>
              <Card title="Lịch hẹn theo trạng thái">
                <Table
                  size="small"
                  pagination={false}
                  rowKey="status"
                  dataSource={Object.entries(data.appointmentsByStatus).map(([status, count]) => ({ status, count }))}
                  columns={[
                    { title: 'Trạng thái', dataIndex: 'status', render: (v) => STATUS_LABELS[v] ?? v },
                    { title: 'Số lịch', dataIndex: 'count', align: 'right' },
                  ]}
                />
              </Card>
            </Col>
            <Col xs={24} md={12}>
              <Card title="Dịch vụ thực hiện nhiều nhất">
                <Table
                  size="small"
                  pagination={false}
                  rowKey="serviceId"
                  dataSource={data.topServices}
                  locale={{ emptyText: 'Chưa có dịch vụ nào được thực hiện' }}
                  columns={[
                    { title: 'Dịch vụ', dataIndex: 'serviceName' },
                    { title: 'Lượt', dataIndex: 'count', align: 'right' },
                    { title: 'Ước tính', dataIndex: 'revenue', align: 'right', render: formatVnd },
                  ]}
                />
              </Card>
            </Col>
          </Row>

          <Card title="Theo bác sĩ">
            <Table
              size="small"
              pagination={false}
              rowKey="doctorId"
              dataSource={data.doctors}
              scroll={{ x: true }}
              locale={{ emptyText: 'Chưa có lượt khám nào' }}
              columns={[
                { title: 'Bác sĩ', dataIndex: 'doctorName' },
                { title: 'Lượt khám (không tính hủy)', dataIndex: 'total', align: 'right' },
                { title: 'Đã hoàn thành', dataIndex: 'completed', align: 'right' },
              ]}
            />
          </Card>
        </>
      )}
    </Space>
  )
}
