package com.dentalclinic.examination.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.entity.DetailStatus;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.examination.dto.QueueItemDto;
import com.dentalclinic.examination.entity.ExamRecord;
import com.dentalclinic.examination.repository.ExamRecordRepository;
import com.dentalclinic.examination.repository.ToothRecordRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.repository.DoctorRepository;

// Hàng chờ của bác sĩ và vòng đời lượt khám (BR-31)
@Service
@RequiredArgsConstructor
public class QueueService {
    // Hàng chờ gồm lượt đang đợi, đang khám và đã xong; chưa tiếp nhận thì chưa vào hàng
    private static final List<AppointmentStatus> QUEUE_STATUSES =
            List.of(AppointmentStatus.da_den, AppointmentStatus.dang_kham, AppointmentStatus.hoan_thanh);

    // BR-31: bác sĩ đi tiếp một bước: da_den -> dang_kham -> hoan_thanh. Riêng dang_kham -> da_den (bấm nhầm người)
    // chỉ được khi hồ sơ còn trống, xử lý riêng ở changeStatus
    private static final Map<AppointmentStatus, AppointmentStatus> DOCTOR_TRANSITIONS = Map.of(
            AppointmentStatus.da_den, AppointmentStatus.dang_kham,
            AppointmentStatus.dang_kham, AppointmentStatus.hoan_thanh);

    private final ExamRecordRepository examRecordRepository;
    private final ToothRecordRepository toothRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final DoctorRepository doctorRepository;
    private final WorkScheduleRepository workScheduleRepository;
    private final Clock clock;

    // Hàng chờ của bác sĩ đang đăng nhập (mặc định hôm nay)
    @Transactional(readOnly = true)
    public List<QueueItemDto> myQueue(LocalDate date, UserPrincipal user) {
        Doctor doctor = doctorRepository.findByAccount_AccountId(user.getAccountId())
                .orElseThrow(() -> new AppException(ResponseCode.DOCTOR_NOT_FOUND));
        List<ExamRecord> records = examRecordRepository.findQueue(doctor.getDoctorId(),
                date != null ? date : LocalDate.now(clock), QUEUE_STATUSES);
        if (records.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<String>> services = servicesOf(
                records.stream().map(r -> r.getAppointment().getAppointmentId()).toList());
        return records.stream()
                .map(r -> toDto(r, services.getOrDefault(r.getAppointment().getAppointmentId(), List.of())))
                .toList();
    }

    // READ_COMMITTED để sau khi lấy được khóa, câu đếm lượt đang khám thấy thay đổi vừa commit
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public QueueItemDto changeStatus(Integer appointmentId, AppointmentStatus next, UserPrincipal user) {
        // Khóa buổi làm việc: hai lần bấm "bắt đầu khám" cùng lúc phải chạy lần lượt
        workScheduleRepository.lockByAppointment(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        // Lượt khám của bác sĩ khác cũng báo "không tìm thấy" để không lộ lịch nào tồn tại
        Appointment appointment = appointmentRepository.findDetailById(appointmentId)
                .filter(a -> a.getWorkSchedule().getDoctor().getAccount().getAccountId()
                        .equals(user.getAccountId()))
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        boolean revert = appointment.getStatus() == AppointmentStatus.dang_kham && next == AppointmentStatus.da_den;
        if (!revert && DOCTOR_TRANSITIONS.get(appointment.getStatus()) != next) {
            throw new AppException(ResponseCode.INVALID_STATUS_TRANSITION);
        }
        // Lượt đã tiếp nhận luôn có hồ sơ khám (BR-30)
        ExamRecord record = examRecordRepository.findByAppointment_AppointmentId(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.INVALID_STATUS_TRANSITION,
                        "Lượt khám chưa được tiếp nhận"));
        if (revert) {
            checkEmpty(record);
        } else if (next == AppointmentStatus.dang_kham) {
            checkNotBusy(appointment);
        } else {
            checkComplete(record);
        }
        appointment.setStatus(next);
        return toDto(record, servicesOf(List.of(appointmentId)).getOrDefault(appointmentId, List.of()));
    }

    // Mỗi lúc bác sĩ chỉ khám một người. Chỉ xét trong ngày: lượt bỏ quên ngày trước không chặn hôm nay
    private void checkNotBusy(Appointment appointment) {
        if (appointmentRepository.countByWorkSchedule_Doctor_DoctorIdAndWorkSchedule_WorkDateAndStatus(
                appointment.getWorkSchedule().getDoctor().getDoctorId(),
                appointment.getWorkSchedule().getWorkDate(), AppointmentStatus.dang_kham) > 0) {
            throw new AppException(ResponseCode.DOCTOR_BUSY);
        }
    }

    // BR-31: chỉ trả về hàng chờ khi bác sĩ chưa ghi gì, để bấm nhầm người thì sửa được mà không mất dữ liệu
    private void checkEmpty(ExamRecord record) {
        boolean hasText = Stream.of(record.getSymptoms(), record.getDiagnosis(), record.getTreatmentContent(),
                record.getNote()).anyMatch(text -> text != null && !text.isBlank());
        boolean hasTeeth = !toothRecordRepository
                .findByExamRecord_ExamRecordIdOrderByToothNumber(record.getExamRecordId()).isEmpty();
        // dịch vụ bệnh nhân đăng ký còn nguyên trạng thái dang_ky; đã chốt hoặc thêm phát sinh thì coi là có nội dung
        boolean hasSettledService = appointmentDetailRepository
                .findWithServiceByAppointments(List.of(record.getAppointment().getAppointmentId())).stream()
                .anyMatch(detail -> detail.getStatus() != DetailStatus.dang_ky);
        if (hasText || hasTeeth || hasSettledService) {
            throw new AppException(ResponseCode.EXAM_NOT_EMPTY);
        }
    }

    // Hoàn thành phải có chẩn đoán và mọi dịch vụ đã được chốt (BR-33)
    private void checkComplete(ExamRecord record) {
        if (record.getDiagnosis() == null || record.getDiagnosis().isBlank()) {
            throw new AppException(ResponseCode.EXAM_INCOMPLETE, "Chưa nhập chẩn đoán");
        }
        if (appointmentDetailRepository.countByAppointment_AppointmentIdAndStatus(
                record.getAppointment().getAppointmentId(), DetailStatus.dang_ky) > 0) {
            throw new AppException(ResponseCode.EXAM_INCOMPLETE, "Còn dịch vụ đăng ký chưa chốt");
        }
    }

    private Map<Integer, List<String>> servicesOf(List<Integer> appointmentIds) {
        Map<Integer, List<String>> services = new HashMap<>();
        for (AppointmentDetail detail : appointmentDetailRepository.findWithServiceByAppointments(appointmentIds)) {
            services.computeIfAbsent(detail.getAppointment().getAppointmentId(), id -> new ArrayList<>())
                    .add(detail.getDentalService().getServiceName());
        }
        return services;
    }

    private static QueueItemDto toDto(ExamRecord record, List<String> services) {
        Appointment a = record.getAppointment();
        return new QueueItemDto(a.getAppointmentId(), record.getExamRecordId(), record.getQueueNumber(),
                a.getWorkSchedule().getWorkDate(), a.getAppointmentTime(), a.getStatus().name(),
                a.getPatient().getPatientId(), a.getPatient().getFullName(), a.getPatient().getDateOfBirth(),
                a.getPatient().getGender(), a.getReason(), services);
    }
}
