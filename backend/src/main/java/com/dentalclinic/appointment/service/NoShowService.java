package com.dentalclinic.appointment.service;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.schedule.entity.ScheduleStatus;

@Service
@RequiredArgsConstructor
public class NoShowService {
    private final AppointmentRepository appointmentRepository;

    // BR-32: lịch còn da_dat đến hết ngày until chuyển vang_mat, gồm cả ngày job bị lỡ.
    // Buổi bác sĩ nghỉ mà chưa hủy thì giữ nguyên vì người khám không có lỗi.
    // Đổi qua entity (không update hàng loạt) để ngay_cap_nhat được ghi.
    @Transactional
    public int markNoShows(LocalDate until) {
        List<Appointment> missed = appointmentRepository
                .findByStatusAndWorkSchedule_WorkDateLessThanEqualAndWorkSchedule_Status(
                        AppointmentStatus.da_dat, until, ScheduleStatus.lam_viec);
        missed.forEach(a -> a.setStatus(AppointmentStatus.vang_mat));
        return missed.size();
    }
}
