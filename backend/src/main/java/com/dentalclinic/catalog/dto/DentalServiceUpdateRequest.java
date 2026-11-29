package com.dentalclinic.catalog.dto;

import com.dentalclinic.catalog.entity.ServiceStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Chủ phòng khám sửa thông tin và có thể ngưng dịch vụ (status = ngung)
@Getter
@Setter
@NoArgsConstructor
public class DentalServiceUpdateRequest extends DentalServiceRequest {

    @NotNull(message = "Trạng thái không được để trống")
    private ServiceStatus status;
}
