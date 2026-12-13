import { request } from './client'

export const authApi = {
  login: (body) => request({ method: 'POST', url: '/auth/login', data: body }),
  register: (body) => request({ method: 'POST', url: '/auth/register', data: body }),
  // Quên mật khẩu: gửi link qua email rồi đặt mật khẩu mới bằng token trong link
  forgotPassword: (email) => request({ method: 'POST', url: '/auth/quen-mat-khau', data: { email } }),
  resetPassword: (body) => request({ method: 'POST', url: '/auth/dat-lai-mat-khau', data: body }),
  logout: () => request({ method: 'POST', url: '/auth/logout' }),
  me: () => request({ method: 'GET', url: '/auth/me' }),
  // Tự cập nhật số điện thoại, email (BR-02) và đổi mật khẩu
  updateProfile: (body) => request({ method: 'PUT', url: '/me', data: body }),
  updateAvatar: (avatarUrl) => request({ method: 'PUT', url: '/me/anh-dai-dien', data: { avatarUrl } }),
  changePassword: (body) => request({ method: 'PUT', url: '/me/mat-khau', data: body }),
}
