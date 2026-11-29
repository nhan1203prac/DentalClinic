package com.dentalclinic.examination.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.examination.entity.ToothRecord;

public interface ToothRecordRepository extends JpaRepository<ToothRecord, Integer> {
}
