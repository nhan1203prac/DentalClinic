package com.dentalclinic.examination.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// BR-33: nội dung bác sĩ ghi; gửi đủ cả bốn ô, ô trống nghĩa là xóa nội dung
@Getter
@Setter
@NoArgsConstructor
public class ExamUpdateRequest {
    @Size(max = 5000, message = "Triệu chứng tối đa 5000 ký tự")
    private String symptoms;

    @Size(max = 5000, message = "Chẩn đoán tối đa 5000 ký tự")
    private String diagnosis;

    @Size(max = 5000, message = "Nội dung điều trị tối đa 5000 ký tự")
    private String treatmentContent;

    @Size(max = 5000, message = "Ghi chú tối đa 5000 ký tự")
    private String note;
}
