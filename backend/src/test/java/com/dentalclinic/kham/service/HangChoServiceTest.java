package com.dentalclinic.kham.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.dentalclinic.benhnhan.entity.BenhNhan;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.datlich.entity.LichHen;
import com.dentalclinic.datlich.entity.TrangThaiLichHen;
import com.dentalclinic.datlich.repository.ChiTietLichHenRepository;
import com.dentalclinic.datlich.repository.LichHenRepository;
import com.dentalclinic.kham.entity.HoSoKham;
import com.dentalclinic.kham.repository.HoSoKhamRepository;
import com.dentalclinic.lichlamviec.entity.LichLamViec;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.taikhoan.entity.BacSi;
import com.dentalclinic.taikhoan.entity.TaiKhoan;
import com.dentalclinic.taikhoan.repository.BacSiRepository;

// BR-31: vòng đời lượt khám do bác sĩ chuyển
class HangChoServiceTest {
    private static final UserPrincipal DOCTOR = new UserPrincipal(3, "bs", "bac_si", true);

    private HoSoKhamRepository hoSoKhamRepository;
    private LichHenRepository lichHenRepository;
    private HangChoService service;

    @BeforeEach
    void setUp() {
        hoSoKhamRepository = mock(HoSoKhamRepository.class);
        lichHenRepository = mock(LichHenRepository.class);
        service = new HangChoService(hoSoKhamRepository, lichHenRepository, mock(ChiTietLichHenRepository.class),
                mock(BacSiRepository.class), Clock.systemUTC());
    }

    private LichHen appointment(TrangThaiLichHen status, int doctorAccountId) {
        TaiKhoan account = new TaiKhoan();
        account.setMaTaiKhoan(doctorAccountId);
        BacSi doctor = new BacSi();
        doctor.setTaiKhoan(account);
        LichLamViec schedule = new LichLamViec();
        schedule.setBacSi(doctor);
        schedule.setNgay(LocalDate.of(2026, 11, 29));
        LichHen appointment = new LichHen();
        appointment.setMaLichHen(1);
        appointment.setBenhNhan(new BenhNhan());
        appointment.setLichLamViec(schedule);
        appointment.setGioHen(LocalTime.of(9, 0));
        appointment.setTrangThai(status);
        HoSoKham record = new HoSoKham();
        record.setLichHen(appointment);
        record.setSoThuTu(1);
        when(lichHenRepository.findDetailById(1)).thenReturn(Optional.of(appointment));
        when(hoSoKhamRepository.findByLichHen_MaLichHen(1)).thenReturn(Optional.of(record));
        return appointment;
    }

    private ResponseCode codeOf(TrangThaiLichHen next) {
        return assertThrows(AppException.class, () -> service.changeStatus(1, next, DOCTOR)).getResponseCode();
    }

    @Test
    void startsThenCompletesAnExam() {
        LichHen appointment = appointment(TrangThaiLichHen.da_den, 3);

        assertEquals("dang_kham", service.changeStatus(1, TrangThaiLichHen.dang_kham, DOCTOR).getTrangThai());
        assertEquals("hoan_thanh", service.changeStatus(1, TrangThaiLichHen.hoan_thanh, DOCTOR).getTrangThai());
        assertEquals(TrangThaiLichHen.hoan_thanh, appointment.getTrangThai());
    }

    @Test
    void rejectsEveryOtherTransition() {
        for (TrangThaiLichHen from : TrangThaiLichHen.values()) {
            for (TrangThaiLichHen to : TrangThaiLichHen.values()) {
                boolean allowed = (from == TrangThaiLichHen.da_den && to == TrangThaiLichHen.dang_kham)
                        || (from == TrangThaiLichHen.dang_kham && to == TrangThaiLichHen.hoan_thanh);
                if (!allowed) {
                    LichHen appointment = appointment(from, 3);
                    assertEquals(ResponseCode.INVALID_STATUS_TRANSITION, codeOf(to), from + " -> " + to);
                    assertEquals(from, appointment.getTrangThai());
                }
            }
        }
    }

    @Test
    void hidesAppointmentOfAnotherDoctor() {
        LichHen appointment = appointment(TrangThaiLichHen.da_den, 999);

        assertEquals(ResponseCode.APPOINTMENT_NOT_FOUND, codeOf(TrangThaiLichHen.dang_kham));
        assertEquals(TrangThaiLichHen.da_den, appointment.getTrangThai());
    }

    @Test
    void rejectsAppointmentWithoutExamRecord() {
        LichHen appointment = appointment(TrangThaiLichHen.da_den, 3);
        when(hoSoKhamRepository.findByLichHen_MaLichHen(1)).thenReturn(Optional.empty());

        assertEquals(ResponseCode.INVALID_STATUS_TRANSITION, codeOf(TrangThaiLichHen.dang_kham));
        assertEquals(TrangThaiLichHen.da_den, appointment.getTrangThai());
    }
}
