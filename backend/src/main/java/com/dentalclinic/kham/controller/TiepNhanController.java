package com.dentalclinic.kham.controller;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.kham.dto.TaoHoSoKhamRequest;
import com.dentalclinic.kham.dto.TiepNhanDto;
import com.dentalclinic.kham.service.TiepNhanService;
import com.dentalclinic.security.UserPrincipal;

// Màn tiếp nhận của nhân viên
@RestController
@RequiredArgsConstructor
public class TiepNhanController {
    private final TiepNhanService tiepNhanService;

    @GetMapping("/tiep-nhan")
    @PreAuthorize("hasRole('NHAN_VIEN')")
    public ApiResponse<List<TiepNhanDto>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay) {
        return ApiResponse.success(tiepNhanService.list(ngay));
    }

    @PostMapping("/ho-so-kham")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('NHAN_VIEN')")
    public ApiResponse<TiepNhanDto> checkIn(@Valid @RequestBody TaoHoSoKhamRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(tiepNhanService.checkIn(request.getMaLichHen(), user));
    }
}
