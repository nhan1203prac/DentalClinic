package com.dentalclinic.appointment.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.appointment.service.NoShowService;
import com.dentalclinic.schedule.entity.ScheduleStatus;

// BR-32
class NoShowJobTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final Clock CLOCK = Clock.fixed(TODAY.atTime(23, 0).atZone(ZONE).toInstant(), ZONE);

    @Test
    void dailyRunIncludesTodayButStartupRunStopsAtYesterday() {
        NoShowService service = mock(NoShowService.class);
        NoShowJob job = new NoShowJob(service, CLOCK);

        job.runDaily();
        verify(service).markNoShows(TODAY);
        job.runOnStartup();
        verify(service).markNoShows(TODAY.minusDays(1));
    }

    @Test
    void marksBookedAppointmentsOfWorkingShifts() {
        AppointmentRepository repository = mock(AppointmentRepository.class);
        Appointment appointment = new Appointment();
        appointment.setAppointmentId(1);
        when(repository.findByStatusAndWorkSchedule_WorkDateLessThanEqualAndWorkSchedule_Status(
                AppointmentStatus.da_dat, TODAY, ScheduleStatus.lam_viec)).thenReturn(List.of(appointment));

        assertEquals(1, new NoShowService(repository, mock(AppointmentDetailRepository.class)).markNoShows(TODAY));
        assertEquals(AppointmentStatus.vang_mat, appointment.getStatus());
    }

    @Test
    void keepsAppointmentsHeldByStoppedOrPausedPlans() {
        AppointmentRepository repository = mock(AppointmentRepository.class);
        AppointmentDetailRepository details = mock(AppointmentDetailRepository.class);
        Appointment cancelledStep = new Appointment();
        cancelledStep.setAppointmentId(1);
        Appointment pausedPlan = new Appointment();
        pausedPlan.setAppointmentId(2);
        Appointment normal = new Appointment();
        normal.setAppointmentId(3);
        when(repository.findByStatusAndWorkSchedule_WorkDateLessThanEqualAndWorkSchedule_Status(
                AppointmentStatus.da_dat, TODAY, ScheduleStatus.lam_viec))
                .thenReturn(List.of(cancelledStep, pausedPlan, normal));
        when(details.findWithStepByAppointments(List.of(1, 2, 3))).thenReturn(List.of(
                detail(cancelledStep, StepStatus.huy, PlanStatus.dang_thuc_hien),
                detail(pausedPlan, StepStatus.chua_thuc_hien, PlanStatus.tam_dung),
                detail(normal, StepStatus.chua_thuc_hien, PlanStatus.dang_thuc_hien)));

        assertEquals(1, new NoShowService(repository, details).markNoShows(TODAY));
        assertEquals(AppointmentStatus.da_dat, cancelledStep.getStatus());
        assertEquals(AppointmentStatus.da_dat, pausedPlan.getStatus());
        assertEquals(AppointmentStatus.vang_mat, normal.getStatus());
    }

    private static AppointmentDetail detail(Appointment appointment, StepStatus stepStatus, PlanStatus planStatus) {
        TreatmentPlan plan = new TreatmentPlan();
        plan.setStatus(planStatus);
        TreatmentStep step = new TreatmentStep();
        step.setStatus(stepStatus);
        step.setTreatmentPlan(plan);
        AppointmentDetail detail = new AppointmentDetail();
        detail.setAppointment(appointment);
        detail.setStep(step);
        return detail;
    }
}
