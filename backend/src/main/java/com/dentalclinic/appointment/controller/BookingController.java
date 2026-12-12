package com.dentalclinic.appointment.controller;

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
import com.dentalclinic.appointment.dto.DoctorSlotsDto;
import com.dentalclinic.appointment.dto.PatientDto;
import com.dentalclinic.appointment.dto.BookingRequest;
import com.dentalclinic.appointment.dto.AppointmentDto;
import com.dentalclinic.appointment.service.BookingService;
import com.dentalclinic.appointment.service.SlotService;
import com.dentalclinic.security.UserPrincipal;

// Luồng đặt lịch của bệnh nhân: xem khung trống, chọn người khám, đặt lịch
@RestController
@RequiredArgsConstructor
public class BookingController {
    private final SlotService slotService;
    private final BookingService bookingService;

    // Nhân viên cũng xem được khung trống để đặt hộ bệnh nhân
    @GetMapping("/dat-lich/khung-trong")
    @PreAuthorize("hasAnyRole('BENH_NHAN', 'NHAN_VIEN')")
    public ApiResponse<List<DoctorSlotsDto>> freeSlots(
            @RequestParam(name = "ngay") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "maBacSi", required = false) Integer doctorId) {
        return ApiResponse.success(slotService.findByDate(date, doctorId));
    }

    @GetMapping("/me/benh-nhan")
    @PreAuthorize("hasRole('BENH_NHAN')")
    public ApiResponse<List<PatientDto>> myPatients(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(bookingService.myPatients(user));
    }

    @PostMapping("/tiep-nhan/lich-hen")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('NHAN_VIEN')")
    public ApiResponse<AppointmentDto> bookForPatient(@Valid @RequestBody BookingRequest request) {
        return ApiResponse.success(bookingService.bookForPatient(request));
    }

    @PostMapping("/lich-hen")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BENH_NHAN')")
    public ApiResponse<AppointmentDto> book(@Valid @RequestBody BookingRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(bookingService.book(request, user));
    }
}
