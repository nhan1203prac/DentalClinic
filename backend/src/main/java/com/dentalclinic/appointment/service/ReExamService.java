package com.dentalclinic.appointment.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.appointment.dto.AppointmentDto;
import com.dentalclinic.appointment.dto.ReExamRequest;
import com.dentalclinic.appointment.dto.ReExamStepDto;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.entity.AppointmentType;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.catalog.entity.ServiceStatus;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.notification.service.BookingNotifier;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.repository.TreatmentStepRepository;
import com.dentalclinic.treatment.service.StepProgressService;

// Đặt lịch tái khám từ bước của lộ trình (BR-44)
@Service
@RequiredArgsConstructor
public class ReExamService {
    private final TreatmentStepRepository stepRepository;
    private final StepProgressService stepProgressService;
    private final WorkScheduleRepository workScheduleRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final BookingService bookingService;
    private final Clock clock;
    private final BookingNotifier bookingNotifier;

    // Bước kế tiếp của mỗi lộ trình đang chạy và chưa có lịch, của mọi người khám thuộc tài khoản
    @Transactional(readOnly = true)
    public List<ReExamStepDto> pendingSteps(UserPrincipal user) {
        LocalDate today = LocalDate.now(clock);
        return stepRepository.findPendingByAccount(user.getAccountId(), StepStatus.chua_thuc_hien, PlanStatus.dang_thuc_hien)
                .stream()
                .filter(stepProgressService::isNextPending)
                .filter(step -> !stepProgressService.hasActiveAppointment(step.getStepId(), today))
                .map(ReExamStepDto::of)
                .toList();
    }

    // Khóa bước rồi mới kiểm tra "đã có lịch", để hai lần đặt cùng lúc không cùng lọt qua;
    // READ_COMMITTED để đọc được lịch người trước vừa commit sau khi có khóa.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentDto book(ReExamRequest request, UserPrincipal user) {
        // Bước của người khác cũng báo "không tìm thấy" để không lộ lộ trình
        TreatmentStep step = stepRepository.findWithLockByStepId(request.getStepId())
                .filter(s -> s.getTreatmentPlan().getPatient().getAccount().getAccountId().equals(user.getAccountId()))
                .orElseThrow(() -> new AppException(ResponseCode.STEP_NOT_FOUND));
        checkBookable(step);

        WorkSchedule schedule = workScheduleRepository.findById(request.getScheduleId())
                .orElseThrow(() -> new AppException(ResponseCode.SCHEDULE_NOT_FOUND));
        bookingService.checkBookable(schedule, request.getAppointmentTime());
        var patient = step.getTreatmentPlan().getPatient();
        if (appointmentRepository.countActiveAt(patient.getPatientId(), schedule.getWorkDate(),
                request.getAppointmentTime(), AppointmentStatus.da_huy) > 0) {
            throw new AppException(ResponseCode.PATIENT_TIME_CONFLICT);
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setWorkSchedule(schedule);
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setAppointmentType(AppointmentType.tai_kham);
        appointment.setReason(reasonOf(request, step));
        bookingService.saveAppointment(appointment);

        // dòng dịch vụ gắn bước, "đăng ký" tới khi bác sĩ chốt khi khám
        AppointmentDetail detail = new AppointmentDetail();
        detail.setAppointment(appointment);
        detail.setDentalService(step.getDentalService());
        detail.setStep(step);
        appointmentDetailRepository.save(detail);
        List<String> serviceNames = List.of(step.getDentalService().getServiceName());
        bookingNotifier.bookingConfirmed(appointment, serviceNames);
        return AppointmentDto.from(appointment, serviceNames, true);
    }

    private void checkBookable(TreatmentStep step) {
        if (step.getTreatmentPlan().getStatus() != PlanStatus.dang_thuc_hien) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE, "Lộ trình không ở trạng thái đang thực hiện");
        }
        if (step.getStatus() != StepStatus.chua_thuc_hien) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE, "Bước đã thực hiện hoặc đã hủy");
        }
        if (!stepProgressService.isNextPending(step)) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE, "Cần làm bước trước trong lộ trình rồi mới đặt được bước này");
        }
        DentalService service = step.getDentalService();
        if (service == null || service.getStatus() != ServiceStatus.kich_hoat) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE,
                    "Bước chưa có dịch vụ hoặc dịch vụ không còn áp dụng, hãy liên hệ phòng khám");
        }
        if (stepProgressService.hasActiveAppointment(step.getStepId(), LocalDate.now(clock))) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE, "Bước này đã có lịch hẹn");
        }
    }

    private static String reasonOf(ReExamRequest request, TreatmentStep step) {
        String reason = request.getReason() == null ? "" : request.getReason().trim();
        if (!reason.isEmpty()) {
            return reason;
        }
        String text = "Tái khám: " + step.getContent().trim();
        return text.length() <= 500 ? text : text.substring(0, 500);
    }
}
