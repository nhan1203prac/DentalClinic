package com.dentalclinic.appointment.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.appointment.dto.AffectedBookingDto;
import com.dentalclinic.appointment.dto.StaffCancelRequest;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ClinicProperties;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.event.NotificationCreatedEvent;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;

// Hủy lịch bị ảnh hưởng, kèm thông báo cho người đặt (BR-15, BR-50, BR-51). Hai nguyên nhân:
// - lich_lam_viec: bác sĩ nghỉ hoặc đổi giờ làm (chỉ nhân viên xử lý);
// - lo_trinh: lịch gắn với bước đã hủy hoặc lộ trình đã dừng (nhân viên và bác sĩ xử lý).
@Service
@RequiredArgsConstructor
public class StaffCancellationService {
    static final String CAUSE_SCHEDULE = "lich_lam_viec";
    static final String CAUSE_PLAN = "lo_trinh";
    static final String CAUSE_REQUEST = "yeu_cau_benh_nhan";

    private static final List<AppointmentStatus> CANCELLABLE =
            List.of(AppointmentStatus.da_dat, AppointmentStatus.da_den);
    private static final LocalDate OLDEST = LocalDate.of(2000, 1, 1);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AppointmentRepository appointmentRepository;
    private final WorkScheduleRepository workScheduleRepository;
    private final NotificationRepository notificationRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final ClinicProperties clinicProperties;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<AffectedBookingDto> listAffected(UserPrincipal user) {
        // lấy cả lịch đã qua ngày: lịch của lộ trình đã dừng không bị job ghi vắng mặt nên cần được dọn
        List<Appointment> candidates = appointmentRepository.findFrom(OLDEST, CANCELLABLE);
        Set<Integer> planInactive = planInactiveIds(candidates);
        return candidates.stream()
                .map(a -> causeOf(a, planInactive.contains(a.getAppointmentId()), user).map(cause -> AffectedBookingDto.of(a, cause)))
                .flatMap(Optional::stream)
                .toList();
    }

    // Đổi trạng thái và tạo thông báo trong cùng transaction. Khóa buổi làm việc để không đụng với tiếp nhận
    // hoặc bắt đầu khám đang diễn ra; READ_COMMITTED để đọc được thay đổi vừa commit sau khi lấy khóa.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AffectedBookingDto cancel(Integer appointmentId, StaffCancelRequest request, UserPrincipal user) {
        workScheduleRepository.lockByAppointment(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        Appointment appointment = appointmentRepository.findDetailById(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        if (!CANCELLABLE.contains(appointment.getStatus())) {
            throw new AppException(ResponseCode.APPOINTMENT_NOT_AFFECTED);
        }
        // Ngoài hai nguyên nhân trên, nhân viên hủy giúp lịch từ hôm nay trở đi khi bệnh nhân gọi điện nhờ
        String cause = causeOf(appointment, planInactiveIds(List.of(appointment)).contains(appointmentId), user)
                .or(() -> onRequest(appointment, user))
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_AFFECTED));
        cancelAndNotify(appointment, cause, request == null ? null : request.getMessage());
        return AffectedBookingDto.of(appointment, cause);
    }

    // BR-15: chủ phòng khám đã xác nhận đổi lịch làm việc thì hủy luôn các lịch bị ảnh hưởng.
    // Gọi trong giao dịch đổi lịch; email gửi sau khi giao dịch commit
    public void cancelForScheduleChange(List<Appointment> appointments, String message) {
        appointments.forEach(a -> cancelAndNotify(a, CAUSE_SCHEDULE, message));
    }

    // BR-46: người dừng lộ trình hoặc hủy bước đã xác nhận thì hủy luôn các lịch gắn với bước đó
    public void cancelForPlanChange(List<Appointment> appointments, String message) {
        appointments.forEach(a -> cancelAndNotify(a, CAUSE_PLAN, message));
    }

    private void cancelAndNotify(Appointment appointment, String cause, String message) {
        appointment.setStatus(AppointmentStatus.da_huy);

        Notification notification = new Notification();
        notification.setAppointment(appointment);
        notification.setNotificationType(NotificationType.huy_lich);
        notification.setContent(content(appointment, cause, message));
        notificationRepository.save(notification);
        eventPublisher.publishEvent(new NotificationCreatedEvent(notification.getNotificationId()));
    }

    // Nhân viên thấy cả hai nguyên nhân (ưu tiên lịch làm việc); bác sĩ chỉ thấy nguyên nhân lộ trình
    private Optional<String> causeOf(Appointment appointment, boolean planInactive, UserPrincipal user) {
        boolean doctor = Role.bac_si.name().equals(user.getRole());
        // buổi làm việc của ngày đã qua không còn gì để xử lý; chỉ nguyên nhân lộ trình mới cần dọn lịch cũ
        boolean scheduleAffected = !appointment.getWorkSchedule().getWorkDate().isBefore(LocalDate.now(clock))
                && !appointment.getWorkSchedule().covers(appointment.getAppointmentTime(), clinicProperties.getSlotMinutes());
        if (!doctor && scheduleAffected) {
            return Optional.of(CAUSE_SCHEDULE);
        }
        return planInactive ? Optional.of(CAUSE_PLAN) : Optional.empty();
    }

    private Optional<String> onRequest(Appointment appointment, UserPrincipal user) {
        boolean staff = Role.nhan_vien.name().equals(user.getRole());
        boolean notPast = !appointment.getWorkSchedule().getWorkDate().isBefore(LocalDate.now(clock));
        return staff && notPast ? Optional.of(CAUSE_REQUEST) : Optional.empty();
    }

    // Lịch có ít nhất một dòng gắn với bước đã hủy hoặc thuộc lộ trình đã dừng
    private Set<Integer> planInactiveIds(List<Appointment> appointments) {
        if (appointments.isEmpty()) {
            return Set.of();
        }
        return appointmentDetailRepository
                .findWithStepByAppointments(appointments.stream().map(Appointment::getAppointmentId).toList()).stream()
                .filter(d -> d.getStep().getStatus() == StepStatus.huy
                        || d.getStep().getTreatmentPlan().getStatus() == PlanStatus.tam_dung)
                .map(d -> d.getAppointment().getAppointmentId())
                .collect(Collectors.toSet());
    }

    private static String content(Appointment a, String cause, String message) {
        String reason = switch (cause) {
            case CAUSE_PLAN -> "do bước điều trị đã bị hủy hoặc lộ trình đã dừng. Vui lòng liên hệ phòng khám hoặc đặt lại lịch khác.";
            case CAUSE_REQUEST -> "theo yêu cầu của bạn. Bạn có thể đặt lại lịch khác khi cần.";
            default -> "do lịch làm việc của bác sĩ thay đổi. Vui lòng đặt lại lịch khác.";
        };
        String text = "Lịch khám của %s lúc %s ngày %s với bác sĩ %s đã bị hủy %s"
                .formatted(a.getPatient().getFullName(), a.getAppointmentTime().format(TIME),
                        a.getWorkSchedule().getWorkDate().format(DATE), a.getWorkSchedule().getDoctor().getFullName(), reason);
        return message == null || message.isBlank() ? text : text + " Lời nhắn từ phòng khám: " + message.trim();
    }
}
