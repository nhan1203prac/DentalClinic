package com.dentalclinic.patient.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.entity.AppointmentType;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.examination.entity.ExamRecord;
import com.dentalclinic.examination.entity.ToothCondition;
import com.dentalclinic.examination.entity.ToothRecord;
import com.dentalclinic.examination.repository.ExamRecordRepository;
import com.dentalclinic.examination.repository.ToothRecordRepository;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.MedicalHistoryRepository;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.treatment.service.TreatmentPlanService;

class PatientRecordServiceTest {
    private ToothRecordRepository toothRecordRepository;
    private ExamRecordRepository examRecordRepository;
    private PatientRecordService service;
    private ExamRecord newer;
    private ExamRecord older;

    @BeforeEach
    void setUp() {
        PatientRepository patientRepository = mock(PatientRepository.class);
        examRecordRepository = mock(ExamRecordRepository.class);
        toothRecordRepository = mock(ToothRecordRepository.class);
        service = new PatientRecordService(patientRepository, mock(MedicalHistoryRepository.class), examRecordRepository,
                toothRecordRepository, mock(AppointmentDetailRepository.class), mock(TreatmentPlanService.class),
                mock(AppointmentRepository.class), java.time.Clock.systemDefaultZone());

        Account owner = new Account();
        owner.setAccountId(10);
        Patient patient = new Patient();
        patient.setPatientId(5);
        patient.setAccount(owner);
        newer = record(8, patient, LocalDate.of(2026, 12, 5));
        older = record(7, patient, LocalDate.of(2026, 11, 20));
        when(patientRepository.findById(5)).thenReturn(Optional.of(patient));
        when(examRecordRepository.findByPatientAndStatus(5, AppointmentStatus.hoan_thanh)).thenReturn(List.of(newer, older));
    }

    private static ExamRecord record(int id, Patient patient, LocalDate date) {
        Doctor doctor = new Doctor();
        doctor.setDoctorId(1);
        doctor.setFullName("Lê An");
        WorkSchedule schedule = new WorkSchedule();
        schedule.setDoctor(doctor);
        schedule.setWorkDate(date);
        Appointment appointment = new Appointment();
        appointment.setAppointmentId(id);
        appointment.setPatient(patient);
        appointment.setWorkSchedule(schedule);
        appointment.setAppointmentTime(LocalTime.of(9, 0));
        appointment.setAppointmentType(AppointmentType.kham_moi);
        ExamRecord record = new ExamRecord();
        record.setExamRecordId(id);
        record.setAppointment(appointment);
        return record;
    }

    private static ToothRecord tooth(ExamRecord record, int number, ToothCondition condition) {
        ToothRecord tooth = new ToothRecord();
        tooth.setExamRecord(record);
        tooth.setToothNumber((short) number);
        tooth.setCondition(condition);
        return tooth;
    }

    private static ResponseCode codeOf(Runnable action) {
        return assertThrows(AppException.class, action::run).getResponseCode();
    }

    @Test
    void patientSeesOnlyOwnRecordsButStaffAndDoctorSeeAll() {
        UserPrincipal owner = new UserPrincipal(10, "bn", "benh_nhan", true);
        UserPrincipal stranger = new UserPrincipal(11, "bn2", "benh_nhan", true);

        assertEquals(5, service.get(5, owner).getPatientId());
        assertEquals(ResponseCode.PATIENT_NOT_FOUND, codeOf(() -> service.get(5, stranger)));
        assertEquals(5, service.get(5, new UserPrincipal(2, "nv", "nhan_vien", true)).getPatientId());
        assertEquals(5, service.get(5, new UserPrincipal(3, "bs", "bac_si", true)).getPatientId());
        assertEquals(5, service.get(5, new UserPrincipal(1, "admin", "chu_phong_kham", true)).getPatientId());
        assertEquals(ResponseCode.PATIENT_NOT_FOUND, codeOf(() -> service.get(404, owner)));
    }

    @Test
    void currentTeethTakeLatestRecordOfEachTooth() {
        when(toothRecordRepository.findByExamRecord_ExamRecordIdInOrderByToothNumber(any())).thenReturn(List.of(
                tooth(older, 11, ToothCondition.boc_su), tooth(older, 36, ToothCondition.sau_rang),
                tooth(newer, 36, ToothCondition.da_tram)));

        var record = service.get(5, new UserPrincipal(10, "bn", "benh_nhan", true));

        assertEquals(List.of(8, 7), record.getVisits().stream().map(v -> v.getExamRecordId()).toList());
        assertEquals(List.of((short) 11, (short) 36), record.getCurrentTeeth().stream().map(t -> t.getToothNumber()).toList());
        var tooth36 = record.getCurrentTeeth().get(1);
        assertEquals("da_tram", tooth36.getCondition());
        assertEquals(LocalDate.of(2026, 12, 5), tooth36.getExamDate());
        assertEquals(1, record.getVisits().get(0).getTeeth().size());
        assertEquals(2, record.getVisits().get(1).getTeeth().size());
    }
}
