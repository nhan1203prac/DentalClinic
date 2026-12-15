import { useState } from 'react'
import { Modal, message } from 'antd'
import { treatmentApi } from '../../api/treatmentApi'
import { ConfirmCancelModal } from '../../components/ConfirmCancelModal'
import { errorMessage } from '../../utils/formErrors'

// Dừng lộ trình, hủy và khôi phục bước (BR-46) cho nhân viên và bác sĩ. Chỉ hỏi một lần: có lịch hẹn bị
// ảnh hưởng thì hiện danh sách (holder, đặt vào giao diện), không thì hỏi ngắn. onChanged(plan) nhận lộ trình mới
export function usePlanManagement(onChanged) {
  const [pending, setPending] = useState(null)
  const [busy, setBusy] = useState(false)

  // Trả true khi đã lưu
  async function apply(call, options, successText) {
    setBusy(true)
    try {
      const change = await call(options)
      onChanged(change.plan)
      const cancelled = options?.cancelAffected ? change.affectedAppointments.length : 0
      message.success(cancelled ? `${successText}, đã hủy ${cancelled} lịch và gửi thông báo` : successText)
      return true
    } catch (e) {
      message.error(errorMessage(e))
      return false
    } finally {
      setBusy(false)
    }
  }

  // Xem trước để biết có lịch nào bị hủy theo, chưa lưu gì
  async function ask(call, { action, question, description, successText }) {
    setBusy(true)
    let affected
    try {
      affected = (await call({ dryRun: true })).affectedAppointments
    } catch (e) {
      message.error(errorMessage(e))
      return
    } finally {
      setBusy(false)
    }
    if (affected.length > 0) {
      setPending({ call, action, successText, affected })
      return
    }
    Modal.confirm({
      title: question,
      content: description,
      okText: action,
      cancelText: 'Không',
      okButtonProps: { danger: true },
      onOk: () => apply(call, undefined, successText),
    })
  }

  async function confirm(note) {
    if (await apply(pending.call, { cancelAffected: true, message: note }, pending.successText)) {
      setPending(null)
    }
  }

  return {
    busy,
    onStop: (plan) =>
      ask((options) => treatmentApi.stopPlan(plan.planId, options), {
        action: 'Dừng lộ trình',
        question: 'Dừng lộ trình?',
        description: 'Hủy mọi bước còn chờ.',
        successText: 'Đã dừng lộ trình',
      }),
    onCancelStep: (step) =>
      ask((options) => treatmentApi.changeStep(step.stepId, 'huy', options), {
        action: 'Hủy bước',
        question: `Hủy bước ${step.stepOrder}?`,
        description: step.content,
        successText: 'Đã hủy bước',
      }),
    onRestoreStep: (step) => apply((options) => treatmentApi.changeStep(step.stepId, 'chua_thuc_hien', options), undefined, 'Đã khôi phục bước'),
    holder: pending && (
      <ConfirmCancelModal affected={pending.affected} action={pending.action} onBack={() => setPending(null)} onConfirm={confirm} />
    ),
  }
}
