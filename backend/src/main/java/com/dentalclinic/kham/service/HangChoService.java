package com.dentalclinic.kham.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.datlich.entity.ChiTietLichHen;
import com.dentalclinic.datlich.entity.LichHen;
import com.dentalclinic.datlich.entity.TrangThaiLichHen;
import com.dentalclinic.datlich.repository.ChiTietLichHenRepository;
import com.dentalclinic.datlich.repository.LichHenRepository;
import com.dentalclinic.kham.dto.HangChoDto;
import com.dentalclinic.kham.entity.HoSoKham;
import com.dentalclinic.kham.repository.HoSoKhamRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.taikhoan.entity.BacSi;
import com.dentalclinic.taikhoan.repository.BacSiRepository;

// Hàng chờ của bác sĩ và vòng đời lượt khám (BR-31)
@Service
@RequiredArgsConstructor
public class HangChoService {
    // Hàng chờ gồm lượt đang đợi, đang khám và đã xong; chưa tiếp nhận thì chưa vào hàng
    private static final List<TrangThaiLichHen> QUEUE_STATUSES =
            List.of(TrangThaiLichHen.da_den, TrangThaiLichHen.dang_kham, TrangThaiLichHen.hoan_thanh);

    // BR-31: bác sĩ chỉ được đi tiếp một bước: da_den -> dang_kham -> hoan_thanh
    private static final Map<TrangThaiLichHen, TrangThaiLichHen> DOCTOR_TRANSITIONS = Map.of(
            TrangThaiLichHen.da_den, TrangThaiLichHen.dang_kham,
            TrangThaiLichHen.dang_kham, TrangThaiLichHen.hoan_thanh);

    private final HoSoKhamRepository hoSoKhamRepository;
    private final LichHenRepository lichHenRepository;
    private final ChiTietLichHenRepository chiTietLichHenRepository;
    private final BacSiRepository bacSiRepository;
    private final Clock clock;

    // Hàng chờ của bác sĩ đang đăng nhập (mặc định hôm nay)
    @Transactional(readOnly = true)
    public List<HangChoDto> myQueue(LocalDate date, UserPrincipal user) {
        BacSi doctor = bacSiRepository.findByTaiKhoan_MaTaiKhoan(user.getMaTaiKhoan())
                .orElseThrow(() -> new AppException(ResponseCode.DOCTOR_NOT_FOUND));
        List<HoSoKham> records = hoSoKhamRepository.findQueue(doctor.getMaBacSi(),
                date != null ? date : LocalDate.now(clock), QUEUE_STATUSES);
        if (records.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<String>> services = servicesOf(
                records.stream().map(r -> r.getLichHen().getMaLichHen()).toList());
        return records.stream()
                .map(r -> toDto(r, services.getOrDefault(r.getLichHen().getMaLichHen(), List.of())))
                .toList();
    }

    @Transactional
    public HangChoDto changeStatus(Integer appointmentId, TrangThaiLichHen next, UserPrincipal user) {
        // Lượt khám của bác sĩ khác cũng báo "không tìm thấy" để không lộ lịch nào tồn tại
        LichHen appointment = lichHenRepository.findDetailById(appointmentId)
                .filter(a -> a.getLichLamViec().getBacSi().getTaiKhoan().getMaTaiKhoan()
                        .equals(user.getMaTaiKhoan()))
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        if (DOCTOR_TRANSITIONS.get(appointment.getTrangThai()) != next) {
            throw new AppException(ResponseCode.INVALID_STATUS_TRANSITION);
        }
        // Lượt đã tiếp nhận luôn có hồ sơ khám (BR-30)
        HoSoKham record = hoSoKhamRepository.findByLichHen_MaLichHen(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.INVALID_STATUS_TRANSITION,
                        "Lượt khám chưa được tiếp nhận"));
        appointment.setTrangThai(next);
        return toDto(record, servicesOf(List.of(appointmentId)).getOrDefault(appointmentId, List.of()));
    }

    private Map<Integer, List<String>> servicesOf(List<Integer> appointmentIds) {
        Map<Integer, List<String>> services = new HashMap<>();
        for (ChiTietLichHen detail : chiTietLichHenRepository.findWithServiceByAppointments(appointmentIds)) {
            services.computeIfAbsent(detail.getLichHen().getMaLichHen(), id -> new ArrayList<>())
                    .add(detail.getDichVu().getTenDichVu());
        }
        return services;
    }

    private static HangChoDto toDto(HoSoKham record, List<String> services) {
        LichHen a = record.getLichHen();
        return new HangChoDto(a.getMaLichHen(), record.getMaHoSoKham(), record.getSoThuTu(),
                a.getLichLamViec().getNgay(), a.getGioHen(), a.getTrangThai().name(),
                a.getBenhNhan().getMaBenhNhan(), a.getBenhNhan().getHoTen(), a.getBenhNhan().getNgaySinh(),
                a.getBenhNhan().getGioiTinh(), a.getLyDoKham(), services);
    }
}
