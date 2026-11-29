package com.dentalclinic.catalog.controller;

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
import com.dentalclinic.catalog.dto.DentalServiceUpdateRequest;
import com.dentalclinic.catalog.dto.DentalServiceDto;
import com.dentalclinic.catalog.dto.DentalServiceRequest;
import com.dentalclinic.catalog.service.CatalogService;

@RestController
@RequestMapping("/dich-vu")
@RequiredArgsConstructor
public class DentalServiceController {
    private final CatalogService catalogService;

    @GetMapping
    @PreAuthorize("hasAnyRole('NHAN_VIEN', 'BAC_SI', 'CHU_PHONG_KHAM')")
    public ApiResponse<List<DentalServiceDto>> list() {
        return ApiResponse.success(catalogService.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('NHAN_VIEN', 'CHU_PHONG_KHAM')")
    public ApiResponse<DentalServiceDto> create(@Valid @RequestBody DentalServiceRequest request) {
        return ApiResponse.success(catalogService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CHU_PHONG_KHAM')")
    public ApiResponse<DentalServiceDto> update(@PathVariable Integer id, @Valid @RequestBody DentalServiceUpdateRequest request) {
        return ApiResponse.success(catalogService.update(id, request));
    }
}
