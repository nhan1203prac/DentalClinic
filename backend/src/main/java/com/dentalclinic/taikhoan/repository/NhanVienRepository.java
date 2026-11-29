package com.dentalclinic.taikhoan.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.taikhoan.entity.NhanVien;

public interface NhanVienRepository extends JpaRepository<NhanVien, Integer> {
    Optional<NhanVien> findByTaiKhoan_MaTaiKhoan(Integer accountId);
}
