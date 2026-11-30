import { useEffect } from 'react'
import { useDispatch } from 'react-redux'

const INTERVAL_MS = 30000

// Tải ngay khi mở màn hình rồi tải lại định kỳ: quầy tiếp nhận và phòng khám cập nhật cho nhau
export function useAutoReload(thunk) {
  const dispatch = useDispatch()
  useEffect(() => {
    dispatch(thunk())
    const timer = setInterval(() => dispatch(thunk()), INTERVAL_MS)
    return () => clearInterval(timer)
  }, [dispatch, thunk])
}
