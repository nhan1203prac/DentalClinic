package com.dentalclinic.patient.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.PageResult;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.patient.dto.PatientSummaryDto;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.PatientRepository;

// Tra cứu người khám cho nhân viên và bác sĩ
@Service
@RequiredArgsConstructor
public class PatientSearchService {
    static final int MIN_KEYWORD = 2;
    static final int MAX_SIZE = 50;

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;

    // page đếm từ 1; size ngoài khoảng 1..50 được đưa về trong khoảng
    @Transactional(readOnly = true)
    public PageResult<PatientSummaryDto> search(String keyword, int page, int size) {
        String text = keyword == null ? "" : keyword.trim();
        if (text.length() < MIN_KEYWORD) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Nhập ít nhất " + MIN_KEYWORD + " ký tự để tìm");
        }
        PageRequest pageable = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), MAX_SIZE),
                Sort.by("fullName").and(Sort.by("patientId")));
        Page<Patient> result = patientRepository.search(escapeLike(text), pageable);

        Map<Integer, Object[]> stats = new HashMap<>();
        if (result.hasContent()) {
            for (Object[] row : appointmentRepository.summarizeByPatient(
                    result.getContent().stream().map(Patient::getPatientId).toList(), AppointmentStatus.hoan_thanh)) {
                stats.put((Integer) row[0], row);
            }
        }
        List<PatientSummaryDto> items = result.getContent().stream().map(p -> toDto(p, stats.get(p.getPatientId()))).toList();
        return PageResult.of(result, items);
    }

    // Để % và _ người dùng gõ vào được hiểu là ký tự thường, không phải ký tự đại diện
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static PatientSummaryDto toDto(Patient p, Object[] stat) {
        return new PatientSummaryDto(p.getPatientId(), p.getFullName(), p.getDateOfBirth(), p.getGender(),
                p.getAccount().getPhone(), stat == null ? 0 : (Long) stat[1], stat == null ? null : (LocalDate) stat[2]);
    }
}
