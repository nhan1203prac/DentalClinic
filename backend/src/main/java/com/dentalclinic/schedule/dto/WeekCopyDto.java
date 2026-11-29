package com.dentalclinic.schedule.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class WeekCopyDto {
    // Số ô đã chép mới
    private final int copied;
    // Số ô tuần trước không chép: ngày đích đã có lịch, hoặc bác sĩ đã nghỉ việc
    private final int skipped;
    // Toàn bộ lịch của tuần đích sau khi chép
    private final List<WorkScheduleDto> schedules;
}
