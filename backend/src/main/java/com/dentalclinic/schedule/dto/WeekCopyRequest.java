package com.dentalclinic.schedule.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// fromDate là thứ Hai của tuần ĐÍCH; nguồn luôn là tuần liền trước
@Getter
@Setter
@NoArgsConstructor
public class WeekCopyRequest {

    @NotNull(message = "Chưa chọn tuần")
    private LocalDate fromDate;
}
