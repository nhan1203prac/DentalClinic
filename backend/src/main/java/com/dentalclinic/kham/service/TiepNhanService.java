package com.dentalclinic.kham.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.datlich.entity.ChiTietLichHen;
import com.dentalclinic.datlich.entity.LichHen;
import com.dentalclinic.datlich.entity.TrangThaiLichHen;
import com.dentalclinic.datlich.repository.ChiTietLichHenRepository;
import com.dentalclinic.datlich.repository.LichHenRepository;
import com.dentalclinic.kham.dto.TiepNhanDto;
import com.dentalclinic.kham.entity.HoSoKham;
import com.dentalclinic.kham.repository.HoSoKhamRepository;
import com.dentalclinic.lichlamviec.entity.LichLamViec;
import com.dentalclinic.lichlamviec.repository.LichLamViecRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.taikhoan.entity.NhanVien;
import com.dentalclinic.taikhoan.repository.NhanVienRepository;

// Tiếp nhận bệnh nhân đến khám (BR-30)
@Service
@RequiredArgsConstructor
public class TiepNhanService {
    private final LichHenRepository lichHenRepository;
    private final ChiTietLichHenRepository chiTietLichHenRepository;
    private final HoSoKhamRepository hoSoKhamRepository;
    private final LichLamViecRepository lichLamViecRepository;
    private final NhanVienRepository nhanVienRepository;
    private final Clock clock;

    // Lịch hẹn của một ngày (mặc định hôm nay), bỏ lịch đã hủy
    @Transactional(readOnly = true)
    public List<TiepNhanDto> list(LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now(clock);
        List<LichHen> appointments = lichHenRepository.findByDate(day, TrangThaiLichHen.da_huy);
        if (appointments.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = appointments.stream().map(LichHen::getMaLichHen).toList();
        Map<Integer, List<String>> services = servicesOf(ids);
        Map<Integer, HoSoKham> records = hoSoKhamRepository.findByLichHen_MaLichHenIn(ids).stream()
                .collect(Collectors.toMap(r -> r.getLichHen().getMaLichHen(), Function.identity()));
        return appointments.stream()
                .map(a -> toDto(a, services.getOrDefault(a.getMaLichHen(), List.of()), records.get(a.getMaLichHen())))
                .toList();
    }

    // BR-30: tạo hồ sơ khám, cấp số thứ tự, chuyển lịch sang da_den.
    // READ_COMMITTED để sau khi lấy được khóa, các câu đọc tiếp theo thấy hồ sơ người trước vừa commit.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TiepNhanDto checkIn(Integer appointmentId, UserPrincipal user) {
        NhanVien staff = nhanVienRepository.findByTaiKhoan_MaTaiKhoan(user.getMaTaiKhoan())
                .orElseThrow(() -> new AppException(ResponseCode.STAFF_NOT_FOUND));
        // Khóa buổi làm việc trước khi đọc lịch hẹn: hai người tiếp nhận cùng lúc sẽ chạy lần lượt
        LichLamViec schedule = lichLamViecRepository.lockByAppointment(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        LichHen appointment = lichHenRepository.findDetailById(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        if (appointment.getTrangThai() != TrangThaiLichHen.da_dat
                || !schedule.getNgay().isEqual(LocalDate.now(clock))) {
            throw new AppException(ResponseCode.APPOINTMENT_NOT_CHECKABLE);
        }

        HoSoKham record = new HoSoKham();
        record.setLichHen(appointment);
        record.setNhanVien(staff);
        record.setSoThuTu((int) hoSoKhamRepository.countByLichHen_LichLamViec_MaLich(schedule.getMaLich()) + 1);
        hoSoKhamRepository.save(record);
        appointment.setTrangThai(TrangThaiLichHen.da_den);

        return toDto(appointment, servicesOf(List.of(appointmentId)).getOrDefault(appointmentId, List.of()), record);
    }

    private Map<Integer, List<String>> servicesOf(List<Integer> appointmentIds) {
        Map<Integer, List<String>> services = new HashMap<>();
        for (ChiTietLichHen detail : chiTietLichHenRepository.findWithServiceByAppointments(appointmentIds)) {
            services.computeIfAbsent(detail.getLichHen().getMaLichHen(), id -> new ArrayList<>())
                    .add(detail.getDichVu().getTenDichVu());
        }
        return services;
    }

    private static TiepNhanDto toDto(LichHen a, List<String> services, HoSoKham record) {
        return new TiepNhanDto(a.getMaLichHen(), a.getLichLamViec().getNgay(), a.getGioHen(), a.getTrangThai().name(),
                a.getBenhNhan().getMaBenhNhan(), a.getBenhNhan().getHoTen(), a.getBenhNhan().getNgaySinh(),
                a.getBenhNhan().getTaiKhoan().getSoDienThoai(), a.getLichLamViec().getBacSi().getMaBacSi(),
                a.getLichLamViec().getBacSi().getHoTen(), a.getLyDoKham(), services,
                record != null ? record.getMaHoSoKham() : null, record != null ? record.getSoThuTu() : null);
    }
}
