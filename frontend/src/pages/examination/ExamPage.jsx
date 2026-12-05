import { useEffect, useState } from 'react'
import { Button, Result, Skeleton } from 'antd'
import { useNavigate, useParams } from 'react-router-dom'
import { examinationApi } from '../../api/examinationApi'
import { errorMessage } from '../../utils/formErrors'
import { ExamEditor } from './ExamEditor'

// Màn khám của bác sĩ (BR-33, BR-34). Tải hồ sơ rồi mới dựng form để giá trị ban đầu luôn đúng
export function ExamPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [state, setState] = useState({ id: null, exam: null, error: null })

  useEffect(() => {
    let cancelled = false
    examinationApi
      .exam(id)
      .then((exam) => !cancelled && setState({ id, exam, error: null }))
      .catch((e) => !cancelled && setState({ id, exam: null, error: errorMessage(e) }))
    return () => {
      cancelled = true
    }
  }, [id])

  if (state.id !== id) {
    return <Skeleton active />
  }
  if (state.error) {
    return (
      <Result
        status="warning"
        title={state.error}
        extra={<Button type="primary" onClick={() => navigate('/app/hang-cho')}>Về hàng chờ</Button>}
      />
    )
  }
  return <ExamEditor key={id} initialExam={state.exam} />
}
