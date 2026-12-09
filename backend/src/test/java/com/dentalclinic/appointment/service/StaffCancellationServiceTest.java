package com.dentalclinic.appointment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.appointment.dto.StaffCancelRequest;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ClinicProperties;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;

// BR-15, BR-50
class StaffCancellationServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final UserPrincipal STAFF = new UserPrincipal(2, "nv", "nhan_vien", true);
    private static final UserPrincipal DOCTOR = new UserPrincipal(3, "bs", "bac_si", true);

    private AppointmentRepository appointmentRepository;
    private NotificationRepository notificationRepository;
    private AppointmentDetailRepository detailRepository;
    private StaffCancellationService service;
    private WorkSchedule schedule;
    private Appointment appointment;

    @BeforeEach
    void setUp() {
        appointmentRepository = mock(AppointmentRepository.class);
        notificationRepository = mock(NotificationRepository.class);
        WorkScheduleRepository workScheduleRepository = mock(WorkScheduleRepository.class);
        ClinicProperties properties = new ClinicProperties();
        properties.setSlotMinutes(30);
        detailRepository = mock(AppointmentDetailRepository.class);
        service = new StaffCancellationService(appointmentRepository, workScheduleRepository, notificationRepository,
                detailRepository, properties, Clock.fixed(TODAY.atTime(10, 0).atZone(ZONE).toInstant(), ZONE), mock(ApplicationEventPublisher.class));

        Doctor doctor = new Doctor();
        doctor.setFullName("Lê An");
        schedule = new WorkSchedule();
        schedule.setDoctor(doctor);
        schedule.setWorkDate(TODAY.plusDays(1));
        schedule.setStartTime(LocalTime.of(8, 0));
        schedule.setEndTime(LocalTime.of(17, 0));
        Patient patient = new Patient();
        patient.setFullName("Trần Bình");
        patient.setAccount(new Account());
        appointment = new Appointment();
        appointment.setAppointmentId(1);
        appointment.setPatient(patient);
        appointment.setWorkSchedule(schedule);
        appointment.setAppointmentTime(LocalTime.of(16, 30));

        when(workScheduleRepository.lockByAppointment(1)).thenReturn(Optional.of(schedule));
        when(appointmentRepository.findDetailById(1)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.findFrom(any(), any())).thenReturn(List.of(appointment));
    }

    private ResponseCode cancelCode() {
        return assertThrows(AppException.class, () -> service.cancel(1, null, STAFF)).getResponseCode();
    }

    @Test
    void listsOnlyAppointmentsOutsideTheShift() {
        assertTrue(service.listAffected(STAFF).isEmpty());
        schedule.setEndTime(LocalTime.of(16, 30));
        assertEquals(1, service.listAffected(STAFF).size());
        schedule.setEndTime(LocalTime.of(17, 0));
        schedule.setStatus(ScheduleStatus.nghi);
        assertEquals(1, service.listAffected(STAFF).size());
    }

    @Test
    void cancelsAndCreatesNotification() {
        schedule.setStatus(ScheduleStatus.nghi);
        appointment.setStatus(AppointmentStatus.da_den);
        StaffCancelRequest request = new StaffCancelRequest();
        request.setMessage("  Xin lỗi quý khách  ");

        assertEquals("da_huy", service.cancel(1, request, STAFF).getStatus());

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(saved.capture());
        assertEquals(NotificationType.huy_lich, saved.getValue().getNotificationType());
        assertEquals(appointment, saved.getValue().getAppointment());
        assertEquals("Lịch khám của Trần Bình lúc 16:30 ngày 08/12/2026 với bác sĩ Lê An đã bị hủy do lịch làm việc "
                + "của bác sĩ thay đổi. Vui lòng đặt lại lịch khác. Lời nhắn từ phòng khám: Xin lỗi quý khách",
                saved.getValue().getContent());
    }

    @Test
    void refusesStartedOrPastAppointments() {
        schedule.setStatus(ScheduleStatus.nghi);
        for (AppointmentStatus status : List.of(AppointmentStatus.dang_kham, AppointmentStatus.hoan_thanh,
                AppointmentStatus.da_huy, AppointmentStatus.vang_mat)) {
            appointment.setStatus(status);
            assertEquals(ResponseCode.APPOINTMENT_NOT_AFFECTED, cancelCode(), status.name());
        }
        appointment.setStatus(AppointmentStatus.da_dat);
        schedule.setWorkDate(TODAY.minusDays(1));
        assertEquals(ResponseCode.APPOINTMENT_NOT_AFFECTED, cancelCode());
        verify(notificationRepository, never()).save(any());
    }

    // Dòng dịch vụ của lịch gắn với một bước; dùng cho nguyên nhân lộ trình
    private void linkStep(StepStatus stepStatus, PlanStatus planStatus) {
        TreatmentPlan plan = new TreatmentPlan();
        plan.setStatus(planStatus);
        TreatmentStep step = new TreatmentStep();
        step.setStatus(stepStatus);
        step.setTreatmentPlan(plan);
        AppointmentDetail detail = new AppointmentDetail();
        detail.setAppointment(appointment);
        detail.setStep(step);
        when(detailRepository.findWithStepByAppointments(any())).thenReturn(List.of(detail));
    }

    @Test
    void appointmentOfCancelledStepOrPausedPlanIsAffectedForStaffAndDoctor() {
        linkStep(StepStatus.huy, PlanStatus.dang_thuc_hien);
        assertEquals("lo_trinh", service.listAffected(STAFF).get(0).getCause());
        assertEquals("lo_trinh", service.listAffected(DOCTOR).get(0).getCause());

        linkStep(StepStatus.chua_thuc_hien, PlanStatus.tam_dung);
        assertEquals(1, service.listAffected(DOCTOR).size());

        linkStep(StepStatus.chua_thuc_hien, PlanStatus.dang_thuc_hien);
        assertTrue(service.listAffected(DOCTOR).isEmpty());
        assertTrue(service.listAffected(STAFF).isEmpty());
    }

    @Test
    void pastAppointmentOfStoppedPlanCanStillBeCleanedUp() {
        schedule.setWorkDate(TODAY.minusDays(3));
        linkStep(StepStatus.huy, PlanStatus.dang_thuc_hien);

        assertEquals(1, service.listAffected(STAFF).size());
        assertEquals("da_huy", service.cancel(1, null, STAFF).getStatus());
    }

    @Test
    void doctorCannotCancelBecauseOfDoctorLeaveButStaffCan() {
        schedule.setStatus(ScheduleStatus.nghi);

        assertEquals(1, service.listAffected(STAFF).size());
        assertEquals("lich_lam_viec", service.listAffected(STAFF).get(0).getCause());
        assertTrue(service.listAffected(DOCTOR).isEmpty());
        assertEquals(ResponseCode.APPOINTMENT_NOT_AFFECTED,
                assertThrows(AppException.class, () -> service.cancel(1, null, DOCTOR)).getResponseCode());
    }

    @Test
    void staffCancelsAnyUpcomingAppointmentOnPatientRequestButDoctorCannot() {
        // buổi vẫn làm việc đủ giờ và không liên quan lộ trình
        assertTrue(service.listAffected(STAFF).isEmpty());

        assertEquals("yeu_cau_benh_nhan", service.cancel(1, null, STAFF).getCause());

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(saved.capture());
        assertTrue(saved.getValue().getContent().contains("theo yêu cầu của bạn"));
        appointment.setStatus(AppointmentStatus.da_dat);
        assertEquals(ResponseCode.APPOINTMENT_NOT_AFFECTED,
                assertThrows(AppException.class, () -> service.cancel(1, null, DOCTOR)).getResponseCode());
    }

    @Test
    void doctorCancelsPlanAppointmentWithPlanMessage() {
        linkStep(StepStatus.huy, PlanStatus.dang_thuc_hien);

        assertEquals("lo_trinh", service.cancel(1, null, DOCTOR).getCause());

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(saved.capture());
        assertTrue(saved.getValue().getContent().contains("bước điều trị đã bị hủy hoặc lộ trình đã dừng"));
    }
}
