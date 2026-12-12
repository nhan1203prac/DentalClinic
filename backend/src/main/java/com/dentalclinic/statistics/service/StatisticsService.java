package com.dentalclinic.statistics.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.statistics.dto.StatisticsDto;

// Thống kê cho chủ phòng khám: chỉ đọc, không ghi bảng nào
@Service
public class StatisticsService {
    private static final long MAX_DAYS = 366;
    private static final int TOP_SERVICES = 5;

    @PersistenceContext
    private EntityManager em;
    private final Clock clock;

    public StatisticsService(Clock clock) {
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public StatisticsDto overview(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(clock);
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Ngày bắt đầu phải trước ngày kết thúc");
        }
        if (ChronoUnit.DAYS.between(start, end) >= MAX_DAYS) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Chỉ thống kê tối đa " + MAX_DAYS + " ngày");
        }

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (AppointmentStatus status : AppointmentStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        Map<LocalDate, long[]> perDay = new TreeMap<>();
        Map<Integer, Object[]> perDoctor = new LinkedHashMap<>();
        // mỗi dòng: ngày, bác sĩ, tên bác sĩ, trạng thái, số lượng
        for (Object[] row : rows("""
                select w.workDate, d.doctorId, d.fullName, l.status, count(l)
                from Appointment l join l.workSchedule w join w.doctor d
                where w.workDate between :from and :to
                group by w.workDate, d.doctorId, d.fullName, l.status""", start, end)) {
            LocalDate date = (LocalDate) row[0];
            Integer doctorId = (Integer) row[1];
            AppointmentStatus status = (AppointmentStatus) row[3];
            long count = (Long) row[4];
            byStatus.merge(status.name(), count, Long::sum);
            // lịch hủy không tính vào số lượt trong ngày và của bác sĩ
            if (status != AppointmentStatus.da_huy) {
                long[] day = perDay.computeIfAbsent(date, k -> new long[2]);
                day[0] += count;
                Object[] doctor = perDoctor.computeIfAbsent(doctorId, k -> new Object[] { row[2], new long[2] });
                long[] sums = (long[]) doctor[1];
                sums[0] += count;
                if (status == AppointmentStatus.hoan_thanh) {
                    day[1] += count;
                    sums[1] += count;
                }
            }
        }

        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long done = byStatus.get(AppointmentStatus.hoan_thanh.name());
        long noShow = byStatus.get(AppointmentStatus.vang_mat.name());
        long cancelled = byStatus.get(AppointmentStatus.da_huy.name());

        List<StatisticsDto.ServiceCount> services = new ArrayList<>();
        BigDecimal revenue = BigDecimal.ZERO;
        for (Object[] row : rows("""
                select s.serviceId, s.serviceName, count(d), sum(s.price)
                from AppointmentDetail d join d.dentalService s join d.appointment l join l.workSchedule w
                where d.status = com.dentalclinic.appointment.entity.DetailStatus.da_thuc_hien
                  and l.status <> com.dentalclinic.appointment.entity.AppointmentStatus.da_huy
                  and w.workDate between :from and :to
                group by s.serviceId, s.serviceName
                order by count(d) desc, s.serviceName""", start, end)) {
            BigDecimal sum = (BigDecimal) row[3];
            revenue = revenue.add(sum);
            if (services.size() < TOP_SERVICES) {
                services.add(new StatisticsDto.ServiceCount((Integer) row[0], (String) row[1], (Long) row[2], sum));
            }
        }

        long newPatients = (Long) em.createQuery(
                "select count(p) from Patient p where p.createdAt >= :from and p.createdAt < :to")
                .setParameter("from", start.atStartOfDay()).setParameter("to", end.plusDays(1).atStartOfDay())
                .getSingleResult();

        // điền đủ các ngày trong khoảng để biểu đồ liên tục
        List<StatisticsDto.DayCount> daily = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            long[] counts = perDay.getOrDefault(day, new long[2]);
            daily.add(new StatisticsDto.DayCount(day, counts[0], counts[1]));
        }
        List<StatisticsDto.DoctorCount> doctors = perDoctor.entrySet().stream()
                .map(e -> new StatisticsDto.DoctorCount(e.getKey(), (String) e.getValue()[0],
                        ((long[]) e.getValue()[1])[0], ((long[]) e.getValue()[1])[1]))
                .sorted((a, b) -> Long.compare(b.completed(), a.completed()))
                .toList();

        return new StatisticsDto(start, end, byStatus, total, newPatients, rate(noShow, done + noShow),
                rate(cancelled, total), revenue, daily, services, doctors);
    }

    private List<Object[]> rows(String jpql, LocalDate from, LocalDate to) {
        return em.createQuery(jpql, Object[].class).setParameter("from", from).setParameter("to", to).getResultList();
    }

    private static double rate(long part, long whole) {
        return whole == 0 ? 0 : (double) part / whole;
    }
}
