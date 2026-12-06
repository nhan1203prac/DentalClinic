import { useState } from 'react'
import { Alert, Collapse, Skeleton } from 'antd'
import { recordApi } from '../../api/recordApi'
import { errorMessage } from '../../utils/formErrors'
import { RecordView } from '../record/RecordView'

// Hồ sơ và các lần khám trước của người đang khám; chỉ tải khi bác sĩ mở ra
export function PreviousVisits({ patientId }) {
  const [state, setState] = useState({ loaded: false, record: null, error: null })

  async function load() {
    if (state.loaded) {
      return
    }
    setState({ loaded: true, record: null, error: null })
    try {
      setState({ loaded: true, record: await recordApi.record(patientId), error: null })
    } catch (e) {
      setState({ loaded: false, record: null, error: errorMessage(e) })
    }
  }

  return (
    <Collapse
      onChange={(keys) => keys.length > 0 && load()}
      items={[
        {
          key: 'record',
          label: 'Hồ sơ và các lần khám trước',
          children: state.error ? (
            <Alert type="error" showIcon message={state.error} />
          ) : state.record ? (
            <RecordView record={state.record} showInfo={false} />
          ) : (
            <Skeleton active />
          ),
        },
      ]}
    />
  )
}
