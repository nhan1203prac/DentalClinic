package com.dentalclinic.kham.dto;

import com.dentalclinic.datlich.entity.TrangThaiLichHen;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DoiTrangThaiRequest {
    @NotNull(message = "Chưa chọn trạng thái")
    private TrangThaiLichHen trangThai;
}
