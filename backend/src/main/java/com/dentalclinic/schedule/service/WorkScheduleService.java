package com.dentalclinic.schedule.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ClinicProperties;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.service.StaffCancellationService;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.schedule.dto.ScheduleChangeDto;
import com.dentalclinic.schedule.dto.AffectedAppointmentDto;
import com.dentalclinic.schedule.dto.WorkScheduleUpdateRequest;
import com.dentalclinic.schedule.dto.WorkScheduleDto;
import com.dentalclinic.schedule.dto.WorkScheduleKeyRequest;
import com.dentalclinic.schedule.dto.WorkScheduleRequest;
import com.dentalclinic.schedule.dto.WeekScheduleRequest;
import com.dentalclinic.schedule.dto.WeekCopyDto;
import com.dentalclinic.schedule.dto.WeekCopyRequest;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.entity.EmploymentStatus;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.account.repository.DoctorRepository;

@Service
@RequiredArgsConstructor
public class WorkScheduleService {
    private static final int MAX_RANGE_DAYS = 62;
    // Lịch hẹn chưa khám xong, cần nhân viên xử lý khi buổi làm việc thay đổi
    private static final List<AppointmentStatus> PENDING_STATUSES = List.of(AppointmentStatus.da_dat, AppointmentStatus.da_den);

    private final WorkScheduleRepository workScheduleRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final ClinicProperties clinicProperties;
    private final StaffCancellationService staffCancellationService;
    private final Clock clock;

    // Đọc bác sĩ qua quan hệ lazy nên cần transaction
    @Transactional(readOnly = true)
    public List<WorkScheduleDto> list(LocalDate from, LocalDate to, Integer doctorId, UserPrincipal user) {
        if (to.isBefore(from) || from.plusDays(MAX_RANGE_DAYS).isBefore(to)) {
            throw new AppException(ResponseCode.INVALID_SCHEDULE,
                    "Khoảng ngày không hợp lệ (tối đa " + MAX_RANGE_DAYS + " ngày)");
        }
        // Bác sĩ chỉ xem lịch của chính mình
        Integer filterId = doctorId;
        if (Role.bac_si.name().equals(user.getRole())) {
            filterId = doctorRepository.findByAccount_AccountId(user.getAccountId())
                    .orElseThrow(() -> new AppException(ResponseCode.DOCTOR_NOT_FOUND)).getDoctorId();
        }
        return toDtos(workScheduleRepository.findInRange(from, to, filterId));
    }

    // Lưu lưới tuần trong một transaction: một ô sai thì cả lần lưu bị hủy
    @Transactional
    public List<WorkScheduleDto> saveWeek(WeekScheduleRequest request) {
        LocalDate weekStart = requireMonday(request.getFromDate());
        LocalDate weekEnd = weekStart.plusDays(6);

        Set<String> seen = new HashSet<>();
        for (WorkScheduleKeyRequest cell : request.getDeletes()) {
            checkInWeek(cell.getWorkDate(), weekStart, weekEnd);
            checkUnique(seen, cell.getDoctorId(), cell.getWorkDate());
        }
        for (WorkScheduleRequest cell : request.getUpserts()) {
            checkInWeek(cell.getWorkDate(), weekStart, weekEnd);
            checkUnique(seen, cell.getDoctorId(), cell.getWorkDate());
            checkHours(cell);
        }

        Map<Integer, Doctor> doctors = new HashMap<>();
        for (WorkScheduleRequest cell : request.getUpserts()) {
            upsert(cell, doctors);
        }
        for (WorkScheduleKeyRequest cell : request.getDeletes()) {
            remove(cell);
        }
        return toDtos(workScheduleRepository.findInRange(weekStart, weekEnd, null));
    }

    // BR-13: chép các buổi lam_viec của tuần trước sang tuần đích (+7 ngày), bỏ qua ngày đã có dòng
    @Transactional
    public WeekCopyDto copyPreviousWeek(WeekCopyRequest request) {
        return copyIntoWeek(request.getFromDate());
    }

    // targetStart là thứ Hai của tuần đích; dùng chung cho API và job định kỳ (BR-14)
    @Transactional
    public WeekCopyDto copyIntoWeek(LocalDate targetWeekStart) {
        LocalDate targetStart = requireMonday(targetWeekStart);
        LocalDate targetEnd = targetStart.plusDays(6);

        Set<String> existing = new HashSet<>();
        for (WorkSchedule schedule : workScheduleRepository.findInRange(targetStart, targetEnd, null)) {
            existing.add(schedule.getDoctor().getDoctorId() + "|" + schedule.getWorkDate());
        }

        int copied = 0;
        int skipped = 0;
        for (WorkSchedule source : workScheduleRepository.findInRange(targetStart.minusDays(7), targetStart.minusDays(1), null)) {
            if (source.getStatus() != ScheduleStatus.lam_viec) {
                continue;
            }
            LocalDate targetDate = source.getWorkDate().plusDays(7);
            boolean doctorActive = source.getDoctor().getEmploymentStatus() == EmploymentStatus.dang_lam;
            if (!doctorActive || existing.contains(source.getDoctor().getDoctorId() + "|" + targetDate)) {
                skipped++;
                continue;
            }
            // Không chép ghi chú vì nó gắn với đúng ngày cũ
            WorkSchedule copy = new WorkSchedule();
            copy.setDoctor(source.getDoctor());
            copy.setWorkDate(targetDate);
            copy.setStartTime(source.getStartTime());
            copy.setEndTime(source.getEndTime());
            copy.setStatus(ScheduleStatus.lam_viec);
            workScheduleRepository.save(copy);
            copied++;
        }
        return new WeekCopyDto(copied, skipped,
                toDtos(workScheduleRepository.findInRange(targetStart, targetEnd, null)));
    }

    // BR-15: chuyển nghỉ hoặc đổi giờ một buổi. dryRun chỉ xem lịch hẹn nào không còn nằm trong buổi;
    // cancelAffected (chủ phòng khám đã xác nhận) thì hủy và thông báo luôn. Không có hai cờ này thì chỉ đổi
    // lịch và trả danh sách để nhân viên xử lý.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ScheduleChangeDto update(Integer scheduleId, WorkScheduleUpdateRequest request) {
        if (request.getStartTime() == null && request.getEndTime() == null
                && request.getStatus() == null && request.getNote() == null) {
            throw new AppException(ResponseCode.INVALID_SCHEDULE, "Không có thông tin nào để cập nhật");
        }
        WorkSchedule schedule = workScheduleRepository.findWithLockByScheduleId(scheduleId)
                .orElseThrow(() -> new AppException(ResponseCode.SCHEDULE_NOT_FOUND));

        LocalTime start = request.getStartTime() != null ? request.getStartTime() : schedule.getStartTime();
        LocalTime end = request.getEndTime() != null ? request.getEndTime() : schedule.getEndTime();
        ScheduleStatus status = request.getStatus() != null ? request.getStatus() : schedule.getStatus();
        checkHours(start, end);

        // Tính trên bản nháp để xem trước không làm đổi dữ liệu
        WorkSchedule changed = new WorkSchedule();
        changed.setStartTime(start);
        changed.setEndTime(end);
        changed.setStatus(status);
        // Buổi của ngày đã qua không còn lịch nào để hủy
        boolean past = schedule.getWorkDate().isBefore(LocalDate.now(clock));
        // Chỉ lịch chưa khám xong mới cần xử lý; nghỉ thì mọi lịch bị ảnh hưởng, còn lại là lịch ngoài giờ mới
        List<Appointment> affected = past && (request.isDryRun() || request.isCancelAffected())
                ? List.of()
                : appointmentRepository
                        .findByWorkSchedule_ScheduleIdAndStatusInOrderByAppointmentTime(scheduleId, PENDING_STATUSES).stream()
                        .filter(appointment -> !changed.covers(appointment.getAppointmentTime(), clinicProperties.getSlotMinutes()))
                        .toList();
        // Lấy thông tin trước khi hủy để người xử lý thấy trạng thái cũ (đã đặt hay đã đến)
        List<AffectedAppointmentDto> result = affected.stream().map(AffectedAppointmentDto::of).toList();

        if (!request.isDryRun()) {
            schedule.setStartTime(start);
            schedule.setEndTime(end);
            schedule.setStatus(status);
            if (request.getNote() != null) {
                schedule.setNote(blankToNull(request.getNote()));
            }
            workScheduleRepository.save(schedule);
            if (request.isCancelAffected()) {
                staffCancellationService.cancelForScheduleChange(affected, request.getMessage());
            }
        }
        long activeCount = appointmentRepository.countByWorkSchedule_ScheduleIdAndStatusNot(
                scheduleId, AppointmentStatus.da_huy);
        return new ScheduleChangeDto(WorkScheduleDto.of(schedule, activeCount), result);
    }

    private static LocalDate requireMonday(LocalDate date) {
        if (date.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new AppException(ResponseCode.INVALID_SCHEDULE, "Ngày bắt đầu tuần phải là thứ Hai");
        }
        return date;
    }

    private void upsert(WorkScheduleRequest cell, Map<Integer, Doctor> doctors) {
        Doctor doctor = doctors.computeIfAbsent(cell.getDoctorId(), id -> doctorRepository.findById(id)
                .orElseThrow(() -> new AppException(ResponseCode.DOCTOR_NOT_FOUND)));
        if (doctor.getEmploymentStatus() != EmploymentStatus.dang_lam) {
            throw new AppException(ResponseCode.INVALID_SCHEDULE,
                    "Bác sĩ " + doctor.getFullName() + " đã nghỉ việc, không sắp lịch được");
        }
        String note = blankToNull(cell.getNote());
        WorkSchedule schedule = workScheduleRepository
                .findByDoctor_DoctorIdAndWorkDate(cell.getDoctorId(), cell.getWorkDate()).orElse(null);
        if (schedule == null) {
            schedule = new WorkSchedule();
            schedule.setDoctor(doctor);
            schedule.setWorkDate(cell.getWorkDate());
        } else if (isUnchanged(schedule, cell, note)) {
            return;
        } else if (appointmentRepository.countByWorkSchedule_ScheduleIdAndStatusNot(
                schedule.getScheduleId(), AppointmentStatus.da_huy) > 0) {
            // Ô đã có lịch hẹn: phải qua luồng chuyển nghỉ hoặc rút giờ để xử lý lịch hẹn (BR-15)
            throw new AppException(ResponseCode.SCHEDULE_HAS_APPOINTMENTS, "Ngày " + cell.getWorkDate()
                    + " của bác sĩ " + doctor.getFullName() + " đã có lịch hẹn, không sửa trực tiếp được");
        }
        schedule.setStartTime(cell.getStartTime());
        schedule.setEndTime(cell.getEndTime());
        schedule.setStatus(cell.getStatus());
        schedule.setNote(note);
        workScheduleRepository.save(schedule);
    }

    private void remove(WorkScheduleKeyRequest cell) {
        workScheduleRepository.findByDoctor_DoctorIdAndWorkDate(cell.getDoctorId(), cell.getWorkDate()).ifPresent(schedule -> {
            // BR-16: khóa ngoại chặn xóa buổi có lịch hẹn (kể cả lịch đã hủy)
            if (appointmentRepository.countByWorkSchedule_ScheduleId(schedule.getScheduleId()) > 0) {
                throw new AppException(ResponseCode.SCHEDULE_HAS_APPOINTMENTS,
                        "Ngày " + cell.getWorkDate() + " đã có lịch hẹn, không xóa được; hãy chuyển sang nghỉ");
            }
            workScheduleRepository.delete(schedule);
        });
    }

    private List<WorkScheduleDto> toDtos(List<WorkSchedule> schedules) {
        Map<Integer, Long> activeCounts = new HashMap<>();
        if (!schedules.isEmpty()) {
            List<Integer> ids = schedules.stream().map(WorkSchedule::getScheduleId).toList();
            for (Object[] row : appointmentRepository.countActiveBySchedule(ids, AppointmentStatus.da_huy)) {
                activeCounts.put((Integer) row[0], (Long) row[1]);
            }
        }
        return schedules.stream()
                .map(schedule -> WorkScheduleDto.of(schedule, activeCounts.getOrDefault(schedule.getScheduleId(), 0L)))
                .toList();
    }

    private static boolean isUnchanged(WorkSchedule schedule, WorkScheduleRequest cell, String note) {
        return schedule.getStartTime().equals(cell.getStartTime())
                && schedule.getEndTime().equals(cell.getEndTime())
                && schedule.getStatus() == cell.getStatus()
                && Objects.equals(schedule.getNote(), note);
    }

    private static void checkInWeek(LocalDate date, LocalDate weekStart, LocalDate weekEnd) {
        if (date.isBefore(weekStart) || date.isAfter(weekEnd)) {
            throw new AppException(ResponseCode.INVALID_SCHEDULE, "Ngày " + date + " nằm ngoài tuần đang lưu");
        }
    }

    private static void checkUnique(Set<String> seen, Integer doctorId, LocalDate date) {
        if (!seen.add(doctorId + "|" + date)) {
            throw new AppException(ResponseCode.INVALID_SCHEDULE,
                    "Bác sĩ " + doctorId + " bị lặp ngày " + date + " trong cùng một lần lưu");
        }
    }

    // BR-11: giờ tròn :00 hoặc :30, kết thúc sau bắt đầu
    private static void checkHours(WorkScheduleRequest cell) {
        checkHours(cell.getStartTime(), cell.getEndTime());
    }

    private static void checkHours(LocalTime start, LocalTime end) {
        if (!isHalfHour(start) || !isHalfHour(end)) {
            throw new AppException(ResponseCode.INVALID_SCHEDULE, "Giờ phải tròn :00 hoặc :30");
        }
        if (!end.isAfter(start)) {
            throw new AppException(ResponseCode.INVALID_SCHEDULE, "Giờ kết thúc phải sau giờ bắt đầu");
        }
    }

    private static boolean isHalfHour(LocalTime time) {
        return (time.getMinute() == 0 || time.getMinute() == 30) && time.getSecond() == 0 && time.getNano() == 0;
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
