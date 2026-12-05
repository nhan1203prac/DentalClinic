package com.dentalclinic.examination.dto;

import java.util.List;
import com.dentalclinic.examination.entity.ToothCondition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// BR-33: toàn bộ răng bác sĩ đánh dấu trong lần khám này; răng không gửi lên nghĩa là bỏ đánh dấu
@Getter
@Setter
@NoArgsConstructor
public class ToothChartRequest {
    @NotNull(message = "Thiếu danh sách răng")
    @Size(max = 32, message = "Tối đa 32 răng")
    private List<@Valid @NotNull(message = "Dòng răng không hợp lệ") Item> teeth;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Item {
        // Số răng theo ký hiệu FDI
        @NotNull(message = "Thiếu số răng")
        private Short toothNumber;

        @NotNull(message = "Chưa chọn tình trạng răng")
        private ToothCondition condition;

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        private String note;
    }
}
