import { Collapse, Space, Typography } from 'antd'
import { splitPlans } from '../../utils/treatment'

// Chia lộ trình thành hai mục thu gọn được: "Đang thực hiện" (mở sẵn) và "Lộ trình khác" (đã hoàn thành hoặc đã dừng, thu gọn sẵn)
export function PlanSections({ plans, renderPlan }) {
  const { current, finished } = splitPlans(plans)
  const section = (key, label, list, empty) => ({
    key,
    label: `${label} (${list.length})`,
    children:
      list.length === 0 ? (
        <Typography.Text type="secondary">{empty}</Typography.Text>
      ) : (
        <Space direction="vertical" size="middle" style={{ width: '100%' }}>{list.map(renderPlan)}</Space>
      ),
  })
  return (
    <Collapse
      defaultActiveKey={['current']}
      items={[
        section('current', 'Lộ trình đang thực hiện', current, 'Không có lộ trình đang thực hiện.'),
        section('other', 'Lộ trình khác (đã hoàn thành hoặc đã dừng)', finished, 'Không có lộ trình khác.'),
      ]}
    />
  )
}
