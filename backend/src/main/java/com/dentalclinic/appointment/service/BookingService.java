package com.dentalclinic.appointment.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.entity.MedicalHistory;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.patient.repository.MedicalHistoryRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ClinicProperties;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.catalog.entity.ServiceStatus;
import com.dentalclinic.catalog.repository.DentalServiceRepository;
import com.dentalclinic.appointment.dto.PatientDto;
import com.dentalclinic.appointment.dto.NewPatientRequest;
import com.dentalclinic.appointment.dto.BookingRequest;
import com.dentalclinic.appointment.dto.SlotDto;
import com.dentalclinic.appointment.dto.AppointmentDto;
import com.dentalclinic.appointment.dto.MedicalHistoryRequest;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.EmploymentStatus;
import com.dentalclinic.account.repository.AccountRepository;
import com.dentalclinic.notification.service.BookingNotifier;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final WorkScheduleRepository workScheduleRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final PatientRepository patientRepository;
    private final MedicalHistoryRepository medicalHistoryRepository;
    private final DentalServiceRepository dentalServiceRepository;
    private final AccountRepository accountRepository;
    private final SlotService slotService;
    private final ClinicProperties clinic;
    private final Clock clock;
    private final BookingNotifier bookingNotifier;

    // Người khám của tài khoản đang đăng nhập, kèm tiền sử
    @Transactional(readOnly = true)
    public List<PatientDto> myPatients(UserPrincipal user) {
        List<Patient> patients = patientRepository
                .findByAccount_AccountIdOrderByPatientId(user.getAccountId());
        if (patients.isEmpty()) {
            return List.of();
        }
        List<MedicalHistory> histories = medicalHistoryRepository.findByPatient_PatientIdInOrderByHistoryId(
                patients.stream().map(Patient::getPatientId).toList());
        return patients.stream()
                .map(p -> new PatientDto(p.getPatientId(), p.getFullName(), p.getDateOfBirth(), p.getGender(),
                        p.getAddress(), p.getRelationship() != null ? p.getRelationship().name() : null,
                        histories.stream()
                                .filter(h -> h.getPatient().getPatientId().equals(p.getPatientId()))
                                .map(h -> new PatientDto.HistoryDto(h.getHistoryType().name(), h.getHistoryName(),
                                        h.getNote()))
                                .toList()))
                .toList();
    }

    // BR-24: toàn bộ việc đặt lịch trong một transaction, lỗi ở bước nào thì không lưu gì
    @Transactional
    public AppointmentDto book(BookingRequest request, UserPrincipal user) {
        if ((request.getPatientId() == null) == (request.getNewPatient() == null)) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Hãy chọn người khám có sẵn hoặc nhập người khám mới");
        }
        return bookFor(request, () -> request.getPatientId() != null
                ? findOwnPatient(request.getPatientId(), user)
                : createPatient(request.getNewPatient(), user));
    }

    // Nhân viên đặt hộ cho bệnh nhân đã có hồ sơ (khách gọi điện hoặc đến trực tiếp). BENH_NHAN.ma_tai_khoan bắt buộc
    // nên chưa hỗ trợ người khám chưa có tài khoản; thông báo xác nhận gửi về tài khoản của bệnh nhân
    @Transactional
    public AppointmentDto bookForPatient(BookingRequest request) {
        if (request.getPatientId() == null || request.getNewPatient() != null) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Hãy chọn bệnh nhân đã có hồ sơ");
        }
        return bookFor(request, () -> patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new AppException(ResponseCode.PATIENT_NOT_FOUND)));
    }

    // Phần dùng chung của hai cách đặt: cùng kiểm tra khung giờ, trùng giờ và tạo chi tiết (BR-21 đến BR-25)
    private AppointmentDto bookFor(BookingRequest request, Supplier<Patient> patientSupplier) {
        WorkSchedule schedule = workScheduleRepository.findById(request.getScheduleId())
                .orElseThrow(() -> new AppException(ResponseCode.SCHEDULE_NOT_FOUND));
        checkBookable(schedule, request.getAppointmentTime());

        Patient patient = patientSupplier.get();
        if (appointmentRepository.countActiveAt(patient.getPatientId(), schedule.getWorkDate(), request.getAppointmentTime(),
                AppointmentStatus.da_huy) > 0) {
            throw new AppException(ResponseCode.PATIENT_TIME_CONFLICT);
        }
        List<DentalService> services = findServices(request.getServiceIds());
        addHistory(patient, request.getMedicalHistories());

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setWorkSchedule(schedule);
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setReason(blankToNull(request.getReason()));
        saveAppointment(appointment);
        for (DentalService service : services) {
            AppointmentDetail detail = new AppointmentDetail();
            detail.setAppointment(appointment);
            detail.setDentalService(service);
            appointmentDetailRepository.save(detail);
        }
        List<String> serviceNames = services.stream().map(DentalService::getServiceName).toList();
        bookingNotifier.bookingConfirmed(appointment, serviceNames);
        return AppointmentDto.from(appointment, serviceNames, true);
    }

    // flush ngay để UQ_LICH_HEN_lich_gio báo lỗi tại đây (BR-21)
    void saveAppointment(Appointment appointment) {
        try {
            appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ResponseCode.SLOT_TAKEN);
        }
    }

    // BR-25, BR-22: ngày trong khoảng cho phép; giờ phải là một khung còn đặt được của buổi làm việc
    void checkBookable(WorkSchedule schedule, LocalTime time) {
        LocalDate today = LocalDate.now(clock);
        LocalDate last = today.plusDays(clinic.getMaxBookingDays() - 1L);
        if (schedule.getWorkDate().isBefore(today) || schedule.getWorkDate().isAfter(last)) {
            throw new AppException(ResponseCode.BOOKING_OUT_OF_RANGE);
        }
        if (schedule.getDoctor().getEmploymentStatus() != EmploymentStatus.dang_lam) {
            throw new AppException(ResponseCode.INVALID_SLOT);
        }
        SlotDto slot = slotService.slotsOf(schedule).stream()
                .filter(s -> s.getTime().equals(time))
                .findFirst()
                .orElseThrow(() -> new AppException(ResponseCode.INVALID_SLOT));
        if (!slot.isAvailable()) {
            throw new AppException(ResponseCode.SLOT_TAKEN);
        }
    }

    // Hồ sơ của người khác cũng báo "không tìm thấy" để không lộ hồ sơ nào tồn tại
    private Patient findOwnPatient(Integer patientId, UserPrincipal user) {
        return patientRepository.findById(patientId)
                .filter(p -> p.getAccount().getAccountId().equals(user.getAccountId()))
                .orElseThrow(() -> new AppException(ResponseCode.PATIENT_NOT_FOUND));
    }

    // BR-03: hồ sơ mới chỉ tạo khi đặt lịch, không trùng (tài khoản, họ tên, ngày sinh)
    private Patient createPatient(NewPatientRequest input, UserPrincipal user) {
        String name = input.getFullName().trim();
        if (patientRepository.existsByAccount_AccountIdAndFullNameAndDateOfBirth(user.getAccountId(), name,
                input.getDateOfBirth())) {
            throw new AppException(ResponseCode.PATIENT_DUPLICATE);
        }
        Patient patient = new Patient();
        patient.setAccount(accountRepository.getReferenceById(user.getAccountId()));
        patient.setFullName(name);
        patient.setDateOfBirth(input.getDateOfBirth());
        patient.setGender(blankToNull(input.getGender()));
        patient.setAddress(blankToNull(input.getAddress()));
        patient.setRelationship(input.getRelationship());
        try {
            return patientRepository.saveAndFlush(patient);
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ResponseCode.PATIENT_DUPLICATE);
        }
    }

    // BR-24: dịch vụ không bắt buộc; chỉ nhận dịch vụ còn áp dụng, bỏ id trùng
    private List<DentalService> findServices(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Integer> distinct = ids.stream().distinct().toList();
        List<DentalService> services = dentalServiceRepository.findAllById(distinct).stream()
                .filter(s -> s.getStatus() == ServiceStatus.kich_hoat)
                .toList();
        if (services.size() != distinct.size()) {
            throw new AppException(ResponseCode.SERVICE_NOT_FOUND);
        }
        return services;
    }

    // Tiền sử chỉ thêm mới, không sửa hay xóa mục cũ
    private void addHistory(Patient patient, List<MedicalHistoryRequest> items) {
        if (items == null) {
            return;
        }
        for (MedicalHistoryRequest item : items) {
            MedicalHistory history = new MedicalHistory();
            history.setPatient(patient);
            history.setHistoryType(item.getHistoryType());
            history.setHistoryName(item.getHistoryName().trim());
            history.setNote(blankToNull(item.getNote()));
            medicalHistoryRepository.save(history);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
