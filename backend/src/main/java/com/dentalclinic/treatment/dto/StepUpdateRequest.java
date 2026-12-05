package com.dentalclinic.treatment.dto;

import com.dentalclinic.treatment.entity.StepStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Sửa bước: gửi đủ nội dung; status chỉ nhận chua_thuc_hien hoặc huy, bỏ trống là giữ nguyên
@Getter
@Setter
@NoArgsConstructor
public class StepUpdateRequest extends StepRequest {
    private StepStatus status;
}
