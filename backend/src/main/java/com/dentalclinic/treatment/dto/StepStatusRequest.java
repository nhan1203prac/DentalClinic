package com.dentalclinic.treatment.dto;

import com.dentalclinic.treatment.entity.StepStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Chỉ nhận huy hoặc chua_thuc_hien (khôi phục); da_thuc_hien đến từ dòng dịch vụ của lượt khám (BR-41)
@Getter
@Setter
@NoArgsConstructor
public class StepStatusRequest extends PlanConfirmRequest {
    @NotNull(message = "Chưa chọn trạng thái")
    private StepStatus status;
}
