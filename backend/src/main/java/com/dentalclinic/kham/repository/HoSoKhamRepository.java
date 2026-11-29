package com.dentalclinic.kham.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.dentalclinic.datlich.entity.TrangThaiLichHen;
import com.dentalclinic.kham.entity.HoSoKham;

public interface HoSoKhamRepository extends JpaRepository<HoSoKham, Integer> {
    // BR-30: số hồ sơ khám đã có của một buổi làm việc
    long countByLichHen_LichLamViec_MaLich(Integer scheduleId);

    List<HoSoKham> findByLichHen_MaLichHenIn(Collection<Integer> appointmentIds);

    Optional<HoSoKham> findByLichHen_MaLichHen(Integer appointmentId);

    // Hàng chờ của một bác sĩ trong ngày: các lượt đã tiếp nhận, theo số thứ tự
    @Query("""
            select r from HoSoKham r join fetch r.lichHen l join fetch l.benhNhan
              join fetch l.lichLamViec s
            where s.bacSi.maBacSi = :doctorId and s.ngay = :date and l.trangThai in :statuses
            order by r.soThuTu""")
    List<HoSoKham> findQueue(@Param("doctorId") Integer doctorId, @Param("date") LocalDate date,
            @Param("statuses") Collection<TrangThaiLichHen> statuses);
}
