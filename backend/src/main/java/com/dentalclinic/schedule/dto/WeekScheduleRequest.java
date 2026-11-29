package com.dentalclinic.schedule.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Lưu lưới tuần: luu = thêm hoặc sửa ô, xoa = xóa ô. Chỉ gửi các ô thay đổi.
@Getter
@Setter
@NoArgsConstructor
public class WeekScheduleRequest {

    @NotNull(message = "Chưa chọn tuần")
    private LocalDate fromDate;

    @Valid
    @Size(max = 200, message = "Tối đa 200 ô mỗi lần lưu")
    private List<WorkScheduleRequest> upserts = new ArrayList<>();

    @Valid
    @Size(max = 200, message = "Tối đa 200 ô mỗi lần lưu")
    private List<WorkScheduleKeyRequest> deletes = new ArrayList<>();
}
