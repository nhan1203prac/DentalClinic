package com.dentalclinic.examination.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.entity.DetailStatus;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.examination.entity.ExamRecord;
import com.dentalclinic.examination.repository.ExamRecordRepository;
import com.dentalclinic.examination.repository.ToothRecordRepository;
import com.dentalclinic.examination.entity.ToothRecord;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.catalog.entity.DentalService;
import java.util.List;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.repository.DoctorRepository;

// BR-31: vòng đời lượt khám do bác sĩ chuyển
class QueueServiceTest {
    private static final UserPrincipal DOCTOR = new UserPrincipal(3, "bs", "bac_si", true);

    private ExamRecordRepository examRecordRepository;
    private AppointmentRepository appointmentRepository;
    private AppointmentDetailRepository appointmentDetailRepository;
    private WorkScheduleRepository workScheduleRepository;
    private ToothRecordRepository toothRecordRepository;
    private QueueService service;

    @BeforeEach
    void setUp() {
        examRecordRepository = mock(ExamRecordRepository.class);
        appointmentRepository = mock(AppointmentRepository.class);
        appointmentDetailRepository = mock(AppointmentDetailRepository.class);
        workScheduleRepository = mock(WorkScheduleRepository.class);
        toothRecordRepository = mock(ToothRecordRepository.class);
        service = new QueueService(examRecordRepository, toothRecordRepository, appointmentRepository, appointmentDetailRepository,
                mock(DoctorRepository.class), workScheduleRepository, Clock.systemUTC());
    }

    private Appointment appointment(AppointmentStatus status, int doctorAccountId) {
        Account account = new Account();
        account.setAccountId(doctorAccountId);
        Doctor doctor = new Doctor();
        doctor.setAccount(account);
        WorkSchedule schedule = new WorkSchedule();
        schedule.setDoctor(doctor);
        schedule.setWorkDate(LocalDate.of(2026, 11, 29));
        Appointment appointment = new Appointment();
        appointment.setAppointmentId(1);
        appointment.setPatient(new Patient());
        appointment.setWorkSchedule(schedule);
        appointment.setAppointmentTime(LocalTime.of(9, 0));
        appointment.setStatus(status);
        ExamRecord record = new ExamRecord();
        record.setAppointment(appointment);
        record.setQueueNumber(1);
        record.setDiagnosis("Sâu răng");
        when(workScheduleRepository.lockByAppointment(1)).thenReturn(Optional.of(schedule));
        when(appointmentRepository.findDetailById(1)).thenReturn(Optional.of(appointment));
        when(examRecordRepository.findByAppointment_AppointmentId(1)).thenReturn(Optional.of(record));
        return appointment;
    }

    private ResponseCode codeOf(AppointmentStatus next) {
        return assertThrows(AppException.class, () -> service.changeStatus(1, next, DOCTOR)).getResponseCode();
    }

    @Test
    void startsThenCompletesAnExam() {
        Appointment appointment = appointment(AppointmentStatus.da_den, 3);

        assertEquals("dang_kham", service.changeStatus(1, AppointmentStatus.dang_kham, DOCTOR).getStatus());
        assertEquals("hoan_thanh", service.changeStatus(1, AppointmentStatus.hoan_thanh, DOCTOR).getStatus());
        assertEquals(AppointmentStatus.hoan_thanh, appointment.getStatus());
    }

    @Test
    void rejectsEveryOtherTransition() {
        for (AppointmentStatus from : AppointmentStatus.values()) {
            for (AppointmentStatus to : AppointmentStatus.values()) {
                // dang_kham -> da_den có test riêng vì còn điều kiện hồ sơ trống
                boolean allowed = (from == AppointmentStatus.da_den && to == AppointmentStatus.dang_kham)
                        || (from == AppointmentStatus.dang_kham && to == AppointmentStatus.hoan_thanh)
                        || (from == AppointmentStatus.dang_kham && to == AppointmentStatus.da_den);
                if (!allowed) {
                    Appointment appointment = appointment(from, 3);
                    assertEquals(ResponseCode.INVALID_STATUS_TRANSITION, codeOf(to), from + " -> " + to);
                    assertEquals(from, appointment.getStatus());
                }
            }
        }
    }

    // Hồ sơ trống: bỏ chẩn đoán mà appointment() đã đặt sẵn
    private ExamRecord emptyRecord() {
        ExamRecord record = examRecordRepository.findByAppointment_AppointmentId(1).orElseThrow();
        record.setDiagnosis(null);
        return record;
    }

    @Test
    void returnsToTheQueueWhenNothingIsWrittenYet() {
        Appointment appointment = appointment(AppointmentStatus.dang_kham, 3);
        emptyRecord();

        assertEquals("da_den", service.changeStatus(1, AppointmentStatus.da_den, DOCTOR).getStatus());
        assertEquals(AppointmentStatus.da_den, appointment.getStatus());
    }

    @Test
    void returnsToTheQueueWithOnlyRegisteredServices() {
        Appointment appointment = appointment(AppointmentStatus.dang_kham, 3);
        emptyRecord();
        DentalService dentalService = new DentalService();
        dentalService.setServiceName("Lấy cao răng");
        AppointmentDetail registered = new AppointmentDetail();
        registered.setStatus(DetailStatus.dang_ky);
        registered.setAppointment(appointment);
        registered.setDentalService(dentalService);
        when(appointmentDetailRepository.findWithServiceByAppointments(any())).thenReturn(List.of(registered));

        assertEquals("da_den", service.changeStatus(1, AppointmentStatus.da_den, DOCTOR).getStatus());
        assertEquals(AppointmentStatus.da_den, appointment.getStatus());
    }

    @Test
    void cannotReturnToTheQueueOnceSomethingIsWritten() {
        Appointment appointment = appointment(AppointmentStatus.dang_kham, 3);
        ExamRecord record = emptyRecord();
        record.setNote("  Bệnh nhân sợ đau ");

        assertEquals(ResponseCode.EXAM_NOT_EMPTY, codeOf(AppointmentStatus.da_den));
        assertEquals(AppointmentStatus.dang_kham, appointment.getStatus());
    }

    @Test
    void cannotReturnToTheQueueOnceADiagnosisOrToothIsRecorded() {
        Appointment appointment = appointment(AppointmentStatus.dang_kham, 3);
        // appointment() đã đặt chẩn đoán
        assertEquals(ResponseCode.EXAM_NOT_EMPTY, codeOf(AppointmentStatus.da_den));

        emptyRecord();
        when(toothRecordRepository.findByExamRecord_ExamRecordIdOrderByToothNumber(any()))
                .thenReturn(List.of(new ToothRecord()));
        assertEquals(ResponseCode.EXAM_NOT_EMPTY, codeOf(AppointmentStatus.da_den));
        assertEquals(AppointmentStatus.dang_kham, appointment.getStatus());
    }

    @Test
    void cannotReturnToTheQueueOnceAServiceIsSettled() {
        Appointment appointment = appointment(AppointmentStatus.dang_kham, 3);
        emptyRecord();
        AppointmentDetail done = new AppointmentDetail();
        done.setStatus(DetailStatus.da_thuc_hien);
        when(appointmentDetailRepository.findWithServiceByAppointments(any())).thenReturn(List.of(done));

        assertEquals(ResponseCode.EXAM_NOT_EMPTY, codeOf(AppointmentStatus.da_den));
        assertEquals(AppointmentStatus.dang_kham, appointment.getStatus());
    }

    @Test
    void returningLetsTheDoctorStartAgain() {
        Appointment appointment = appointment(AppointmentStatus.dang_kham, 3);
        emptyRecord();

        service.changeStatus(1, AppointmentStatus.da_den, DOCTOR);
        assertEquals("dang_kham", service.changeStatus(1, AppointmentStatus.dang_kham, DOCTOR).getStatus());
        assertEquals(AppointmentStatus.dang_kham, appointment.getStatus());
    }

    @Test
    void cannotStartWhileAnotherExamIsInProgress() {
        Appointment appointment = appointment(AppointmentStatus.da_den, 3);
        when(appointmentRepository.countByWorkSchedule_Doctor_DoctorIdAndWorkSchedule_WorkDateAndStatus(
                any(), any(), eq(AppointmentStatus.dang_kham))).thenReturn(1L);

        assertEquals(ResponseCode.DOCTOR_BUSY, codeOf(AppointmentStatus.dang_kham));
        assertEquals(AppointmentStatus.da_den, appointment.getStatus());
    }

    @Test
    void cannotCompleteWithoutDiagnosis() {
        Appointment appointment = appointment(AppointmentStatus.dang_kham, 3);
        examRecordRepository.findByAppointment_AppointmentId(1).orElseThrow().setDiagnosis("  ");

        assertEquals(ResponseCode.EXAM_INCOMPLETE, codeOf(AppointmentStatus.hoan_thanh));
        assertEquals(AppointmentStatus.dang_kham, appointment.getStatus());
    }

    @Test
    void cannotCompleteWhileAServiceIsStillOnlyRegistered() {
        Appointment appointment = appointment(AppointmentStatus.dang_kham, 3);
        when(appointmentDetailRepository.countByAppointment_AppointmentIdAndStatus(1, DetailStatus.dang_ky))
                .thenReturn(1L);

        assertEquals(ResponseCode.EXAM_INCOMPLETE, codeOf(AppointmentStatus.hoan_thanh));
        assertEquals(AppointmentStatus.dang_kham, appointment.getStatus());
    }

    @Test
    void hidesAppointmentOfAnotherDoctor() {
        Appointment appointment = appointment(AppointmentStatus.da_den, 999);

        assertEquals(ResponseCode.APPOINTMENT_NOT_FOUND, codeOf(AppointmentStatus.dang_kham));
        assertEquals(AppointmentStatus.da_den, appointment.getStatus());
    }

    @Test
    void rejectsAppointmentWithoutExamRecord() {
        Appointment appointment = appointment(AppointmentStatus.da_den, 3);
        when(examRecordRepository.findByAppointment_AppointmentId(1)).thenReturn(Optional.empty());

        assertEquals(ResponseCode.INVALID_STATUS_TRANSITION, codeOf(AppointmentStatus.dang_kham));
        assertEquals(AppointmentStatus.da_den, appointment.getStatus());
    }
}
