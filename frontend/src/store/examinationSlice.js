import { examinationApi } from '../api/examinationApi'
import { createListSlice } from './listSlice'

// Danh sách tiếp nhận hôm nay (nhân viên)
const checkIns = createListSlice('checkIns', () => examinationApi.checkInList())
export const fetchCheckIns = checkIns.fetchList
export const checkInsReducer = checkIns.reducer

// Hàng chờ hôm nay (bác sĩ)
const queue = createListSlice('queue', () => examinationApi.queue())
export const fetchQueue = queue.fetchList
export const queueReducer = queue.reducer

// Lịch cần hủy do bác sĩ nghỉ (nhân viên)
const affected = createListSlice('affected', () => examinationApi.affectedAppointments())
export const fetchAffected = affected.fetchList
export const affectedReducer = affected.reducer
