package com.dentalclinic.catalog.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.catalog.dto.DentalServiceUpdateRequest;
import com.dentalclinic.catalog.dto.DentalServiceDto;
import com.dentalclinic.catalog.dto.DentalServiceRequest;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.catalog.entity.ServiceStatus;
import com.dentalclinic.catalog.repository.DentalServiceRepository;

@Service
@RequiredArgsConstructor
public class CatalogService {
    private final DentalServiceRepository dentalServiceRepository;

    public List<DentalServiceDto> list() {
        return dentalServiceRepository.findAll().stream().map(DentalServiceDto::of).toList();
    }

    // Khách chỉ thấy dịch vụ đang áp dụng
    public List<DentalServiceDto> listPublic() {
        return dentalServiceRepository.findByStatus(ServiceStatus.kich_hoat).stream().map(DentalServiceDto::of).toList();
    }

    public DentalServiceDto create(DentalServiceRequest request) {
        DentalService service = new DentalService();
        apply(service, request);
        return DentalServiceDto.of(dentalServiceRepository.save(service));
    }

    public DentalServiceDto update(Integer serviceId, DentalServiceUpdateRequest request) {
        DentalService service = dentalServiceRepository.findById(serviceId)
                .orElseThrow(() -> new AppException(ResponseCode.SERVICE_NOT_FOUND));
        apply(service, request);
        service.setStatus(request.getStatus());
        return DentalServiceDto.of(dentalServiceRepository.save(service));
    }

    private void apply(DentalService service, DentalServiceRequest request) {
        service.setServiceName(request.getServiceName().trim());
        service.setDescription(request.getDescription());
        service.setPrice(request.getPrice());
        service.setDurationMinutes(request.getDurationMinutes());
    }
}
