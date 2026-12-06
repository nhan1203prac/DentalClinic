import { useEffect, useState } from 'react'
import { Alert, Empty, Select, Skeleton, Space, Typography } from 'antd'
import { useDispatch, useSelector } from 'react-redux'
import { Link, useNavigate } from 'react-router-dom'
import { recordApi } from '../../api/recordApi'
import { fetchMyPatients, fetchReExamSteps } from '../../store/bookingSlice'
import { errorMessage } from '../../utils/formErrors'
import { RecordView } from './RecordView'

// Hồ sơ khám bệnh của các người khám thuộc tài khoản bệnh nhân
export function PatientRecordPage() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const { items: patients, status, error: patientsError } = useSelector((state) => state.myPatients)
  const reExamSteps = useSelector((state) => state.reExamSteps.items)
  const [chosenId, setChosenId] = useState(null)
  const [state, setState] = useState({ id: null, record: null, error: null })
  const patientId = chosenId ?? patients[0]?.patientId

  useEffect(() => {
    dispatch(fetchMyPatients())
    dispatch(fetchReExamSteps())
  }, [dispatch])

  useEffect(() => {
    if (!patientId) {
      return undefined
    }
    let cancelled = false
    recordApi
      .record(patientId)
      .then((record) => !cancelled && setState({ id: patientId, record, error: null }))
      .catch((e) => !cancelled && setState({ id: patientId, record: null, error: errorMessage(e) }))
    return () => {
      cancelled = true
    }
  }, [patientId])

  const loading = status === 'idle' || status === 'loading' || (patientId && state.id !== patientId)

  return (
    <>
      <Typography.Title level={2}>Hồ sơ khám bệnh</Typography.Title>
      {patientsError && <Alert type="error" showIcon message={patientsError} style={{ marginBottom: 16 }} />}
      {status === 'succeeded' && patients.length === 0 && (
        <Empty description={<>Bạn chưa có người khám nào. <Link to="/app/dat-lich">Đặt lịch khám</Link> để tạo hồ sơ.</>} />
      )}
      {patients.length > 0 && (
        <Space style={{ marginBottom: 16 }} wrap>
          <Typography.Text>Người khám:</Typography.Text>
          <Select
            style={{ minWidth: 240 }}
            value={patientId}
            onChange={setChosenId}
            options={patients.map((p) => ({ value: p.patientId, label: p.fullName }))}
          />
        </Space>
      )}
      {patientId && loading && <Skeleton active />}
      {patientId && !loading && state.error && <Alert type="error" showIcon message={state.error} />}
      {patientId && !loading && state.record && (
        <RecordView
          record={state.record}
          bookableStepIds={reExamSteps.map((s) => s.stepId)}
          onBook={(stepId) => navigate(`/app/dat-lich?buoc=${stepId}`)}
        />
      )}
    </>
  )
}
