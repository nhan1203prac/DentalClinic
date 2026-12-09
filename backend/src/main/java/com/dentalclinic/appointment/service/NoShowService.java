package com.dentalclinic.appointment.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;

@Service
@RequiredArgsConstructor
public class NoShowService {
    private final AppointmentRepository appointmentRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;

    // BR-32: lịch còn da_dat đến hết ngày until chuyển vang_mat, gồm cả ngày job bị lỡ.
    // Giữ nguyên vì người khám không có lỗi, để nhân viên hủy và báo: lịch của buổi bác sĩ nghỉ chưa hủy,
    // lịch gắn với bước đã hủy hoặc lộ trình đã dừng (BR-46).
    // Đổi qua entity (không update hàng loạt) để ngay_cap_nhat được ghi.
    @Transactional
    public int markNoShows(LocalDate until) {
        List<Appointment> missed = appointmentRepository
                .findByStatusAndWorkSchedule_WorkDateLessThanEqualAndWorkSchedule_Status(
                        AppointmentStatus.da_dat, until, ScheduleStatus.lam_viec);
        Set<Integer> held = missed.isEmpty() ? Set.of() : heldByPlan(missed);
        List<Appointment> toMark = missed.stream().filter(a -> !held.contains(a.getAppointmentId())).toList();
        toMark.forEach(a -> a.setStatus(AppointmentStatus.vang_mat));
        return toMark.size();
    }

    private Set<Integer> heldByPlan(List<Appointment> appointments) {
        return appointmentDetailRepository
                .findWithStepByAppointments(appointments.stream().map(Appointment::getAppointmentId).toList()).stream()
                .filter(d -> d.getStep().getStatus() == StepStatus.huy
                        || d.getStep().getTreatmentPlan().getStatus() == PlanStatus.tam_dung)
                .map(d -> d.getAppointment().getAppointmentId())
                .collect(Collectors.toSet());
    }
}
