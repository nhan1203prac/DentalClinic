package com.dentalclinic.patient.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.examination.dto.ExamDto;
import com.dentalclinic.examination.entity.ExamRecord;
import com.dentalclinic.examination.entity.ToothRecord;
import com.dentalclinic.examination.repository.ExamRecordRepository;
import com.dentalclinic.examination.repository.ToothRecordRepository;
import com.dentalclinic.patient.dto.PatientRecordDto;
import com.dentalclinic.patient.entity.MedicalHistory;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.MedicalHistoryRepository;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.treatment.service.TreatmentPlanService;

// Hồ sơ khám bệnh tổng hợp: thông tin, tiền sử, các lần khám đã hoàn thành, sơ đồ răng, lộ trình
@Service
@RequiredArgsConstructor
public class PatientRecordService {
    private final PatientRepository patientRepository;
    private final MedicalHistoryRepository medicalHistoryRepository;
    private final ExamRecordRepository examRecordRepository;
    private final ToothRecordRepository toothRecordRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final TreatmentPlanService treatmentPlanService;
    private final AppointmentRepository appointmentRepository;
    private final Clock clock;

    // Bệnh nhân chỉ xem người khám thuộc tài khoản của mình; nhân viên, bác sĩ và chủ phòng khám xem được mọi hồ sơ.
    // Hồ sơ của người khác cũng báo "không tìm thấy" để không lộ hồ sơ nào tồn tại.
    @Transactional(readOnly = true)
    public PatientRecordDto get(Integer patientId, UserPrincipal user) {
        Patient patient = patientRepository.findById(patientId)
                .filter(p -> canView(p, user))
                .orElseThrow(() -> new AppException(ResponseCode.PATIENT_NOT_FOUND));

        // Chỉ lần đã hoàn thành: lịch hủy, vắng mặt hoặc đang khám dở chưa có kết luận
        List<ExamRecord> records = examRecordRepository.findByPatientAndStatus(patientId, AppointmentStatus.hoan_thanh);
        List<Integer> recordIds = records.stream().map(ExamRecord::getExamRecordId).toList();
        List<Integer> appointmentIds = records.stream().map(r -> r.getAppointment().getAppointmentId()).toList();

        Map<Integer, List<ToothRecord>> teeth = recordIds.isEmpty() ? Map.of()
                : toothRecordRepository.findByExamRecord_ExamRecordIdInOrderByToothNumber(recordIds).stream()
                        .collect(Collectors.groupingBy(t -> t.getExamRecord().getExamRecordId()));
        Map<Integer, List<AppointmentDetail>> details = appointmentIds.isEmpty() ? Map.of()
                : appointmentDetailRepository.findWithServiceByAppointments(appointmentIds).stream()
                        .collect(Collectors.groupingBy(d -> d.getAppointment().getAppointmentId()));

        List<PatientRecordDto.Visit> visits = records.stream()
                .map(r -> toVisit(r, teeth.getOrDefault(r.getExamRecordId(), List.of()),
                        details.getOrDefault(r.getAppointment().getAppointmentId(), List.of())))
                .toList();
        return new PatientRecordDto(patient.getPatientId(), patient.getFullName(), patient.getDateOfBirth(),
                patient.getGender(), patient.getAddress(), historiesOf(patientId), visits,
                currentTeeth(records, teeth), treatmentPlanService.plansOf(patientId), upcomingOf(patientId));
    }

    private List<PatientRecordDto.Upcoming> upcomingOf(Integer patientId) {
        List<Appointment> upcoming = appointmentRepository.findUpcomingByPatient(patientId,
                List.of(AppointmentStatus.da_dat, AppointmentStatus.da_den), LocalDate.now(clock));
        if (upcoming.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<String>> services = appointmentDetailRepository
                .findWithServiceByAppointments(upcoming.stream().map(Appointment::getAppointmentId).toList()).stream()
                .collect(Collectors.groupingBy(d -> d.getAppointment().getAppointmentId(),
                        Collectors.mapping(d -> d.getDentalService().getServiceName(), Collectors.toList())));
        return upcoming.stream()
                .map(a -> new PatientRecordDto.Upcoming(a.getAppointmentId(), a.getWorkSchedule().getWorkDate(),
                        a.getAppointmentTime(), a.getStatus().name(), a.getAppointmentType().name(),
                        a.getWorkSchedule().getDoctor().getDoctorId(), a.getWorkSchedule().getDoctor().getFullName(),
                        a.getReason(), services.getOrDefault(a.getAppointmentId(), List.of())))
                .toList();
    }

    private static boolean canView(Patient patient, UserPrincipal user) {
        if (Role.benh_nhan.name().equals(user.getRole())) {
            return patient.getAccount().getAccountId().equals(user.getAccountId());
        }
        // nhân viên, bác sĩ và chủ phòng khám (chỉ xem) xem được mọi hồ sơ
        return Role.nhan_vien.name().equals(user.getRole()) || Role.bac_si.name().equals(user.getRole())
                || Role.chu_phong_kham.name().equals(user.getRole());
    }

    private List<ExamDto.History> historiesOf(Integer patientId) {
        return medicalHistoryRepository.findByPatient_PatientIdInOrderByHistoryId(List.of(patientId)).stream()
                .map(PatientRecordService::toDto)
                .toList();
    }

    // records xếp lần gần nhất trước, nên ghi nhận đầu tiên của mỗi răng là mới nhất
    private static List<ExamDto.PreviousTooth> currentTeeth(List<ExamRecord> records,
            Map<Integer, List<ToothRecord>> teeth) {
        Map<Short, ExamDto.PreviousTooth> latest = new LinkedHashMap<>();
        for (ExamRecord record : records) {
            for (ToothRecord t : teeth.getOrDefault(record.getExamRecordId(), List.of())) {
                latest.putIfAbsent(t.getToothNumber(), new ExamDto.PreviousTooth(t.getToothNumber(),
                        t.getCondition().name(), t.getNote(), record.getAppointment().getWorkSchedule().getWorkDate()));
            }
        }
        return latest.values().stream().sorted(Comparator.comparing(ExamDto.PreviousTooth::getToothNumber)).toList();
    }

    private static PatientRecordDto.Visit toVisit(ExamRecord r, Collection<ToothRecord> teeth,
            Collection<AppointmentDetail> details) {
        Appointment a = r.getAppointment();
        var doctor = a.getWorkSchedule().getDoctor();
        return new PatientRecordDto.Visit(r.getExamRecordId(), a.getAppointmentId(), a.getWorkSchedule().getWorkDate(),
                a.getAppointmentTime(), a.getAppointmentType().name(), doctor.getDoctorId(), doctor.getFullName(),
                a.getReason(), r.getSymptoms(), r.getDiagnosis(), r.getTreatmentContent(), r.getNote(),
                new ArrayList<>(details.stream()
                        .map(d -> new PatientRecordDto.Service(d.getDentalService().getServiceName(),
                                d.getStatus().name(), d.getToothNumber(), d.getNote(),
                                d.getStep() == null ? null : d.getStep().getStepId()))
                        .toList()),
                teeth.stream().map(t -> new ExamDto.Tooth(t.getToothNumber(), t.getCondition().name(), t.getNote()))
                        .toList());
    }

    private static ExamDto.History toDto(MedicalHistory h) {
        return new ExamDto.History(h.getHistoryId(), h.getHistoryType().name(), h.getHistoryName(), h.getNote(),
                h.getRecordedAt());
    }
}
