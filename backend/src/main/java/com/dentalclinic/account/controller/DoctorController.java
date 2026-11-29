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
import com.dentalclinic.account.dto.DoctorUpdateRequest;
import com.dentalclinic.account.dto.DoctorDto;
import com.dentalclinic.account.dto.DoctorRequest;
import com.dentalclinic.account.service.DoctorService;

@RestController
@RequestMapping("/admin/bac-si")
@PreAuthorize("hasRole('CHU_PHONG_KHAM')")
@RequiredArgsConstructor
public class DoctorController {
    private final DoctorService doctorService;

    @GetMapping
    public ApiResponse<List<DoctorDto>> list() {
        return ApiResponse.success(doctorService.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DoctorDto> create(@Valid @RequestBody DoctorRequest request) {
        return ApiResponse.success(doctorService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<DoctorDto> update(@PathVariable Integer id, @Valid @RequestBody DoctorUpdateRequest request) {
        return ApiResponse.success(doctorService.update(id, request));
    }
}
