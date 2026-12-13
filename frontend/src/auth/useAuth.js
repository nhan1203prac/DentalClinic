import { useDispatch, useSelector } from 'react-redux'
import { login, logout, selectInitializing, selectUser, updateAvatar, updateProfile } from '../store/authSlice'

// Trả { user, initializing, login(body), logout(), updateProfile(body) }; login/logout trả Promise, lỗi là ApiError
export function useAuth() {
  const dispatch = useDispatch()
  const user = useSelector(selectUser)
  const initializing = useSelector(selectInitializing)
  return {
    user,
    initializing,
    login: (body) => dispatch(login(body)),
    logout: () => dispatch(logout()),
    updateProfile: (body) => dispatch(updateProfile(body)),
    updateAvatar: (avatarUrl) => dispatch(updateAvatar(avatarUrl)),
  }
}
