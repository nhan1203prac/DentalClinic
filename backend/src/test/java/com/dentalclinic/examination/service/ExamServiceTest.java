package com.dentalclinic.examination.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.dentalclinic.appointment.dto.MedicalHistoryRequest;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.entity.DetailStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.catalog.entity.ServiceStatus;
import com.dentalclinic.catalog.repository.DentalServiceRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.examination.dto.AppointmentDetailsRequest;
import com.dentalclinic.examination.dto.ExamUpdateRequest;
import com.dentalclinic.examination.dto.ToothChartRequest;
import com.dentalclinic.examination.entity.ToothCondition;
import com.dentalclinic.examination.entity.ToothRecord;
import com.dentalclinic.examination.repository.ToothRecordRepository;
import com.dentalclinic.examination.entity.ExamRecord;
import com.dentalclinic.examination.repository.ExamRecordRepository;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.MedicalHistoryRepository;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.treatment.service.StepProgressService;
import com.dentalclinic.treatment.service.TreatmentPlanService;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.Doctor;

// BR-33, BR-34
class ExamServiceTest {
    private static final UserPrincipal DOCTOR = new UserPrincipal(3, "bs", "bac_si", true);

    private AppointmentDetailRepository detailRepository;
    private ToothRecordRepository toothRecordRepository;
    private DentalServiceRepository dentalServiceRepository;
    private MedicalHistoryRepository medicalHistoryRepository;
    private ExamService service;
    private Appointment appointment;
    private ExamRecord record;
    private AppointmentDetail registered;

    @BeforeEach
    void setUp() {
        ExamRecordRepository examRecordRepository = mock(ExamRecordRepository.class);
        detailRepository = mock(AppointmentDetailRepository.class);
        dentalServiceRepository = mock(DentalServiceRepository.class);
        medicalHistoryRepository = mock(MedicalHistoryRepository.class);
        toothRecordRepository = mock(ToothRecordRepository.class);
        service = new ExamService(examRecordRepository, mock(AppointmentRepository.class), detailRepository,
                dentalServiceRepository, medicalHistoryRepository, mock(PatientRepository.class),
                toothRecordRepository, mock(StepProgressService.class), mock(TreatmentPlanService.class),
                Clock.fixed(Instant.parse("2026-11-30T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh")));

        Account account = new Account();
        account.setAccountId(3);
        Doctor doctor = new Doctor();
        doctor.setAccount(account);
        WorkSchedule schedule = new WorkSchedule();
        schedule.setDoctor(doctor);
        schedule.setWorkDate(LocalDate.of(2026, 11, 30));
        Patient patient = new Patient();
        patient.setPatientId(5);
        appointment = new Appointment();
        appointment.setAppointmentId(1);
        appointment.setPatient(patient);
        appointment.setWorkSchedule(schedule);
        appointment.setAppointmentTime(LocalTime.of(9, 0));
        appointment.setStatus(AppointmentStatus.dang_kham);
        record = new ExamRecord();
        record.setExamRecordId(8);
        record.setAppointment(appointment);
        record.setQueueNumber(1);
        registered = new AppointmentDetail();
        registered.setDetailId(20);
        registered.setAppointment(appointment);
        registered.setDentalService(dentalService(1, ServiceStatus.kich_hoat));

        when(examRecordRepository.findById(8)).thenReturn(Optional.of(record));
        when(examRecordRepository.findByAppointment_AppointmentId(1)).thenReturn(Optional.of(record));
        when(detailRepository.findWithServiceByAppointments(List.of(1))).thenReturn(List.of(registered));
    }

    private static DentalService dentalService(int id, ServiceStatus status) {
        DentalService service = new DentalService();
        service.setServiceId(id);
        service.setServiceName("Dịch vụ " + id);
        service.setStatus(status);
        return service;
    }

    private static AppointmentDetailsRequest request(Integer detailId, Integer serviceId, DetailStatus status,
            Integer tooth) {
        AppointmentDetailsRequest.Item item = new AppointmentDetailsRequest.Item();
        item.setDetailId(detailId);
        item.setServiceId(serviceId);
        item.setStatus(status);
        item.setToothNumber(tooth == null ? null : tooth.shortValue());
        AppointmentDetailsRequest request = new AppointmentDetailsRequest();
        request.setDetails(List.of(item));
        return request;
    }

    private static ResponseCode codeOf(Runnable action) {
        return assertThrows(AppException.class, action::run).getResponseCode();
    }

    @Test
    void savesExamNotesAndClearsBlankFields() {
        record.setNote("cũ");
        ExamUpdateRequest request = new ExamUpdateRequest();
        request.setDiagnosis("  Sâu răng 36  ");
        request.setNote("   ");

        assertEquals("Sâu răng 36", service.update(8, request, DOCTOR).getDiagnosis());
        assertNull(record.getNote());
    }

    @Test
    void correctsNotesOfACompletedExamOnTheSameDay() {
        appointment.setStatus(AppointmentStatus.hoan_thanh);
        registered.setStatus(DetailStatus.da_thuc_hien);
        ExamUpdateRequest notes = new ExamUpdateRequest();
        notes.setDiagnosis("Sâu răng 46");

        assertEquals("Sâu răng 46", service.update(8, notes, DOCTOR).getDiagnosis());
        service.saveDetails(1, request(20, null, DetailStatus.da_thuc_hien, 46), DOCTOR);
        assertEquals((short) 46, registered.getToothNumber());

        // đổi kết quả hoặc thêm dịch vụ thì bị chặn
        assertEquals(ResponseCode.BAD_REQUEST,
                codeOf(() -> service.saveDetails(1, request(20, null, DetailStatus.khong_thuc_hien, 46), DOCTOR)));
        assertEquals(ResponseCode.BAD_REQUEST,
                codeOf(() -> service.saveDetails(1, request(null, 1, DetailStatus.da_thuc_hien, 46), DOCTOR)));
        assertEquals(ResponseCode.BAD_REQUEST, codeOf(() -> service.update(8, new ExamUpdateRequest(), DOCTOR)));
    }

    @Test
    void locksACompletedExamAfterTheExamDay() {
        appointment.setStatus(AppointmentStatus.hoan_thanh);
        appointment.getWorkSchedule().setWorkDate(LocalDate.of(2026, 11, 29));

        assertEquals(ResponseCode.EXAM_NOT_EDITABLE,
                codeOf(() -> service.update(8, new ExamUpdateRequest(), DOCTOR)));
    }

    @Test
    void editsOnlyWhileInProgress() {
        for (AppointmentStatus status : List.of(AppointmentStatus.da_den, AppointmentStatus.da_huy)) {
            appointment.setStatus(status);
            assertEquals(ResponseCode.EXAM_NOT_EDITABLE,
                    codeOf(() -> service.update(8, new ExamUpdateRequest(), DOCTOR)));
            assertEquals(ResponseCode.EXAM_NOT_EDITABLE,
                    codeOf(() -> service.saveDetails(1, request(20, null, DetailStatus.da_thuc_hien, null), DOCTOR)));
        }
        // vẫn xem được sau khi hoàn thành
        appointment.setStatus(AppointmentStatus.hoan_thanh);
        assertEquals("hoan_thanh", service.get(8, DOCTOR).getStatus());
    }

    @Test
    void hidesRecordOfAnotherDoctor() {
        UserPrincipal other = new UserPrincipal(99, "bs2", "bac_si", true);

        assertEquals(ResponseCode.EXAM_RECORD_NOT_FOUND, codeOf(() -> service.get(8, other)));
        assertEquals(ResponseCode.EXAM_RECORD_NOT_FOUND,
                codeOf(() -> service.saveDetails(1, request(20, null, DetailStatus.da_thuc_hien, null), other)));
    }

    @Test
    void finalizesRegisteredService() {
        service.saveDetails(1, request(20, null, DetailStatus.khong_thuc_hien, null), DOCTOR);

        assertEquals(DetailStatus.khong_thuc_hien, registered.getStatus());
        verify(detailRepository, never()).save(any());
    }

    @Test
    void addsExtraServiceWithToothNumber() {
        when(dentalServiceRepository.findById(2)).thenReturn(Optional.of(dentalService(2, ServiceStatus.kich_hoat)));

        service.saveDetails(1, request(null, 2, DetailStatus.da_thuc_hien, 36), DOCTOR);

        ArgumentCaptor<AppointmentDetail> saved = ArgumentCaptor.forClass(AppointmentDetail.class);
        verify(detailRepository).save(saved.capture());
        assertEquals((short) 36, saved.getValue().getToothNumber());
        assertEquals(DetailStatus.da_thuc_hien, saved.getValue().getStatus());
    }

    @Test
    void rejectsInvalidDetailInput() {
        when(dentalServiceRepository.findById(3)).thenReturn(Optional.of(dentalService(3, ServiceStatus.ngung)));

        assertEquals(ResponseCode.BAD_REQUEST,
                codeOf(() -> service.saveDetails(1, request(999, null, DetailStatus.da_thuc_hien, null), DOCTOR)));
        assertEquals(ResponseCode.BAD_REQUEST,
                codeOf(() -> service.saveDetails(1, request(null, 2, DetailStatus.dang_ky, null), DOCTOR)));
        assertEquals(ResponseCode.SERVICE_NOT_FOUND,
                codeOf(() -> service.saveDetails(1, request(null, 3, DetailStatus.da_thuc_hien, null), DOCTOR)));
        for (int tooth : new int[] {10, 19, 40, 49, 55}) {
            assertEquals(ResponseCode.BAD_REQUEST,
                    codeOf(() -> service.saveDetails(1, request(20, null, DetailStatus.da_thuc_hien, tooth), DOCTOR)),
                    "răng " + tooth);
        }
        verify(detailRepository, never()).save(any());
    }

    private ToothRecord tooth(int number, ToothCondition condition, ExamRecord owner) {
        ToothRecord tooth = new ToothRecord();
        tooth.setExamRecord(owner);
        tooth.setToothNumber((short) number);
        tooth.setCondition(condition);
        return tooth;
    }

    private static ToothChartRequest chart(Object... pairs) {
        List<ToothChartRequest.Item> items = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            ToothChartRequest.Item item = new ToothChartRequest.Item();
            item.setToothNumber(((Integer) pairs[i]).shortValue());
            item.setCondition((ToothCondition) pairs[i + 1]);
            items.add(item);
        }
        ToothChartRequest request = new ToothChartRequest();
        request.setTeeth(items);
        return request;
    }

    @Test
    void replacesToothMarksOfThisVisit() {
        ToothRecord kept = tooth(36, ToothCondition.sau_rang, record);
        ToothRecord removed = tooth(11, ToothCondition.can_nho, record);
        when(toothRecordRepository.findByExamRecord_ExamRecordIdOrderByToothNumber(8)).thenReturn(List.of(removed, kept));

        service.saveTeeth(8, chart(36, ToothCondition.da_tram, 48, ToothCondition.mat_rang), DOCTOR);

        assertEquals(ToothCondition.da_tram, kept.getCondition());
        verify(toothRecordRepository).delete(removed);
        ArgumentCaptor<ToothRecord> saved = ArgumentCaptor.forClass(ToothRecord.class);
        verify(toothRecordRepository).save(saved.capture());
        assertEquals((short) 48, saved.getValue().getToothNumber());
    }

    @Test
    void rejectsInvalidToothChart() {
        assertEquals(ResponseCode.BAD_REQUEST,
                codeOf(() -> service.saveTeeth(8, chart(30, ToothCondition.sau_rang), DOCTOR)));
        assertEquals(ResponseCode.BAD_REQUEST, codeOf(() -> service.saveTeeth(8,
                chart(36, ToothCondition.sau_rang, 36, ToothCondition.da_tram), DOCTOR)));
        appointment.setStatus(AppointmentStatus.da_huy);
        assertEquals(ResponseCode.EXAM_NOT_EDITABLE, codeOf(() -> service.saveTeeth(8, chart(), DOCTOR)));
        verify(toothRecordRepository, never()).save(any());
        verify(toothRecordRepository, never()).delete(any());
    }

    @Test
    void showsLatestEarlierStatePerTooth() {
        // truy vấn trả lần khám gần nhất trước
        ToothRecord newer = tooth(36, ToothCondition.da_tram, record);
        ToothRecord older = tooth(36, ToothCondition.sau_rang, record);
        ToothRecord other = tooth(11, ToothCondition.boc_su, record);
        when(toothRecordRepository.findEarlier(5, LocalDate.of(2026, 11, 30), LocalTime.of(9, 0)))
                .thenReturn(List.of(newer, older, other));

        var previous = service.get(8, DOCTOR).getPreviousTeeth();

        assertEquals(List.of((short) 11, (short) 36), previous.stream().map(t -> t.getToothNumber()).toList());
        assertEquals("da_tram", previous.get(1).getCondition());
    }

    @Test
    void addsHistoryOnlyForPatientBeingExamined() {
        assertEquals(ResponseCode.PATIENT_NOT_FOUND,
                codeOf(() -> service.addHistory(5, new MedicalHistoryRequest(), DOCTOR)));
        verify(medicalHistoryRepository, never()).save(any());
    }
}
