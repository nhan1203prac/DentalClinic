import { useEffect } from 'react'
import { useDispatch } from 'react-redux'

const DEFAULT_INTERVAL_MS = 30000

// Tải ngay khi mở màn hình rồi tải lại định kỳ: quầy tiếp nhận và phòng khám cập nhật cho nhau
export function useAutoReload(thunk, intervalMs = DEFAULT_INTERVAL_MS) {
  const dispatch = useDispatch()
  useEffect(() => {
    dispatch(thunk())
    const timer = setInterval(() => dispatch(thunk()), intervalMs)
    return () => clearInterval(timer)
  }, [dispatch, thunk, intervalMs])
}
