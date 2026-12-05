package com.dentalclinic.examination.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import com.dentalclinic.account.entity.Staff;
import com.dentalclinic.account.repository.StaffRepository;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.examination.repository.ExamRecordRepository;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.security.UserPrincipal;

// BR-15, BR-30
class CheckInServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    @Test
    void refusesCheckInWhenDoctorIsOff() {
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        ExamRecordRepository examRecordRepository = mock(ExamRecordRepository.class);
        WorkScheduleRepository workScheduleRepository = mock(WorkScheduleRepository.class);
        StaffRepository staffRepository = mock(StaffRepository.class);
        CheckInService service = new CheckInService(appointmentRepository, mock(AppointmentDetailRepository.class),
                examRecordRepository, workScheduleRepository, staffRepository,
                Clock.fixed(TODAY.atTime(9, 0).atZone(ZONE).toInstant(), ZONE));

        WorkSchedule schedule = new WorkSchedule();
        schedule.setWorkDate(TODAY);
        schedule.setStatus(ScheduleStatus.nghi);
        Appointment appointment = new Appointment();
        appointment.setWorkSchedule(schedule);
        when(staffRepository.findByAccount_AccountId(2)).thenReturn(Optional.of(new Staff()));
        when(workScheduleRepository.lockByAppointment(1)).thenReturn(Optional.of(schedule));
        when(appointmentRepository.findDetailById(1)).thenReturn(Optional.of(appointment));

        AppException error = assertThrows(AppException.class,
                () -> service.checkIn(1, new UserPrincipal(2, "nv", "nhan_vien", true)));

        assertEquals(ResponseCode.APPOINTMENT_NOT_CHECKABLE, error.getResponseCode());
        assertEquals(AppointmentStatus.da_dat, appointment.getStatus());
        verify(examRecordRepository, never()).save(any());
    }
}
