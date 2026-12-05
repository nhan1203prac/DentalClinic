package com.dentalclinic.examination.service;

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
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.examination.dto.CheckInDto;
import com.dentalclinic.examination.entity.ExamRecord;
import com.dentalclinic.examination.repository.ExamRecordRepository;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.account.entity.Staff;
import com.dentalclinic.account.repository.StaffRepository;

// Tiếp nhận bệnh nhân đến khám (BR-30)
@Service
@RequiredArgsConstructor
public class CheckInService {
    private final AppointmentRepository appointmentRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final ExamRecordRepository examRecordRepository;
    private final WorkScheduleRepository workScheduleRepository;
    private final StaffRepository staffRepository;
    private final Clock clock;

    // Lịch hẹn của một ngày (mặc định hôm nay), bỏ lịch đã hủy
    @Transactional(readOnly = true)
    public List<CheckInDto> list(LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now(clock);
        List<Appointment> appointments = appointmentRepository.findByDate(day, AppointmentStatus.da_huy);
        if (appointments.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = appointments.stream().map(Appointment::getAppointmentId).toList();
        Map<Integer, List<String>> services = servicesOf(ids);
        Map<Integer, ExamRecord> records = examRecordRepository.findByAppointment_AppointmentIdIn(ids).stream()
                .collect(Collectors.toMap(r -> r.getAppointment().getAppointmentId(), Function.identity()));
        return appointments.stream()
                .map(a -> toDto(a, services.getOrDefault(a.getAppointmentId(), List.of()), records.get(a.getAppointmentId())))
                .toList();
    }

    // BR-30: tạo hồ sơ khám, cấp số thứ tự, chuyển lịch sang da_den.
    // READ_COMMITTED để sau khi lấy được khóa, các câu đọc tiếp theo thấy hồ sơ người trước vừa commit.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheckInDto checkIn(Integer appointmentId, UserPrincipal user) {
        Staff staff = staffRepository.findByAccount_AccountId(user.getAccountId())
                .orElseThrow(() -> new AppException(ResponseCode.STAFF_NOT_FOUND));
        // Khóa buổi làm việc trước khi đọc lịch hẹn: hai người tiếp nhận cùng lúc sẽ chạy lần lượt
        WorkSchedule schedule = workScheduleRepository.lockByAppointment(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        Appointment appointment = appointmentRepository.findDetailById(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        if (appointment.getStatus() != AppointmentStatus.da_dat
                || !schedule.getWorkDate().isEqual(LocalDate.now(clock))) {
            throw new AppException(ResponseCode.APPOINTMENT_NOT_CHECKABLE);
        }
        if (schedule.getStatus() == ScheduleStatus.nghi) {
            throw new AppException(ResponseCode.APPOINTMENT_NOT_CHECKABLE,
                    "Bác sĩ đã nghỉ buổi này, không tiếp nhận được; hãy hủy lịch");
        }

        ExamRecord record = new ExamRecord();
        record.setAppointment(appointment);
        record.setStaff(staff);
        record.setQueueNumber((int) examRecordRepository.countByAppointment_WorkSchedule_ScheduleId(schedule.getScheduleId()) + 1);
        examRecordRepository.save(record);
        appointment.setStatus(AppointmentStatus.da_den);

        return toDto(appointment, servicesOf(List.of(appointmentId)).getOrDefault(appointmentId, List.of()), record);
    }

    private Map<Integer, List<String>> servicesOf(List<Integer> appointmentIds) {
        Map<Integer, List<String>> services = new HashMap<>();
        for (AppointmentDetail detail : appointmentDetailRepository.findWithServiceByAppointments(appointmentIds)) {
            services.computeIfAbsent(detail.getAppointment().getAppointmentId(), id -> new ArrayList<>())
                    .add(detail.getDentalService().getServiceName());
        }
        return services;
    }

    private static CheckInDto toDto(Appointment a, List<String> services, ExamRecord record) {
        return new CheckInDto(a.getAppointmentId(), a.getWorkSchedule().getWorkDate(), a.getAppointmentTime(), a.getStatus().name(),
                a.getPatient().getPatientId(), a.getPatient().getFullName(), a.getPatient().getDateOfBirth(),
                a.getPatient().getAccount().getPhone(), a.getWorkSchedule().getDoctor().getDoctorId(),
                a.getWorkSchedule().getDoctor().getFullName(), a.getReason(), services,
                record != null ? record.getExamRecordId() : null, record != null ? record.getQueueNumber() : null,
                a.getWorkSchedule().getStatus() == ScheduleStatus.nghi);
    }
}
