package com.dentalclinic.account.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.CloudinaryProperties;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.account.dto.StaffUpdateRequest;
import com.dentalclinic.account.dto.StaffDto;
import com.dentalclinic.account.dto.StaffRequest;
import com.dentalclinic.account.entity.Staff;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.account.repository.StaffRepository;

@Service
@RequiredArgsConstructor
public class StaffService {
    private final StaffRepository staffRepository;
    private final AccountService accountService;
    private final CloudinaryProperties cloudinaryProperties;

    // Lấy tài khoản qua quan hệ lazy nên cần transaction
    @Transactional(readOnly = true)
    public List<StaffDto> list() {
        return staffRepository.findAll().stream().map(StaffDto::of).toList();
    }

    // BR-04: tạo TAI_KHOAN và NHAN_VIEN trong một transaction
    @Transactional
    public StaffDto create(StaffRequest request) {
        Staff staff = new Staff();
        staff.setAccount(accountService.create(request, Role.nhan_vien));
        staff.setFullName(request.getFullName().trim());
        staff.setHireDate(request.getHireDate());
        staff.setAvatarUrl(cloudinaryProperties.normalizeAvatar(request.getAvatarUrl()));
        return StaffDto.of(staffRepository.save(staff));
    }

    @Transactional
    public StaffDto update(Integer staffId, StaffUpdateRequest request) {
        Staff staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new AppException(ResponseCode.STAFF_NOT_FOUND));
        staff.setFullName(request.getFullName().trim());
        staff.setHireDate(request.getHireDate());
        staff.setAvatarUrl(cloudinaryProperties.normalizeAvatar(request.getAvatarUrl()));
        staff.setEmploymentStatus(request.getEmploymentStatus());
        accountService.applyContact(staff.getAccount(), request);
        return StaffDto.of(staff);
    }
}
