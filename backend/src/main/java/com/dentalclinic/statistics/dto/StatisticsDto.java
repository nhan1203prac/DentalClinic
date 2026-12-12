package com.dentalclinic.statistics.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Số liệu tổng quan cho chủ phòng khám trong một khoảng ngày (theo ngày làm việc của lịch hẹn)
public record StatisticsDto(
        LocalDate fromDate,
        LocalDate toDate,
        // số lịch hẹn theo trạng thái (da_dat, da_den, dang_kham, hoan_thanh, vang_mat, da_huy)
        Map<String, Long> appointmentsByStatus,
        long totalAppointments,
        long newPatients,
        // vắng mặt / (hoàn thành + vắng mặt); hủy / tổng lịch. Giá trị 0 đến 1
        double noShowRate,
        double cancelRate,
        // doanh thu ước tính = tổng giá hiện tại của các dịch vụ đã thực hiện (CSDL không lưu giá tại thời điểm làm)
        BigDecimal estimatedRevenue,
        List<DayCount> daily,
        List<ServiceCount> topServices,
        List<DoctorCount> doctors) {

    public record DayCount(LocalDate date, long total, long completed) {
    }

    public record ServiceCount(Integer serviceId, String serviceName, long count, BigDecimal revenue) {
    }

    public record DoctorCount(Integer doctorId, String doctorName, long total, long completed) {
    }
}
