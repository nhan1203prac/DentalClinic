package com.dentalclinic.appointment.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.appointment.dto.AppointmentDto;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.security.UserPrincipal;

// Lịch khám của bệnh nhân: xem và tự hủy (BR-26)
@Service
@RequiredArgsConstructor
public class PatientAppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final Clock clock;

    // Lịch của mọi người khám thuộc tài khoản, mới nhất trước
    @Transactional(readOnly = true)
    public List<AppointmentDto> myAppointments(UserPrincipal user) {
        List<Appointment> appointments = appointmentRepository.findByAccount(user.getAccountId());
        if (appointments.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<String>> services = new HashMap<>();
        for (AppointmentDetail detail : appointmentDetailRepository.findWithServiceByAppointments(
                appointments.stream().map(Appointment::getAppointmentId).toList())) {
            services.computeIfAbsent(detail.getAppointment().getAppointmentId(), id -> new java.util.ArrayList<>())
                    .add(detail.getDentalService().getServiceName());
        }
        return appointments.stream()
                .map(a -> AppointmentDto.from(a, services.getOrDefault(a.getAppointmentId(), List.of()), canCancel(a)))
                .toList();
    }

    // BR-26: chỉ hủy lịch của chính mình, đang da_dat, trước giờ khám. Giữ nguyên dòng, chỉ đổi trạng thái
    // (cột sinh con_hieu_luc về NULL nên khung được giải phóng, BR-21).
    @Transactional
    public AppointmentDto cancel(Integer appointmentId, UserPrincipal user) {
        // Lịch của người khác cũng báo "không tìm thấy" để không lộ lịch nào tồn tại
        Appointment appointment = appointmentRepository.findDetailById(appointmentId)
                .filter(a -> a.getPatient().getAccount().getAccountId().equals(user.getAccountId()))
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        if (!canCancel(appointment)) {
            throw new AppException(ResponseCode.APPOINTMENT_NOT_CANCELLABLE);
        }
        appointment.setStatus(AppointmentStatus.da_huy);
        List<String> services = appointmentDetailRepository.findWithServiceByAppointments(List.of(appointmentId)).stream()
                .map(d -> d.getDentalService().getServiceName()).toList();
        return AppointmentDto.from(appointment, services, false);
    }

    // Cần appointment đã nạp sẵn buổi làm việc
    public boolean canCancel(Appointment appointment) {
        LocalDateTime start = LocalDateTime.of(appointment.getWorkSchedule().getWorkDate(), appointment.getAppointmentTime());
        return appointment.getStatus() == AppointmentStatus.da_dat && start.isAfter(LocalDateTime.now(clock));
    }
}
