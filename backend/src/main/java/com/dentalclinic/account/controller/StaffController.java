package com.dentalclinic.account.controller;

import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.account.dto.StaffUpdateRequest;
import com.dentalclinic.account.dto.StaffDto;
import com.dentalclinic.account.dto.StaffRequest;
import com.dentalclinic.account.service.StaffService;

@RestController
@RequestMapping("/admin/nhan-vien")
@PreAuthorize("hasRole('CHU_PHONG_KHAM')")
@RequiredArgsConstructor
public class StaffController {
    private final StaffService staffService;

    @GetMapping
    public ApiResponse<List<StaffDto>> list() {
        return ApiResponse.success(staffService.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<StaffDto> create(@Valid @RequestBody StaffRequest request) {
        return ApiResponse.success(staffService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<StaffDto> update(@PathVariable Integer id,
                                           @Valid @RequestBody StaffUpdateRequest request) {
        return ApiResponse.success(staffService.update(id, request));
    }
}
