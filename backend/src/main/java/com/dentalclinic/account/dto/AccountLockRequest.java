package com.dentalclinic.account.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AccountLockRequest {

    @NotNull(message = "Thiếu trạng thái khóa")
    private Boolean locked;
}
