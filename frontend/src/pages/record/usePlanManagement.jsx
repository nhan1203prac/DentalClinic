import { useState } from 'react'
import { message } from 'antd'
import { treatmentApi } from '../../api/treatmentApi'
import { AffectedAppointmentsModal } from '../../components/AffectedAppointmentsModal'
import { errorMessage } from '../../utils/formErrors'

// Dừng lộ trình, hủy và khôi phục bước (BR-46) cho nhân viên và bác sĩ.
// onChanged(plan) nhận lộ trình sau thay đổi; lịch hẹn bị ảnh hưởng hiện trong hộp cảnh báo (holder, đặt vào giao diện)
export function usePlanManagement(onChanged) {
  const [affected, setAffected] = useState(null)
  const [busy, setBusy] = useState(false)

  async function run(call, successText) {
    setBusy(true)
    try {
      const change = await call()
      onChanged(change.plan)
      message.success(successText)
      if (change.affectedAppointments.length > 0) {
        setAffected(change.affectedAppointments)
      }
    } catch (e) {
      message.error(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  return {
    busy,
    onStop: (plan) => run(() => treatmentApi.stopPlan(plan.planId), 'Đã dừng lộ trình'),
    onCancelStep: (step) => run(() => treatmentApi.changeStep(step.stepId, 'huy'), 'Đã hủy bước'),
    onRestoreStep: (step) => run(() => treatmentApi.changeStep(step.stepId, 'chua_thuc_hien'), 'Đã khôi phục bước'),
    holder: <AffectedAppointmentsModal affected={affected} onClose={() => setAffected(null)} />,
  }
}
