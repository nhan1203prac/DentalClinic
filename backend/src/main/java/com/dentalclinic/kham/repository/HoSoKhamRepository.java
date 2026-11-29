package com.dentalclinic.kham.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.kham.entity.HoSoKham;

public interface HoSoKhamRepository extends JpaRepository<HoSoKham, Integer> {
    // BR-30: số hồ sơ khám đã có của một buổi làm việc
    long countByLichHen_LichLamViec_MaLich(Integer scheduleId);

    List<HoSoKham> findByLichHen_MaLichHenIn(Collection<Integer> appointmentIds);
}
