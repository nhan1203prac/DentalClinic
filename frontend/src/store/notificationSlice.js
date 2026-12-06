import { createAsyncThunk, createSlice } from '@reduxjs/toolkit'
import { notificationApi } from '../api/notificationApi'
import { loggedOut } from './authSlice'

export const fetchNotifications = createAsyncThunk('notifications/fetch', () => notificationApi.list())

export const markNotificationRead = createAsyncThunk('notifications/markRead', async (id) => {
  await notificationApi.markRead(id)
  return id
})

export const markAllNotificationsRead = createAsyncThunk('notifications/markAllRead', () => notificationApi.markAllRead())

// status: 'idle' | 'loading' | 'succeeded' | 'failed'. Chỉ lần tải đầu mới hiện trạng thái loading
const initialState = { items: [], unreadCount: 0, status: 'idle', error: null }

const notificationSlice = createSlice({
  name: 'notifications',
  initialState,
  reducers: {},
  extraReducers: (builder) => {
    builder
      .addCase(loggedOut, () => initialState)
      .addCase(fetchNotifications.pending, (state) => {
        if (state.status === 'idle') {
          state.status = 'loading'
        }
      })
      .addCase(fetchNotifications.fulfilled, (state, action) => {
        state.status = 'succeeded'
        state.error = null
        state.items = action.payload.items
        state.unreadCount = action.payload.unreadCount
      })
      .addCase(fetchNotifications.rejected, (state, action) => {
        state.status = 'failed'
        state.error = action.error.message
      })
      // Cập nhật ngay trên màn hình, lần tải sau sẽ đồng bộ lại với máy chủ
      .addCase(markNotificationRead.fulfilled, (state, action) => {
        const item = state.items.find((n) => n.notificationId === action.payload)
        if (item && !item.read) {
          item.read = true
          state.unreadCount = Math.max(0, state.unreadCount - 1)
        }
      })
      .addCase(markAllNotificationsRead.fulfilled, (state) => {
        state.items.forEach((n) => {
          n.read = true
        })
        state.unreadCount = 0
      })
  },
})

export default notificationSlice.reducer
