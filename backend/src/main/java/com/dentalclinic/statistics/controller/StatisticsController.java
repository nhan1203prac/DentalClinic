package com.dentalclinic.statistics.controller;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.statistics.dto.StatisticsDto;
import com.dentalclinic.statistics.service.StatisticsService;

@RestController
@RequestMapping("/thong-ke")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CHU_PHONG_KHAM')")
public class StatisticsController {
    private final StatisticsService statisticsService;

    // Mặc định 30 ngày gần nhất
    @GetMapping("/tong-quan")
    public ApiResponse<StatisticsDto> overview(
            @RequestParam(name = "tuNgay", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "denNgay", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.success(statisticsService.overview(from, to));
    }
}
