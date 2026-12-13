import { Navigate, Route, Routes } from 'react-router-dom'
import { GuestOnly, ProtectedRoute } from './auth/ProtectedRoute'
import { useAuth } from './auth/useAuth'
import { APP_MENU, menuForRole } from './layouts/appMenu'
import { AppLayout } from './layouts/AppLayout'
import { DoctorAdminPage } from './pages/admin/DoctorAdminPage'
import { ServiceAdminPage } from './pages/admin/ServiceAdminPage'
import { StaffPage } from './pages/admin/StaffPage'
import { WeekSchedulePage } from './pages/admin/WeekSchedulePage'
import { MyAppointmentsPage } from './pages/booking/MyAppointmentsPage'
import { BookingPage } from './pages/booking/BookingPage'
import { ExamPage } from './pages/examination/ExamPage'
import { CheckInPage } from './pages/examination/CheckInPage'
import { QueuePage } from './pages/examination/QueuePage'
import { StaffCancelPage } from './pages/examination/StaffCancelPage'
import { PublicLayout } from './layouts/PublicLayout'
import { ForgotPasswordPage } from './pages/auth/ForgotPasswordPage'
import { LoginPage } from './pages/auth/LoginPage'
import { ResetPasswordPage } from './pages/auth/ResetPasswordPage'
import { RegisterPage } from './pages/auth/RegisterPage'
import { ComingSoonPage } from './pages/common/ComingSoonPage'
import { NotFoundPage } from './pages/common/NotFoundPage'
import { MySchedulePage } from './pages/schedule/MySchedulePage'
import { NotificationPage } from './pages/notification/NotificationPage'
import { PatientSearchPage } from './pages/patient/PatientSearchPage'
import { ProfilePage } from './pages/account/ProfilePage'
import { StaffBookingPage } from './pages/booking/StaffBookingPage'
import { StatisticsPage } from './pages/statistics/StatisticsPage'
import { DocumentPage } from './pages/assistant/DocumentPage'
import { PatientRecordPage } from './pages/record/PatientRecordPage'
import { ClinicPage } from './pages/public/ClinicPage'
import { DoctorDetailPage } from './pages/public/DoctorDetailPage'
import { DoctorListPage } from './pages/public/DoctorListPage'
import { HomePage } from './pages/public/HomePage'
import { ServicePricePage } from './pages/public/ServicePricePage'

// Màn hình đã làm; đường dẫn chưa có ở đây hiện trang "Sắp ra mắt"
const APP_PAGES = {
  '/app/nhan-vien': StaffPage,
  '/app/bac-si': DoctorAdminPage,
  '/app/dich-vu': ServiceAdminPage,
  '/app/lich-tuan': WeekSchedulePage,
  '/app/lich-lam-viec': MySchedulePage,
  '/app/dat-lich': BookingPage,
  '/app/lich-kham': MyAppointmentsPage,
  '/app/ho-so': PatientRecordPage,
  '/app/thong-bao': NotificationPage,
  '/app/benh-nhan': PatientSearchPage,
  '/app/tiep-nhan': CheckInPage,
  '/app/hang-cho': QueuePage,
  '/app/huy-lich': StaffCancelPage,
  '/app/tai-lieu': DocumentPage,
  '/app/tai-khoan': ProfilePage,
  '/app/dat-ho': StaffBookingPage,
  '/app/thong-ke': StatisticsPage,
}

// Vào /app thì chuyển tới màn hình đầu tiên trong menu của vai trò
function AppHome() {
  const { user } = useAuth()
  const [first] = menuForRole(user.role)
  return <Navigate to={first.path} replace />
}

export default function App() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route index element={<HomePage />} />
        <Route path="bac-si" element={<DoctorListPage />} />
        <Route path="bac-si/:id" element={<DoctorDetailPage />} />
        <Route path="dich-vu" element={<ServicePricePage />} />
        <Route path="phong-kham" element={<ClinicPage />} />
        <Route path="dang-nhap" element={<GuestOnly><LoginPage /></GuestOnly>} />
        <Route path="dang-ky" element={<GuestOnly><RegisterPage /></GuestOnly>} />
        <Route path="quen-mat-khau" element={<GuestOnly><ForgotPasswordPage /></GuestOnly>} />
        {/* Không chặn người đang đăng nhập: link trong email phải mở được */}
        <Route path="dat-lai-mat-khau" element={<ResetPasswordPage />} />
      </Route>

      <Route path="app" element={<ProtectedRoute><AppLayout /></ProtectedRoute>}>
        <Route index element={<AppHome />} />
        {APP_MENU.map((item) => {
          const Page = APP_PAGES[item.path]
          return (
            <Route
              key={item.path}
              path={item.path.replace('/app/', '')}
              element={<ProtectedRoute roles={item.roles}>{Page ? <Page /> : <ComingSoonPage title={item.label} />}</ProtectedRoute>}
            />
          )
        })}
        {/* Mở từ hàng chờ, không có trong menu */}
        <Route path="kham/:id" element={<ProtectedRoute roles={['bac_si']}><ExamPage /></ProtectedRoute>} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
