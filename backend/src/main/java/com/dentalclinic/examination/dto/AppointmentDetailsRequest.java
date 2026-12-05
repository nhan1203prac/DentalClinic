package com.dentalclinic.examination.dto;

import java.util.List;
import com.dentalclinic.appointment.entity.DetailStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// BR-33, BR-34: chốt dịch vụ đã đăng ký và thêm dịch vụ phát sinh
@Getter
@Setter
@NoArgsConstructor
public class AppointmentDetailsRequest {
    @Valid
    @NotNull(message = "Thiếu danh sách dịch vụ")
    @Size(max = 50, message = "Tối đa 50 dòng dịch vụ")
    private List<Item> details;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Item {
        // Có detailId: sửa dòng đã có. Không có: thêm dịch vụ phát sinh, khi đó cần serviceId
        private Integer detailId;
        private Integer serviceId;
        // BR-41: bước lộ trình mà dòng này thực hiện. Bỏ trống là giữ nguyên bước đã gắn
        private Integer stepId;

        @NotNull(message = "Chưa chọn trạng thái dịch vụ")
        private DetailStatus status;

        // Răng thực hiện theo ký hiệu FDI, không bắt buộc
        private Short toothNumber;

        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
        private String note;
    }
}
