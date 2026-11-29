package com.dentalclinic.catalog.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.catalog.entity.ServiceStatus;

public interface DentalServiceRepository extends JpaRepository<DentalService, Integer> {
    List<DentalService> findByStatus(ServiceStatus status);
}
