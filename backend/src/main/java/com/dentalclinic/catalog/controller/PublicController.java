package com.dentalclinic.catalog.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.catalog.dto.DentalServiceDto;
import com.dentalclinic.catalog.service.CatalogService;
import com.dentalclinic.account.dto.DoctorPublicDto;
import com.dentalclinic.account.service.DoctorService;

// Khách chưa đăng nhập xem bác sĩ và bảng giá (SecurityConfig cho phép /public/**)
@RestController
@RequestMapping("/public")
@RequiredArgsConstructor
public class PublicController {
    private final DoctorService doctorService;
    private final CatalogService catalogService;

    @GetMapping("/bac-si")
    public ApiResponse<List<DoctorPublicDto>> doctors() {
        return ApiResponse.success(doctorService.listPublic());
    }

    @GetMapping("/bac-si/{id}")
    public ApiResponse<DoctorPublicDto> doctor(@PathVariable Integer id) {
        return ApiResponse.success(doctorService.getPublic(id));
    }

    @GetMapping("/dich-vu")
    public ApiResponse<List<DentalServiceDto>> services() {
        return ApiResponse.success(catalogService.listPublic());
    }
}
