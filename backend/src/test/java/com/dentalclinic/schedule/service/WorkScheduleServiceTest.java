package com.dentalclinic.schedule.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.repository.DoctorRepository;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.appointment.service.StaffCancellationService;
import com.dentalclinic.common.ClinicProperties;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.schedule.dto.WorkScheduleUpdateRequest;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;

class WorkScheduleServiceTest {
    private final WorkScheduleRepository schedules = mock(WorkScheduleRepository.class);
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final StaffCancellationService cancellation = mock(StaffCancellationService.class);
    private final ClinicProperties clinic = new ClinicProperties();
    private final WorkSchedule schedule = new WorkSchedule();
    private final Appointment appointment = new Appointment();
    private WorkScheduleService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-13T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        service = new WorkScheduleService(schedules, appointments, mock(DoctorRepository.class), clinic, cancellation, clock);
        schedule.setScheduleId(1);
        schedule.setDoctor(new Doctor());
        schedule.setWorkDate(LocalDate.of(2026, 12, 21));
        schedule.setStartTime(LocalTime.of(8, 0));
        schedule.setEndTime(LocalTime.of(11, 0));
        schedule.setStatus(ScheduleStatus.lam_viec);
        Patient patient = new Patient();
        patient.setAccount(new Account());
        appointment.setPatient(patient);
        appointment.setAppointmentTime(LocalTime.of(9, 0));
        appointment.setStatus(AppointmentStatus.da_dat);
        when(schedules.findWithLockByScheduleId(1)).thenReturn(Optional.of(schedule));
        when(appointments.findByWorkSchedule_ScheduleIdAndStatusInOrderByAppointmentTime(eq(1), any()))
                .thenReturn(List.of(appointment));
    }

    private static WorkScheduleUpdateRequest dayOff() {
        WorkScheduleUpdateRequest request = new WorkScheduleUpdateRequest();
        request.setStatus(ScheduleStatus.nghi);
        return request;
    }

    @Test
    void dryRunListsAppointmentsWithoutChangingAnything() {
        WorkScheduleUpdateRequest request = dayOff();
        request.setDryRun(true);

        assertEquals(1, service.update(1, request).getAffectedAppointments().size());
        assertEquals(ScheduleStatus.lam_viec, schedule.getStatus());
        verify(cancellation, never()).cancelForScheduleChange(any(), any());
    }

    @Test
    void confirmedChangeCancelsTheAffectedAppointments() {
        WorkScheduleUpdateRequest request = dayOff();
        request.setCancelAffected(true);
        request.setMessage("Bác sĩ bận");

        service.update(1, request);

        assertEquals(ScheduleStatus.nghi, schedule.getStatus());
        verify(cancellation).cancelForScheduleChange(List.of(appointment), "Bác sĩ bận");
    }

    @Test
    void withoutConfirmationNothingIsCancelled() {
        service.update(1, dayOff());

        verify(cancellation, never()).cancelForScheduleChange(any(), any());
    }
}
