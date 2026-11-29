package com.dentalclinic.appointment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.dentalclinic.common.ClinicProperties;
import com.dentalclinic.appointment.dto.SlotDto;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.entity.EmploymentStatus;

class SlotServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    // "Hôm nay" trong test là thứ Hai 2026-11-23, lúc 09:10
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 23);
    private static final LocalDate TOMORROW = TODAY.plusDays(1);

    private WorkScheduleRepository workScheduleRepository;
    private AppointmentRepository appointmentRepository;
    private SlotService service;

    @BeforeEach
    void setUp() {
        workScheduleRepository = mock(WorkScheduleRepository.class);
        appointmentRepository = mock(AppointmentRepository.class);
        Clock clock = Clock.fixed(LocalDateTime.of(TODAY, LocalTime.of(9, 10)).atZone(ZONE).toInstant(), ZONE);
        service = new SlotService(workScheduleRepository, appointmentRepository, new ClinicProperties(), clock);
        when(appointmentRepository.findBookedTimes(any(), any())).thenReturn(List.of());
    }

    private static WorkSchedule schedule(LocalDate date, String start, String end, ScheduleStatus status) {
        Doctor doctor = new Doctor();
        doctor.setDoctorId(1);
        doctor.setEmploymentStatus(EmploymentStatus.dang_lam);
        WorkSchedule schedule = new WorkSchedule();
        schedule.setScheduleId(10);
        schedule.setDoctor(doctor);
        schedule.setWorkDate(date);
        schedule.setStartTime(LocalTime.parse(start));
        schedule.setEndTime(LocalTime.parse(end));
        schedule.setStatus(status);
        return schedule;
    }

    private static List<String> times(List<SlotDto> slots) {
        return slots.stream().map(slot -> slot.getTime().toString()).toList();
    }

    @Test
    void cutsFullDayIntoHalfHourSlotsAndSkipsLunchBreak() {
        List<LocalTime> slots = service.cutSlots(LocalTime.of(8, 0), LocalTime.of(17, 0));

        // 08:00–11:30 (7 khung) + 13:30–17:00 (7 khung); 11:30, 12:00, 12:30, 13:00 là giờ nghỉ trưa
        assertEquals(14, slots.size());
        assertEquals(LocalTime.of(8, 0), slots.get(0));
        assertTrue(slots.contains(LocalTime.of(11, 0)));
        assertFalse(slots.contains(LocalTime.of(11, 30)));
        assertFalse(slots.contains(LocalTime.of(13, 0)));
        assertTrue(slots.contains(LocalTime.of(13, 30)));
        assertEquals(LocalTime.of(16, 30), slots.get(slots.size() - 1));
    }

    @Test
    void lastSlotMustEndByClosingTime() {
        // 08:00–09:30 -> 08:00, 08:30, 09:00 (khung 09:00 kết thúc đúng 09:30)
        assertEquals(List.of(LocalTime.of(8, 0), LocalTime.of(8, 30), LocalTime.of(9, 0)),
                service.cutSlots(LocalTime.of(8, 0), LocalTime.of(9, 30)));
    }

    @Test
    void afternoonOnlyShiftHasNoLunchSlots() {
        assertEquals(4, service.cutSlots(LocalTime.of(14, 0), LocalTime.of(16, 0)).size());
    }

    @Test
    void shiftInsideLunchBreakHasNoSlots() {
        assertTrue(service.cutSlots(LocalTime.of(12, 0), LocalTime.of(13, 0)).isEmpty());
    }

    @Test
    void bookedSlotsStayInListButAreNotFree() {
        WorkSchedule schedule = schedule(TOMORROW, "08:00", "10:00", ScheduleStatus.lam_viec);
        when(appointmentRepository.findBookedTimes(eq(10), eq(AppointmentStatus.da_huy)))
                .thenReturn(List.of(LocalTime.of(8, 30)));

        List<SlotDto> slots = service.slotsOf(schedule);

        assertEquals(List.of("08:00", "08:30", "09:00", "09:30"), times(slots));
        assertTrue(slots.get(0).isAvailable());
        assertFalse(slots.get(1).isAvailable());
        assertTrue(slots.get(2).isAvailable());
    }

    @Test
    void todayDropsSlotsThatAlreadyStarted() {
        // Bây giờ là 09:10: khung 08:00–09:00 đã qua, khung 09:00 đã bắt đầu nên cũng bị bỏ
        WorkSchedule schedule = schedule(TODAY, "08:00", "10:30", ScheduleStatus.lam_viec);

        assertEquals(List.of("09:30", "10:00"), times(service.slotsOf(schedule)));
    }

    @Test
    void slotStartingExactlyNowIsAlreadyPast() {
        Clock atTen = Clock.fixed(Instant.parse("2026-11-23T03:00:00Z"), ZONE); // 10:00 giờ Việt Nam
        SlotService atTenService = new SlotService(workScheduleRepository, appointmentRepository,
                new ClinicProperties(), atTen);
        WorkSchedule schedule = schedule(TODAY, "09:00", "11:00", ScheduleStatus.lam_viec);

        assertEquals(List.of("10:30"), times(atTenService.slotsOf(schedule)));
    }

    @Test
    void pastDayHasNoSlots() {
        assertTrue(service.slotsOf(schedule(TODAY.minusDays(1), "08:00", "17:00", ScheduleStatus.lam_viec)).isEmpty());
    }

    @Test
    void futureDayKeepsAllSlots() {
        assertEquals(14, service.slotsOf(schedule(TOMORROW, "08:00", "17:00", ScheduleStatus.lam_viec)).size());
    }

    @Test
    void dayOffHasNoSlots() {
        assertTrue(service.slotsOf(schedule(TOMORROW, "08:00", "17:00", ScheduleStatus.nghi)).isEmpty());
    }

    @Test
    void findByDateReturnsEmptyWhenNoDoctorWorks() {
        when(workScheduleRepository.findWorkingOn(TOMORROW, 1)).thenReturn(List.of());

        assertTrue(service.findByDate(TOMORROW, 1).isEmpty());
    }

    @Test
    void findByDateListsDoctorsAndOmitsThoseWithoutSlots() {
        WorkSchedule open = schedule(TOMORROW, "08:00", "09:00", ScheduleStatus.lam_viec);
        open.getDoctor().setFullName("BS A");
        WorkSchedule off = schedule(TOMORROW, "08:00", "09:00", ScheduleStatus.nghi);
        when(workScheduleRepository.findWorkingOn(TOMORROW, null)).thenReturn(List.of(open, off));

        var result = service.findByDate(TOMORROW, null);

        assertEquals(1, result.size());
        assertEquals("BS A", result.get(0).getFullName());
        assertEquals(2, result.get(0).getSlots().size());
    }
}
