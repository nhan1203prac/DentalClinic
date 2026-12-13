package com.dentalclinic.examination.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import com.dentalclinic.examination.dto.ExamDto;
import com.dentalclinic.examination.dto.ExamUpdateRequest;
import com.dentalclinic.examination.dto.ToothChartRequest;
import com.dentalclinic.examination.entity.ExamRecord;
import com.dentalclinic.examination.entity.ToothRecord;
import com.dentalclinic.examination.repository.ExamRecordRepository;
import com.dentalclinic.examination.repository.ToothRecordRepository;
import com.dentalclinic.patient.entity.MedicalHistory;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.MedicalHistoryRepository;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.service.StepProgressService;
import com.dentalclinic.treatment.service.TreatmentPlanService;

// Màn khám của bác sĩ (BR-33, BR-34). Bác sĩ chỉ xem hồ sơ lượt của mình; sửa đầy đủ khi lượt đang khám,
// sau khi hoàn thành chỉ sửa được phần ghi chép trong ngày khám.
@Slf4j
@Service
@RequiredArgsConstructor
public class ExamService {
    private final ExamRecordRepository examRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final DentalServiceRepository dentalServiceRepository;
    private final MedicalHistoryRepository medicalHistoryRepository;
    private final PatientRepository patientRepository;
    private final ToothRecordRepository toothRecordRepository;
    private final StepProgressService stepProgressService;
    private final TreatmentPlanService treatmentPlanService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ExamDto get(Integer examRecordId, UserPrincipal user) {
        return toDto(findOwnRecord(examRecordId, user));
    }

    @Transactional
    public ExamDto update(Integer examRecordId, ExamUpdateRequest request, UserPrincipal user) {
        ExamRecord record = findOwnRecord(examRecordId, user);
        checkWritable(record, user);
        // Đã hoàn thành thì hồ sơ phải luôn còn chẩn đoán
        if (record.getAppointment().getStatus() == AppointmentStatus.hoan_thanh
                && blankToNull(request.getDiagnosis()) == null) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Hồ sơ đã hoàn thành không được bỏ trống chẩn đoán");
        }
        record.setSymptoms(blankToNull(request.getSymptoms()));
        record.setDiagnosis(blankToNull(request.getDiagnosis()));
        record.setTreatmentContent(blankToNull(request.getTreatmentContent()));
        record.setNote(blankToNull(request.getNote()));
        return toDto(record);
    }

    // BR-34: bác sĩ quyết định dịch vụ cuối cùng. Dòng không gửi lên giữ nguyên, không xóa dòng nào:
    // dịch vụ không làm thì chuyển khong_thuc_hien để còn dấu vết.
    @Transactional
    public ExamDto saveDetails(Integer appointmentId, AppointmentDetailsRequest request, UserPrincipal user) {
        ExamRecord record = examRecordRepository.findByAppointment_AppointmentId(appointmentId)
                .filter(r -> isOwn(r.getAppointment(), user))
                .orElseThrow(() -> new AppException(ResponseCode.EXAM_RECORD_NOT_FOUND));
        Appointment appointment = record.getAppointment();
        checkWritable(record, user);
        boolean correcting = appointment.getStatus() == AppointmentStatus.hoan_thanh;

        List<AppointmentDetail> current = new ArrayList<>(detailsOf(appointmentId));
        Map<Integer, AppointmentDetail> existing = current.stream()
                .collect(Collectors.toMap(AppointmentDetail::getDetailId, Function.identity()));
        for (AppointmentDetailsRequest.Item item : request.getDetails()) {
            checkTooth(item.getToothNumber());
            AppointmentDetail detail;
            if (item.getDetailId() != null) {
                detail = existing.get(item.getDetailId());
                if (detail == null) {
                    throw new AppException(ResponseCode.BAD_REQUEST, "Dòng dịch vụ không thuộc lượt khám này");
                }
                if (correcting) {
                    checkOnlyNotes(detail, item);
                }
            } else if (correcting) {
                throw new AppException(ResponseCode.BAD_REQUEST, "Lượt đã hoàn thành không thêm được dịch vụ");
            } else {
                detail = newDetail(appointment, item);
            }
            if (correcting) {
                detail.setToothNumber(item.getToothNumber());
                detail.setNote(blankToNull(item.getNote()));
                continue;
            }
            linkStep(detail, item.getStepId(), appointment, current);
            detail.setStatus(item.getStatus());
            detail.setToothNumber(item.getToothNumber());
            detail.setNote(blankToNull(item.getNote()));
            if (item.getDetailId() == null) {
                appointmentDetailRepository.save(detail);
                current.add(detail);
            }
            stepProgressService.sync(detail);
        }
        return toDto(record);
    }

    // BR-33: mỗi răng một dòng mỗi lần khám. Chỉ lưu răng được đánh dấu; khi lượt còn đang khám thì bỏ đánh dấu được
    @Transactional
    public ExamDto saveTeeth(Integer examRecordId, ToothChartRequest request, UserPrincipal user) {
        ExamRecord record = findOwnRecord(examRecordId, user);
        checkWritable(record, user);

        Map<Short, ToothChartRequest.Item> wanted = new LinkedHashMap<>();
        for (ToothChartRequest.Item item : request.getTeeth()) {
            checkTooth(item.getToothNumber());
            if (wanted.put(item.getToothNumber(), item) != null) {
                throw new AppException(ResponseCode.BAD_REQUEST, "Răng " + item.getToothNumber() + " bị gửi hai lần");
            }
        }

        // Sửa dòng đã có thay vì xóa rồi thêm lại, để không đụng ràng buộc duy nhất (hồ sơ, số răng)
        for (ToothRecord tooth : teethOf(examRecordId)) {
            ToothChartRequest.Item item = wanted.remove(tooth.getToothNumber());
            if (item == null) {
                toothRecordRepository.delete(tooth);
            } else {
                apply(tooth, item);
            }
        }
        for (ToothChartRequest.Item item : wanted.values()) {
            ToothRecord tooth = new ToothRecord();
            tooth.setExamRecord(record);
            tooth.setToothNumber(item.getToothNumber());
            apply(tooth, item);
            toothRecordRepository.save(tooth);
        }
        return toDto(record);
    }

    private static void apply(ToothRecord tooth, ToothChartRequest.Item item) {
        tooth.setCondition(item.getCondition());
        tooth.setNote(blankToNull(item.getNote()));
    }

    private List<ToothRecord> teethOf(Integer examRecordId) {
        return toothRecordRepository.findByExamRecord_ExamRecordIdOrderByToothNumber(examRecordId);
    }

    // Tình trạng mới nhất của từng răng trước lần khám này (danh sách đầu vào đã xếp lần gần nhất đứng đầu)
    private List<ExamDto.PreviousTooth> previousTeethOf(Appointment appointment) {
        Map<Short, ToothRecord> latest = new LinkedHashMap<>();
        toothRecordRepository.findEarlier(appointment.getPatient().getPatientId(),
                        appointment.getWorkSchedule().getWorkDate(), appointment.getAppointmentTime())
                .forEach(t -> latest.putIfAbsent(t.getToothNumber(), t));
        return latest.values().stream()
                .sorted(Comparator.comparing(ToothRecord::getToothNumber))
                .map(t -> new ExamDto.PreviousTooth(t.getToothNumber(), t.getCondition().name(), t.getNote(),
                        t.getExamRecord().getAppointment().getWorkSchedule().getWorkDate()))
                .toList();
    }

    // BR-33: bổ sung tiền sử cho người đang được chính bác sĩ này khám; chỉ thêm, không sửa mục cũ
    @Transactional
    public ExamDto.History addHistory(Integer patientId, MedicalHistoryRequest request, UserPrincipal user) {
        if (!appointmentRepository.existsByPatient_PatientIdAndWorkSchedule_Doctor_Account_AccountIdAndStatus(
                patientId, user.getAccountId(), AppointmentStatus.dang_kham)) {
            throw new AppException(ResponseCode.PATIENT_NOT_FOUND);
        }
        Patient patient = patientRepository.getReferenceById(patientId);
        MedicalHistory history = new MedicalHistory();
        history.setPatient(patient);
        history.setHistoryType(request.getHistoryType());
        history.setHistoryName(request.getHistoryName().trim());
        history.setNote(blankToNull(request.getNote()));
        return toDto(medicalHistoryRepository.save(history));
    }

    // Dòng đã gắn bước thì không chuyển sang bước khác; làm nhầm thì chọn "không thực hiện"
    private void linkStep(AppointmentDetail detail, Integer stepId, Appointment appointment,
            List<AppointmentDetail> current) {
        if (stepId == null) {
            return;
        }
        if (detail.getStep() == null) {
            detail.setStep(stepProgressService.findForLinking(stepId, appointment, current));
        } else if (!detail.getStep().getStepId().equals(stepId)) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Dòng dịch vụ đã gắn với bước khác");
        }
    }

    // Dịch vụ phát sinh phải còn áp dụng và đã được quyết định làm hay không
    private AppointmentDetail newDetail(Appointment appointment, AppointmentDetailsRequest.Item item) {
        // làm một bước mà không chọn dịch vụ thì lấy dịch vụ dự kiến của bước
        Integer serviceId = item.getServiceId() != null ? item.getServiceId()
                : stepProgressService.plannedServiceId(item.getStepId(), appointment);
        if (serviceId == null) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Chưa chọn dịch vụ");
        }
        if (item.getStatus() == DetailStatus.dang_ky) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Dịch vụ phát sinh phải chọn thực hiện hoặc không");
        }
        DentalService service = dentalServiceRepository.findById(serviceId)
                .filter(s -> s.getStatus() == ServiceStatus.kich_hoat)
                .orElseThrow(() -> new AppException(ResponseCode.SERVICE_NOT_FOUND));
        AppointmentDetail detail = new AppointmentDetail();
        detail.setAppointment(appointment);
        detail.setDentalService(service);
        return detail;
    }

    // Lượt của bác sĩ khác cũng báo "không tìm thấy" để không lộ hồ sơ nào tồn tại
    private ExamRecord findOwnRecord(Integer examRecordId, UserPrincipal user) {
        return examRecordRepository.findById(examRecordId)
                .filter(r -> isOwn(r.getAppointment(), user))
                .orElseThrow(() -> new AppException(ResponseCode.EXAM_RECORD_NOT_FOUND));
    }

    private static boolean isOwn(Appointment appointment, UserPrincipal user) {
        return appointment.getWorkSchedule().getDoctor().getAccount().getAccountId().equals(user.getAccountId());
    }

    private void checkWritable(ExamRecord record, UserPrincipal user) {
        Appointment appointment = record.getAppointment();
        if (appointment.getStatus() == AppointmentStatus.dang_kham) {
            return;
        }
        if (!isCorrectable(appointment)) {
            throw new AppException(ResponseCode.EXAM_NOT_EDITABLE);
        }
        // CSDL không lưu lịch sử sửa nên ghi log
        log.info("Sửa hồ sơ khám {} sau khi hoàn thành, tài khoản {}", record.getExamRecordId(), user.getAccountId());
    }

    // BR-33: hồ sơ đã hoàn thành chỉ sửa được trong ngày khám
    private boolean isCorrectable(Appointment appointment) {
        return appointment.getStatus() == AppointmentStatus.hoan_thanh
                && appointment.getWorkSchedule().getWorkDate().equals(LocalDate.now(clock));
    }

    // Kết quả và bước ảnh hưởng tới lộ trình, thống kê nên không đổi sau khi hoàn thành
    private static void checkOnlyNotes(AppointmentDetail detail, AppointmentDetailsRequest.Item item) {
        Integer stepId = stepIdOf(detail.getStep());
        if (item.getStatus() != detail.getStatus()
                || (item.getStepId() != null && !Objects.equals(item.getStepId(), stepId))) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Lượt đã hoàn thành chỉ sửa được số răng và ghi chú dịch vụ");
        }
    }

    // Ký hiệu FDI của răng vĩnh viễn: hàng chục 1–4 (cung hàm), hàng đơn vị 1–8
    private static void checkTooth(Short tooth) {
        if (tooth != null && (tooth < 11 || tooth > 48 || tooth % 10 < 1 || tooth % 10 > 8)) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Số răng không đúng ký hiệu FDI: " + tooth);
        }
    }

    private List<AppointmentDetail> detailsOf(Integer appointmentId) {
        return appointmentDetailRepository.findWithServiceByAppointments(List.of(appointmentId));
    }

    private ExamDto toDto(ExamRecord record) {
        Appointment a = record.getAppointment();
        Patient p = a.getPatient();
        List<ExamDto.History> histories = medicalHistoryRepository
                .findByPatient_PatientIdInOrderByHistoryId(List.of(p.getPatientId())).stream()
                .map(ExamService::toDto)
                .toList();
        List<ExamDto.Detail> details = detailsOf(a.getAppointmentId()).stream()
                .map(d -> new ExamDto.Detail(d.getDetailId(), d.getDentalService().getServiceId(),
                        d.getDentalService().getServiceName(), d.getStatus().name(), d.getToothNumber(), d.getNote(),
                        stepIdOf(d.getStep())))
                .toList();
        List<ExamDto.Tooth> teeth = teethOf(record.getExamRecordId()).stream()
                .map(t -> new ExamDto.Tooth(t.getToothNumber(), t.getCondition().name(), t.getNote()))
                .toList();
        return new ExamDto(record.getExamRecordId(), a.getAppointmentId(), record.getQueueNumber(),
                a.getWorkSchedule().getWorkDate(), a.getAppointmentTime(), a.getStatus().name(),
                isCorrectable(a), a.getReason(),
                p.getPatientId(), p.getFullName(), p.getDateOfBirth(), p.getGender(), p.getAddress(), histories,
                record.getSymptoms(), record.getDiagnosis(), record.getTreatmentContent(), record.getNote(), details,
                teeth, previousTeethOf(a), treatmentPlanService.plansOf(p.getPatientId()));
    }

    private static ExamDto.History toDto(MedicalHistory h) {
        return new ExamDto.History(h.getHistoryId(), h.getHistoryType().name(), h.getHistoryName(), h.getNote(),
                h.getRecordedAt());
    }

    private static Integer stepIdOf(TreatmentStep step) {
        return step == null ? null : step.getStepId();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
