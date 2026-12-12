// Thông tin công khai của phòng khám, ghi cứng ở frontend vì CSDL không có bảng cho phần này và ít khi đổi.
// Các mục đánh dấu "MẪU" là nội dung giả định, cần thay bằng số liệu thật của phòng khám.
// Trang chủ và trang "Thông tin phòng khám" cùng đọc từ đây.
export const CLINIC = {
  // MẪU
  name: 'Phòng khám Nha khoa',
  introduction:
    'Phòng khám nha khoa quy mô nhỏ, đặt lịch trực tuyến theo khung 30 phút. Mỗi bệnh nhân có một hồ sơ lưu kết quả khám, sơ đồ răng và lộ trình điều trị, nên lần khám sau bác sĩ xem lại được ngay những gì đã làm.',

  // MẪU
  address: '123 Đường Nguyễn Văn Linh, Quận Hải Châu, Đà Nẵng',
  directions: 'Gần ngã tư Nguyễn Văn Linh – Hàm Nghi. Phòng khám nằm tầng 1, có chỗ giữ xe máy phía trước.',
  mapUrl: '',

  // MẪU
  phone: '0236 3xx xxxx',
  hotline: '09xx xxx xxx',
  email: 'lienhe@nhakhoa.example',

  // Giờ nghỉ trưa 11:30 – 13:30 và khung 30 phút là quy ước của hệ thống (BR-12)
  hours: [
    { days: 'Thứ Hai đến Thứ Sáu', time: '08:00 – 17:00' },
    { days: 'Thứ Bảy', time: '08:00 – 12:00' },
    { days: 'Chủ nhật', time: 'Nghỉ' },
  ],
  lunchBreak: '11:30 – 13:30',
  hoursNote: 'Giờ làm việc từng bác sĩ có thể khác nhau, bạn xem khung giờ còn trống khi đặt lịch.',

  // MẪU
  services: [
    { title: 'Khám và lấy cao răng', text: 'Khám tổng quát, lấy cao răng, tư vấn chăm sóc răng miệng.' },
    { title: 'Trám răng, điều trị tủy', text: 'Điều trị sâu răng, viêm tủy, răng vỡ.' },
    { title: 'Nhổ răng, răng khôn', text: 'Nhổ răng thường và răng khôn mọc lệch.' },
    { title: 'Răng sứ, phục hình', text: 'Bọc răng sứ, cầu răng, hàm giả.' },
    { title: 'Niềng răng, Implant', text: 'Chỉnh nha và cấy ghép răng, điều trị theo lộ trình nhiều bước.' },
  ],

  // MẪU
  facilities: [
    'Phòng khám riêng cho từng bác sĩ, ghế nha khoa đời mới',
    'Máy chụp X-quang răng tại chỗ',
    'Dụng cụ được tiệt khuẩn theo quy trình, mỗi bệnh nhân dùng bộ riêng',
    'Khu chờ có điều hòa, wifi miễn phí',
  ],

  // Theo BR-20, BR-25, BR-26
  booking: [
    'Tạo tài khoản và đăng nhập, chọn người khám (bản thân hoặc người thân).',
    'Chọn ngày và bác sĩ, rồi chọn một khung 30 phút còn trống. Đặt được trong 14 ngày tới.',
    'Đến đúng giờ hẹn, nhân viên sẽ tiếp nhận và cấp số thứ tự.',
    'Cần đổi kế hoạch thì tự hủy lịch trên web trước giờ khám.',
  ],
  policies: [
    'Mỗi khung giờ chỉ có một lịch hẹn, hệ thống không cho đặt trùng.',
    'Bạn tự hủy được lịch chưa khám trước giờ hẹn. Khi bác sĩ nghỉ đột xuất, phòng khám sẽ hủy lịch và gửi thông báo cho bạn.',
    'Ca điều trị nhiều lần được lập lộ trình theo từng bước, hệ thống nhắc bạn đặt lịch tái khám khi đến hẹn.',
    'Thông tin cá nhân và hồ sơ khám chỉ bạn, nhân viên và bác sĩ của phòng khám xem được.',
  ],
}

// Dòng giờ làm việc ngắn dùng ở trang chủ
export const hoursSummary = () =>
  `${CLINIC.hours.filter((h) => h.time !== 'Nghỉ').map((h) => `${h.days}: ${h.time}`).join('; ')}. Nghỉ trưa ${CLINIC.lunchBreak}.`
