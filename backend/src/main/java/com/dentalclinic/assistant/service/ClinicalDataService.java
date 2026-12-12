package com.dentalclinic.assistant.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.examination.entity.ExamRecord;
import com.dentalclinic.examination.repository.ExamRecordRepository;
import com.dentalclinic.patient.dto.PatientRecordDto;
import com.dentalclinic.patient.service.PatientRecordService;
import com.dentalclinic.security.UserPrincipal;

// Backend tự gom dữ liệu bệnh nhân để đưa vào prompt (requirements 4.5), AI không tự gọi công cụ nào.
// Tách riêng thành bean có @Transactional để đọc xong rồi mới gọi Gemini, không giữ kết nối CSDL lúc chờ.
// Không đưa họ tên, địa chỉ, số điện thoại sang Gemini: chỉ giới tính, tuổi và nội dung chuyên môn
@Service
@RequiredArgsConstructor
public class ClinicalDataService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    // requirements 4.5: 5 hồ sơ khám gần nhất
    private static final int RECENT_VISITS = 5;
    // Phân tích chỉ cần chẩn đoán của vài lần gần nhất
    private static final int ANALYSIS_VISITS = 3;
    private static final int MAX_FIELD = 500;

    // patientName dùng cho tiêu đề hội thoại, không gửi cho Gemini
    public record Context(Integer patientId, String patientName, String summaryData, String analysisData) {
    }

    private final AppointmentRepository appointmentRepository;
    private final ExamRecordRepository examRecordRepository;
    private final PatientRecordService patientRecordService;
    private final Clock clock;

    // BR-60: chỉ bác sĩ đang khám bệnh nhân này (lượt ở trạng thái dang_kham). Lượt của bác sĩ khác cũng báo
    // "không tìm thấy" để không lộ lịch hẹn nào tồn tại
    @Transactional(readOnly = true)
    public Context load(Integer appointmentId, UserPrincipal user) {
        if (!Role.bac_si.name().equals(user.getRole())) {
            throw new AppException(ResponseCode.FORBIDDEN);
        }
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .filter(a -> a.getWorkSchedule().getDoctor().getAccount().getAccountId().equals(user.getAccountId()))
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        if (appointment.getStatus() != AppointmentStatus.dang_kham) {
            throw new AppException(ResponseCode.ASSISTANT_NOT_EXAMINING);
        }
        PatientRecordDto record = patientRecordService.get(appointment.getPatient().getPatientId(), user);
        ExamRecord current = examRecordRepository.findByAppointment_AppointmentId(appointmentId).orElse(null);

        String basic = basicInfo(record);
        String histories = histories(record);
        String currentVisit = currentVisit(appointment, current);
        String summary = String.join("\n\n", basic, histories, currentVisit, visits(record, RECENT_VISITS, true),
                teeth(record), plans(record));
        String analysis = String.join("\n\n", basic, histories, currentVisit, visits(record, ANALYSIS_VISITS, false));
        return new Context(record.getPatientId(), record.getFullName(), summary, analysis);
    }

    private String basicInfo(PatientRecordDto record) {
        String age = record.getDateOfBirth() == null ? "chưa rõ tuổi"
                : Period.between(record.getDateOfBirth(), LocalDate.now(clock)).getYears() + " tuổi";
        return "Bệnh nhân: giới tính " + clean(record.getGender(), "chưa rõ") + ", " + age;
    }

    private String histories(PatientRecordDto record) {
        if (record.getMedicalHistories().isEmpty()) {
            return "Tiền sử: chưa ghi nhận";
        }
        return "Tiền sử:\n" + record.getMedicalHistories().stream()
                .map(h -> "- [" + h.getHistoryType() + "] " + clean(h.getHistoryName(), "")
                        + (h.getNote() == null || h.getNote().isBlank() ? "" : " (" + clean(h.getNote(), "") + ")"))
                .collect(Collectors.joining("\n"));
    }

    // Lý do khám và triệu chứng đã lưu của lượt đang khám (có thể do bệnh nhân tự nhập khi đặt lịch)
    private String currentVisit(Appointment appointment, ExamRecord current) {
        StringBuilder text = new StringBuilder("Lượt khám hiện tại (đang khám):\n- Lý do khám: ")
                .append(clean(appointment.getReason(), "không ghi"));
        if (current != null && current.getSymptoms() != null && !current.getSymptoms().isBlank()) {
            text.append("\n- Triệu chứng đã ghi: ").append(clean(current.getSymptoms(), ""));
        }
        return text.toString();
    }

    private String visits(PatientRecordDto record, int limit, boolean detailed) {
        if (record.getVisits().isEmpty()) {
            return "Các lần khám trước: chưa có";
        }
        // visits đã xếp mới nhất trước
        List<PatientRecordDto.Visit> recent = record.getVisits().stream().limit(limit).toList();
        StringBuilder text = new StringBuilder("Các lần khám trước (mới nhất trước):");
        for (int i = 0; i < recent.size(); i++) {
            PatientRecordDto.Visit v = recent.get(i);
            text.append("\n").append(i + 1).append(". ").append(v.getAppointmentDate().format(DATE))
                    .append(" – Chẩn đoán: ").append(clean(v.getDiagnosis(), "không ghi"));
            if (detailed) {
                text.append("; Lý do: ").append(clean(v.getReason(), "không ghi"))
                        .append("; Triệu chứng: ").append(clean(v.getSymptoms(), "không ghi"))
                        .append("; Điều trị: ").append(clean(v.getTreatmentContent(), "không ghi"))
                        .append("; Ghi chú: ").append(clean(v.getNote(), "không có"))
                        .append("; Dịch vụ: ").append(v.getServices().isEmpty() ? "không có"
                                : v.getServices().stream().map(s -> clean(s.getServiceName(), "")
                                        + (s.getToothNumber() == null ? "" : " (răng " + s.getToothNumber() + ")")
                                        + " – " + s.getStatus()).collect(Collectors.joining(", ")));
            }
        }
        return text.toString();
    }

    private String teeth(PatientRecordDto record) {
        if (record.getCurrentTeeth().isEmpty()) {
            return "Tình trạng răng (lần ghi nhận gần nhất): chưa ghi nhận";
        }
        return "Tình trạng răng (lần ghi nhận gần nhất):\n" + record.getCurrentTeeth().stream()
                .map(t -> "- Răng " + t.getToothNumber() + ": " + t.getCondition()
                        + (t.getNote() == null || t.getNote().isBlank() ? "" : " (" + clean(t.getNote(), "") + ")")
                        + " – ghi nhận " + t.getExamDate().format(DATE))
                .collect(Collectors.joining("\n"));
    }

    // Chỉ các lộ trình đang thực hiện
    private String plans(PatientRecordDto record) {
        List<String> active = record.getPlans().stream()
                .filter(p -> "dang_thuc_hien".equals(p.getStatus()))
                .map(p -> "- " + clean(p.getPlanName(), "") + " (bắt đầu " + p.getStartDate().format(DATE) + "):\n"
                        + p.getSteps().stream()
                                .map(s -> "    + Bước " + s.getStepOrder() + ": " + clean(s.getServiceName(), "")
                                        + (s.getContent() == null || s.getContent().isBlank() ? ""
                                                : " – " + clean(s.getContent(), ""))
                                        + " – " + s.getStatus())
                                .collect(Collectors.joining("\n")))
                .toList();
        return active.isEmpty() ? "Lộ trình đang thực hiện: không có"
                : "Lộ trình đang thực hiện:\n" + String.join("\n", active);
    }

    // Dữ liệu nằm trong thẻ <du_lieu_benh_nhan>: bỏ dấu < > để nội dung hồ sơ không giả được thẻ đóng; cắt ngắn
    static String clean(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        String text = Objects.requireNonNull(value).strip().replaceAll("\\s+", " ").replace('<', '‹').replace('>', '›');
        return text.length() <= MAX_FIELD ? text : text.substring(0, MAX_FIELD) + "…";
    }
}
