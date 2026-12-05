import { useState } from 'react'
import { Button, Card, Empty, Form, Input, List, Popconfirm, Space, Tag, Typography, message } from 'antd'
import { MinusCircleOutlined, PlusOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { treatmentApi } from '../../api/treatmentApi'
import { EntityFormModal } from '../../components/EntityFormModal'
import { errorMessage } from '../../utils/formErrors'
import { PLAN_STATUSES, STEP_STATUSES, isPerformable } from '../../utils/treatment'
import { StepFields } from './StepFields'
import { toStepForm, toStepPayload } from './stepForm'

const formatDate = (value) => dayjs(value).format('DD/MM/YYYY')

const PLAN_NAME_RULES = [{ required: true, whitespace: true, message: 'Chưa nhập tên lộ trình' }, { max: 150, message: 'Tối đa 150 ký tự' }]

// Lộ trình điều trị của người khám (BR-40, BR-41). Thay đổi lộ trình lưu ngay;
// riêng "Làm trong lượt này" chỉ thêm dòng dịch vụ, lưu cùng hồ sơ khám.
export function TreatmentPlans({ patientId, plans, editable, linkedStepIds, onPlanChanged, onPerform }) {
  // { type: 'create' } | { type: 'rename', plan } | { type: 'addStep', plan } | { type: 'editStep', step }
  const [dialog, setDialog] = useState(null)
  const [busy, setBusy] = useState(false)
  const close = () => setDialog(null)

  function apply(plan, successText) {
    onPlanChanged(plan)
    message.success(successText)
    close()
  }

  async function run(call, successText) {
    setBusy(true)
    try {
      apply(await call(), successText)
    } catch (e) {
      message.error(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  const setPlanStatus = (plan, status) =>
    run(() => treatmentApi.updatePlan(plan.planId, { planName: plan.planName, status }), status === 'tam_dung' ? 'Đã tạm dừng lộ trình' : 'Đã tiếp tục lộ trình')

  const setStepStatus = (step, status) =>
    run(() => treatmentApi.updateStep(step.stepId, { ...toStepPayload(toStepForm(step)), status }), status === 'huy' ? 'Đã hủy bước' : 'Đã khôi phục bước')

  function stepActions(plan, step) {
    if (!editable || plan.status === 'hoan_thanh' || step.status === 'da_thuc_hien') {
      return []
    }
    const actions = []
    if (isPerformable(plan, step)) {
      actions.push(
        linkedStepIds.includes(step.stepId) ? (
          <Typography.Text key="linked" type="secondary">Đã có trong lượt này</Typography.Text>
        ) : (
          <Button key="perform" type="primary" ghost size="small" onClick={() => onPerform(step)}>Làm trong lượt này</Button>
        ),
      )
    }
    actions.push(<Button key="edit" type="link" size="small" onClick={() => setDialog({ type: 'editStep', step })}>Sửa</Button>)
    actions.push(
      step.status === 'huy' ? (
        <Button key="restore" type="link" size="small" disabled={busy} onClick={() => setStepStatus(step, 'chua_thuc_hien')}>Khôi phục</Button>
      ) : (
        <Popconfirm key="cancel" title={`Hủy bước ${step.stepOrder}?`} okText="Hủy bước" cancelText="Không" onConfirm={() => setStepStatus(step, 'huy')}>
          <Button type="link" size="small" danger disabled={busy}>Hủy bước</Button>
        </Popconfirm>
      ),
    )
    return actions
  }

  function planActions(plan) {
    if (!editable || plan.status === 'hoan_thanh') {
      return null
    }
    return (
      <Space wrap>
        <Button size="small" onClick={() => setDialog({ type: 'rename', plan })}>Đổi tên</Button>
        {plan.status === 'tam_dung' ? (
          <Button size="small" disabled={busy} onClick={() => setPlanStatus(plan, 'dang_thuc_hien')}>Tiếp tục</Button>
        ) : (
          <Popconfirm title="Tạm dừng lộ trình?" description="Không làm được bước nào cho tới khi tiếp tục." okText="Tạm dừng" cancelText="Không" onConfirm={() => setPlanStatus(plan, 'tam_dung')}>
            <Button size="small" disabled={busy}>Tạm dừng</Button>
          </Popconfirm>
        )}
      </Space>
    )
  }

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      {plans.length === 0 && <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có lộ trình điều trị" />}
      {plans.map((plan) => (
        <Card
          key={plan.planId}
          type="inner"
          title={
            <Space wrap>
              <span style={{ whiteSpace: 'normal' }}>{plan.planName}</span>
              <Tag color={PLAN_STATUSES[plan.status]?.color}>{PLAN_STATUSES[plan.status]?.label ?? plan.status}</Tag>
            </Space>
          }
        >
          <Space wrap style={{ width: '100%', justifyContent: 'space-between' }}>
            <Typography.Text type="secondary">{plan.doctorName} lập ngày {formatDate(plan.startDate)}</Typography.Text>
            {planActions(plan)}
          </Space>
          <List
            dataSource={plan.steps}
            rowKey="stepId"
            renderItem={(step) => (
              <List.Item style={{ flexWrap: 'wrap', gap: 8 }}>
                <div style={{ flex: '1 1 260px' }}>
                  <Typography.Text strong delete={step.status === 'huy'}>Bước {step.stepOrder}. {step.content}</Typography.Text>
                  <div>
                    <Tag color={STEP_STATUSES[step.status]?.color}>{STEP_STATUSES[step.status]?.label ?? step.status}</Tag>
                    <Typography.Text type="secondary">
                      {step.serviceName ?? 'Chưa chọn dịch vụ'}
                      {step.plannedDate ? ` · dự kiến ${formatDate(step.plannedDate)}` : ''}
                    </Typography.Text>
                  </div>
                </div>
                <Space wrap>{stepActions(plan, step)}</Space>
              </List.Item>
            )}
          />
          {editable && plan.status !== 'hoan_thanh' && (
            <Button icon={<PlusOutlined />} onClick={() => setDialog({ type: 'addStep', plan })}>Thêm bước</Button>
          )}
        </Card>
      ))}
      {editable && <Button type="dashed" icon={<PlusOutlined />} onClick={() => setDialog({ type: 'create' })}>Tạo lộ trình</Button>}

      <EntityFormModal
        open={dialog?.type === 'create'}
        title="Tạo lộ trình điều trị"
        initialValues={{ steps: [{}] }}
        onCancel={close}
        onSubmit={async (values) =>
          apply(await treatmentApi.createPlan({ patientId, planName: values.planName.trim(), steps: values.steps.map(toStepPayload) }), 'Đã tạo lộ trình')
        }
      >
        <Form.Item name="planName" label="Tên lộ trình" rules={PLAN_NAME_RULES}>
          <Input placeholder="Ví dụ: điều trị tủy răng 36" />
        </Form.Item>
        <Form.List name="steps">
          {(fields, { add, remove }) => (
            <>
              {fields.map(({ key, name }, index) => (
                <Card
                  key={key}
                  size="small"
                  title={`Bước ${index + 1}`}
                  style={{ marginBottom: 12 }}
                  extra={fields.length > 1 && <Button type="text" danger icon={<MinusCircleOutlined />} aria-label={`Bỏ bước ${index + 1}`} onClick={() => remove(name)} />}
                >
                  <StepFields prefix={name} />
                </Card>
              ))}
              <Button icon={<PlusOutlined />} disabled={fields.length >= 30} onClick={() => add({})}>Thêm bước nữa</Button>
            </>
          )}
        </Form.List>
      </EntityFormModal>

      <EntityFormModal
        open={dialog?.type === 'rename'}
        title="Đổi tên lộ trình"
        initialValues={{ planName: dialog?.plan?.planName }}
        onCancel={close}
        onSubmit={async (values) => apply(await treatmentApi.updatePlan(dialog.plan.planId, { planName: values.planName.trim() }), 'Đã đổi tên')}
      >
        <Form.Item name="planName" label="Tên lộ trình" rules={PLAN_NAME_RULES}>
          <Input />
        </Form.Item>
      </EntityFormModal>

      <EntityFormModal
        open={dialog?.type === 'addStep'}
        title="Thêm bước"
        onCancel={close}
        onSubmit={async (values) => apply(await treatmentApi.addStep(dialog.plan.planId, toStepPayload(values)), 'Đã thêm bước')}
      >
        <StepFields />
      </EntityFormModal>

      <EntityFormModal
        open={dialog?.type === 'editStep'}
        title={`Sửa bước ${dialog?.step?.stepOrder ?? ''}`}
        initialValues={dialog?.step && toStepForm(dialog.step)}
        onCancel={close}
        onSubmit={async (values) => apply(await treatmentApi.updateStep(dialog.step.stepId, toStepPayload(values)), 'Đã sửa bước')}
      >
        <StepFields currentStep={dialog?.step} />
      </EntityFormModal>
    </Space>
  )
}
