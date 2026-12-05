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
import com.dentalclinic.appointment.repository.AppointmentRepository;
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
        when(repository.findByStatusAndWorkSchedule_WorkDateLessThanEqualAndWorkSchedule_Status(
                AppointmentStatus.da_dat, TODAY, ScheduleStatus.lam_viec)).thenReturn(List.of(appointment));

        assertEquals(1, new NoShowService(repository).markNoShows(TODAY));
        assertEquals(AppointmentStatus.vang_mat, appointment.getStatus());
    }
}
