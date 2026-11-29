package com.dentalclinic.account.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.CloudinaryProperties;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.account.dto.DoctorUpdateRequest;
import com.dentalclinic.account.dto.DoctorDto;
import com.dentalclinic.account.dto.DoctorPublicDto;
import com.dentalclinic.account.dto.DoctorRequest;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.entity.EmploymentStatus;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.account.repository.DoctorRepository;

@Service
@RequiredArgsConstructor
public class DoctorService {
    private final DoctorRepository doctorRepository;
    private final AccountService accountService;
    private final CloudinaryProperties cloudinaryProperties;

    // Lấy tài khoản qua quan hệ lazy nên cần transaction
    @Transactional(readOnly = true)
    public List<DoctorDto> list() {
        return doctorRepository.findAll().stream().map(DoctorDto::of).toList();
    }

    // Khách chỉ thấy bác sĩ đang làm việc
    public List<DoctorPublicDto> listPublic() {
        return doctorRepository.findByEmploymentStatus(EmploymentStatus.dang_lam).stream()
                .map(DoctorPublicDto::of).toList();
    }

    public DoctorPublicDto getPublic(Integer doctorId) {
        return doctorRepository.findByDoctorIdAndEmploymentStatus(doctorId, EmploymentStatus.dang_lam)
                .map(DoctorPublicDto::of)
                .orElseThrow(() -> new AppException(ResponseCode.DOCTOR_NOT_FOUND));
    }

    // BR-04: tạo TAI_KHOAN và BAC_SI trong một transaction
    @Transactional
    public DoctorDto create(DoctorRequest request) {
        Doctor doctor = new Doctor();
        doctor.setAccount(accountService.create(request, Role.bac_si));
        doctor.setFullName(request.getFullName().trim());
        doctor.setSpecialty(request.getSpecialty());
        doctor.setQualification(request.getQualification());
        doctor.setIntroduction(request.getIntroduction());
        doctor.setAvatarUrl(normalizeAvatar(request.getAvatarUrl()));
        return DoctorDto.of(doctorRepository.save(doctor));
    }

    @Transactional
    public DoctorDto update(Integer doctorId, DoctorUpdateRequest request) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new AppException(ResponseCode.DOCTOR_NOT_FOUND));
        doctor.setFullName(request.getFullName().trim());
        doctor.setSpecialty(request.getSpecialty());
        doctor.setQualification(request.getQualification());
        doctor.setIntroduction(request.getIntroduction());
        doctor.setAvatarUrl(normalizeAvatar(request.getAvatarUrl()));
        doctor.setEmploymentStatus(request.getEmploymentStatus());
        accountService.applyContact(doctor.getAccount(), request);
        return DoctorDto.of(doctor);
    }

    // Rỗng -> null (xóa ảnh); có giá trị thì phải là link Cloudinary của phòng khám
    private String normalizeAvatar(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String trimmed = url.trim();
        if (!cloudinaryProperties.isValidImageUrl(trimmed)) {
            throw new AppException(ResponseCode.INVALID_AVATAR_URL);
        }
        return trimmed;
    }
}
