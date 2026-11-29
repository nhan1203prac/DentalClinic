package com.dentalclinic.catalog.dto;

import java.math.BigDecimal;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.catalog.entity.ServiceStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DentalServiceDto {
    private final Integer serviceId;
    private final String serviceName;
    private final String description;
    private final BigDecimal price;
    private final Integer durationMinutes;
    private final ServiceStatus status;

    public static DentalServiceDto of(DentalService service) {
        return new DentalServiceDto(service.getServiceId(), service.getServiceName(), service.getDescription(), service.getPrice(),
                service.getDurationMinutes(), service.getStatus());
    }
}
